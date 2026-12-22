package site.doramusic.app.achievement.engine

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import site.doramusic.app.achievement.AchievementDef
import site.doramusic.app.achievement.AchievementRegistry
import site.doramusic.app.achievement.AchievementTracker
import site.doramusic.app.achievement.AchievementUnlockPresenter
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.data.AchievementRepo
import site.doramusic.app.achievement.data.PointsRepo
import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.achievement.event.AchievementEventStream
import site.doramusic.app.achievement.event.AchieveEvent
import site.doramusic.app.achievement.event.AchieveEventPayload
import site.doramusic.app.achievement.event.AchieveToast
import site.doramusic.app.achievement.event.AchievementUnlockBus
import site.doramusic.app.achievement.vm.AchieveStatus
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

data class ProgressPatch(val key: String, val progress: Int, val status: Int)

/**
 * 成就引擎：全局唯一写入口。
 *
 * 线程模型：
 * - [onSource] 立即返回，评估在 Default 调度器上串行排队；
 * - 进度先进内存（[pending]），由 [DebouncedFlush] 合并落盘（500ms 防抖 / 2s 兜底）；
 * - [claim] 串行化（[claimLock]）：先摘 pending，再发奖、落库、广播，重复点击不会重复发奖。
 *
 * 业务侧只需要接 2 个点：播放侧调 [onSource] 推事件、页面调 [claim]。
 */
class AchievementEngine private constructor(private val app: Context) {

    private val registry = AchievementRegistry
    private val repo = AchievementRepo.get(app)
    private val ds = AchievementDataSource.get(app)

    private val evaluators = CopyOnWriteArrayList<ProgressEvaluator>()

    /** 待落库的脏行（key -> 最新状态） */
    private val pending = ConcurrentHashMap<String, UserAchievement>()

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val claimLock = Mutex()

    private val _patches = MutableSharedFlow<List<ProgressPatch>>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_LATEST,
    )
    val patches: SharedFlow<List<ProgressPatch>> = _patches

    private val flush = DebouncedFlush(delay = 500, maxDelay = 2000) { flushPending() }

    init {
        // 评估器按优先级排序，ExploreCounter(20) 会先于 ExploreFlag(10) 命中计数型 source
        evaluators.addAll(defaultEvaluators(ds))
        AchievementUnlockPresenter.bindClaimableProvider { claimableCount() }
        // 冷启动预热内存行，让 findOrCreate 拿到的是真实状态而不是默认 0
        scope.launch { runCatching { repo.loadAllProgress() } }
        // 输入事件流：业务侧 emit 到 AchievementEventStream，引擎在这里统一消费
        scope.launch { AchievementEventStream.events.collect { enqueue(it) } }
    }

    fun register(e: ProgressEvaluator) {
        evaluators.add(e)
    }

    /** 业务侧主入口：直接推 source 字符串（PLAY_MINUTES / EXPLORE_COUNT_* …） */
    fun onSource(source: String, payload: Any? = null) {
        val packed = AchieveEvent.ofSource(source, payload)
        enqueue(packed)
    }

    /** 枚举入口，payload 透传 */
    fun onEvent(event: AchieveEvent, payload: Any? = null) {
        if (event == AchieveEvent.EXPLORE) {
            val src = payload as? String ?: return
            enqueue(AchieveEvent.ofSource(src))
        } else {
            enqueue(AchieveEventPayload(event, event.source, payload))
        }
    }

    private fun enqueue(packed: AchieveEventPayload) {
        scope.launch {
            runCatching {
                val affected = registry.keysAffectedBySource(packed.source)
                if (affected.isEmpty()) return@runCatching
                val out = mutableListOf<ProgressPatch>()
                affected.forEach { key ->
                    val def = registry[key] ?: return@forEach
                    val evaluator = evaluators.sortedByDescending { it.priority }
                        .firstOrNull { it.supports(def.source) } ?: return@forEach
                    val raw = evaluator.eval(EvalContext(def, packed.payload))
                    val cap = def.target.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    applyProgress(def, raw.coerceIn(0, cap), out)
                }
                if (out.isNotEmpty()) {
                    flush.schedule()
                    _patches.emit(out)
                }
            }.onFailure { Log.w(TAG, "onSource ${packed.source} failed", it) }
        }
    }

    /** 单条进度推进：可领取/已领取后进度冻结，进行中只写真实进度 */
    private fun applyProgress(def: AchievementDef, prog: Int, out: MutableList<ProgressPatch>) {
        val ua = repo.findOrCreate(def.key)
        // 已可领取 / 已领取：进度冻结，避免领取后进度条跳动、重复解锁
        if (ua.status != AchieveStatus.ONGOING) return
        if (prog.toLong() >= def.target) {
            if (prog != ua.progress) commitProgress(def, ua, prog)
            unlock(def, repo.memGet(def.key) ?: ua.copy(progress = prog))
            out += ProgressPatch(def.key, prog, AchieveStatus.CLAIMABLE)
            return
        }
        if (prog == ua.progress) return
        commitProgress(def, ua, prog)
        out += ProgressPatch(def.key, prog, ua.status)
    }

    private fun commitProgress(def: AchievementDef, ua: UserAchievement, prog: Int) {
        val updated = ua.copy(progress = prog)
        repo.memPut(def.key, updated)
        pending[def.key] = updated
    }

    private fun unlock(def: AchievementDef, ua: UserAchievement) {
        val now = System.currentTimeMillis()
        val unlocked = ua.copy(status = AchieveStatus.CLAIMABLE, unlockedAt = now)
        repo.memPut(def.key, unlocked)
        pending[def.key] = unlocked
        val toast = AchieveToast(
            key = def.key,
            name = def.name,
            desc = def.desc,
            category = def.cat,
            rarity = def.rarity.value,
            reward = def.reward,
            points = def.points,
            icon = def.icon,
            unlockedAtMs = now,
        )
        // 所有成就（含探索类）均作为独立卡片入队，由队列弹窗逐条翻页展示，不再叠加数量
        AchievementUnlockBus.emit(toast)
        AchievementTracker.unlock(def.key)
        AchievementUnlockPresenter.notifyUnlocked()
    }

    /** 领取：唯一发奖口 */
    suspend fun claim(key: String): Boolean = claimLock.withLock {
        val def = registry[key] ?: return@withLock false
        val ua = repo.find(key)
        if (ua.status != AchieveStatus.CLAIMABLE) return@withLock false
        // 关键：先摘掉脏行，否则稍后的批量落库会把「已领取」覆盖回「可领取」
        pending.remove(key)
        val claimed = ua.copy(status = AchieveStatus.CLAIMED, claimedAt = System.currentTimeMillis())
        repo.memPut(key, claimed)
        withContext(Dispatchers.IO) { repo.update(claimed) }
        // 先落库再发奖：库写失败宁可这次不发，也不出现「发过奖但状态没转」
        PointsRepo.grant(def.reward)
        AchievementTracker.claim(key, def.reward)
        _patches.emit(listOf(ProgressPatch(key, claimed.progress, AchieveStatus.CLAIMED)))
        AchievementUnlockPresenter.notifyClaimableChanged(claimableCount())
        true
    }

    /** 页面首帧用：全量成就行快照 */
    suspend fun loadStates(): List<UserAchievement> {
        repo.loadAllProgress()
        return registry.all().map { repo.findOrCreate(it.key) }
    }

    fun stateOf(key: String): UserAchievement? = repo.memGet(key)

    /** 角标用：可领取条数（只读内存） */
    fun claimableCount(): Int = repo.memValues().count { it.status == AchieveStatus.CLAIMABLE }

    /** 启动/导入备份后全量重算（旧版 RESYNC） */
    fun resync() {
        scope.launch {
            runCatching {
                registry.all().map { it.source }.distinct().forEach { src ->
                    val packed = AchieveEvent.ofSource(src)
                    val affected = registry.keysAffectedBySource(packed.source)
                    val out = mutableListOf<ProgressPatch>()
                    affected.forEach { key ->
                        val def = registry[key] ?: return@forEach
                        val ev = evaluators.sortedByDescending { it.priority }
                            .firstOrNull { it.supports(def.source) } ?: return@forEach
                        val cap = def.target.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        applyProgress(def, ev.eval(EvalContext(def, null)).coerceIn(0, cap), out)
                    }
                    if (out.isNotEmpty()) _patches.emit(out)
                }
                flush.schedule()
            }
        }
    }

    /** 数据修复：可领取但没有解锁时间 / 已领取但没有领取时间的行补时间戳 */
    suspend fun repair(): Int = withContext(Dispatchers.IO) { repo.repairClaims() }

    /** 生命周期收尾：防丢进度 */
    suspend fun flushNow() {
        flush.flushNow()
    }

    fun cancel() {
        flush.close()
        scope.cancel()
    }

    private fun flushPending() {
        if (pending.isEmpty()) return
        val rows = pending.values.toList()
        repo.batchUpsert(rows)
        // 只摘掉「已经落库的那一版」，落库期间又推进的脏行继续留在 pending
        rows.forEach { pending.remove(it.key, it) }
    }

    companion object {
        private const val TAG = "AchievementEngine"

        @Volatile private var INSTANCE: AchievementEngine? = null

        fun get(app: Context): AchievementEngine =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AchievementEngine(app.applicationContext).also { INSTANCE = it }
            }
    }
}
