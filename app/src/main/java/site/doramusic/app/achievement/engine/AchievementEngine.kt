/**
 * File: AchievementEngine.kt
 * 文件：AchievementEngine.kt
 * Package: site.doramusic.app.achievement.engine
 * 包名：site.doramusic.app.achievement.engine
 * Responsibility: Achievement engine (single global write entry): onSource/onEvent return immediately, evaluation is queued serially on the Default dispatcher, unlock decisions come from progress patches, dirty rows are flushed with debounce, and loading, claiming, resync and repair are supported.
 * 职责：成就引擎（全局唯一写入口）：onSource/onEvent 立即返回，评估任务在 Default 调度器串行排队，按进度补丁判定解锁、维护脏行并通过防抖刷盘，支持加载状态、领取、重同步与修复。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.engine

import android.content.Context
import android.util.Log
import dora.util.LogUtils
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
import site.doramusic.app.achievement.event.AchToast
import site.doramusic.app.achievement.event.AchievementUnlockBus
import site.doramusic.app.achievement.vm.AchStatus
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * ProgressPatch — Core logic / engine.
 * ProgressPatch — 核心逻辑 / 引擎。
 * Achievement engine (single global write entry): onSource/onEvent return immediately, evaluation is queued serially on the Default dispatcher, unlock decisions come from progress patches, dirty rows are flushed with debounce, and loading, claiming, resync and repair are supported.
 * 成就引擎（全局唯一写入口）：onSource/onEvent 立即返回，评估任务在 Default 调度器串行排队，按进度补丁判定解锁、维护脏行并通过防抖刷盘，支持加载状态、领取、重同步与修复。
 * Main members: key, progress, status.
 * 主要成员：key、progress、status。
 */
data class ProgressPatch(val key: String, val progress: Int, val status: Int)

/**
 * Achievement engine: the single global write entry.
 * 成就引擎：全局唯一写入口。
 *
 * Threading model:
 * 线程模型：
 * - [onSource] returns immediately; evaluation is queued serially on the Default dispatcher;
 * - [onSource] 立即返回，评估在 Default 调度器上串行排队；
 * - Progress is kept in memory first ([pending]) and flushed by [DebouncedFlush] (500ms debounce / 2s fallback);
 * - 进度先进内存（[pending]），由 [DebouncedFlush] 合并落盘（500ms 防抖 / 2s 兜底）；
 * - [claim] is serialized ([claimLock]): pop pending first, then reward, persist and broadcast, so repeated taps cannot double-grant.
 * - [claim] 串行化（[claimLock]）：先摘 pending，再发奖、落库、广播，重复点击不会重复发奖。
 *
 * Business code only needs two integration points: playback calls [onSource] to push events, the page calls [claim].
 * 业务侧只需要接 2 个点：播放侧调 [onSource] 推事件、页面调 [claim]。
 *
 * Achievement engine (single global write entry): onSource/onEvent return immediately, evaluation is queued serially on the Default dispatcher, unlock decisions come from progress patches, dirty rows are flushed with debounce, and loading, claiming, resync and repair are supported.
 * 成就引擎（全局唯一写入口）：onSource/onEvent 立即返回，评估任务在 Default 调度器串行排队，按进度补丁判定解锁、维护脏行并通过防抖刷盘，支持加载状态、领取、重同步与修复。
 * Main members: constructor, registry, repo, ds, evaluators, pending, scope, claimLock.
 * 主要成员：constructor、registry、repo、ds、evaluators、pending、scope、claimLock。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work; Serializes shared-state access with a Mutex.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务；使用 Mutex 串行化共享状态访问。
 */
class AchievementEngine private constructor(app: Context) {

    /**
     * registry: used by keysAffectedBySource; initialized to AchievementRegistry.
     * 注册表：被 keysAffectedBySource 使用；初始值为 AchievementRegistry。
     */
    private val registry = AchievementRegistry

    /**
     * repository: used by get, loadAllProgress; initialized to AchievementRepo.get(app).
     * 仓库：被 get、loadAllProgress 使用；初始值为 AchievementRepo.get(app)。
     */
    private val repo = AchievementRepo.get(app)

    /**
     * ds: used by get, addAll; initialized to AchievementDataSource.get(app).
     * ds：被 get、addAll 使用；初始值为 AchievementDataSource.get(app)。
     */
    private val ds = AchievementDataSource.get(app)

    /**
     * evaluators: used by addAll, add.
     * evaluators：被 addAll、add 使用。
     */
    private val evaluators = CopyOnWriteArrayList<ProgressEvaluator>()

    /** Dirty rows awaiting flush (key -> latest state) */
    /** 待落库的脏行（key -> 最新状态） */
    private val pending = ConcurrentHashMap<String, UserAchievement>()

    /**
     * scope: used by loadAllProgress.
     * 作用域：被 loadAllProgress 使用。
     */
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    /**
     * claim lock: initialized to Mutex().
     * 领取锁：初始值为 Mutex()。
     */
    private val claimLock = Mutex()

    /**
     * Holds the current patches.
     * 保存当前的patches。
     */
    private val _patches = MutableSharedFlow<List<ProgressPatch>>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_LATEST,
    )

    /**
     * patches: initialized to _patches; type SharedFlow<List<ProgressPatch>>.
     * patches：初始值为 _patches；类型为 SharedFlow<List<ProgressPatch>>。
     */
    val patches: SharedFlow<List<ProgressPatch>> = _patches

    /**
     * Holds the current flush.
     * 保存当前的刷盘。
     */
    private val flush = DebouncedFlush(delay = 500, maxDelay = 2000) { flushPending() }

    init {
        // Evaluators are sorted by priority, so ExploreCounter(20) matches counter sources before ExploreFlag(10)
        // 评估器按优先级排序，ExploreCounter(20) 会先于 ExploreFlag(10) 命中计数型 source
        evaluators.addAll(defaultEvaluators(ds))
        AchievementUnlockPresenter.bindClaimableProvider { claimableCount() }
        // Warm up the in-memory rows on cold start so findOrCreate returns real state instead of the default 0
        // 冷启动预热内存行，让 findOrCreate 拿到的是真实状态而不是默认 0
        scope.launch {
            runCatching { repo.loadAllSongPlaybackProgress() }.onFailure {
                // Warm-up is best-effort: playback progress still loads lazily from the database later
                // 预热属于尽力而为：后续仍会按需从数据库加载播放进度
                LogUtils.w("AchievementEngine", "warm up playback progress failed", it)
            }
        }
        // Input event stream: business code emits to AchievementEventStream and the engine consumes it in one place
        // 输入事件流：业务侧 emit 到 AchievementEventStream，引擎在这里统一消费
        scope.launch { AchievementEventStream.events.collect { enqueue(it) } }
    }

    /**
     * Registers a new entry.
     * 注册新条目。
     * @param e parameter of type ProgressEvaluator
     * @param e 类型为 ProgressEvaluator 的参数
     */
    fun register(e: ProgressEvaluator) {
        evaluators.add(e)
    }

    /**
     * Main entry for business code: push a source string directly (PLAY_MINUTES / EXPLORE_COUNT_* ...)
     * 业务代码的主入口：直接推送来源字符串（PLAY_MINUTES / EXPLORE_COUNT_* ...）
     * @param payload payload (Any?)
     * @param payload 载荷（Any?）
     */
    fun onSource(source: String, payload: Any? = null) {
        val packed = AchieveEvent.ofSource(source, payload)
        enqueue(packed)
    }

    /**
     * Enum entry, payload passed through
     * 枚举条目，载荷原样透传
     * @param event event (AchieveEvent)
     * @param event 事件（AchieveEvent）
     */
    fun onEvent(event: AchieveEvent, payload: Any? = null) {
        if (event == AchieveEvent.EXPLORE) {
            val src = payload as? String ?: return
            enqueue(AchieveEvent.ofSource(src))
        } else {
            enqueue(AchieveEventPayload(event, event.source, payload))
        }
    }

    /**
     * Handles enqueue.
     * 处理enqueue。
     * Notes:
     * 说明：
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @param packed packed (AchieveEventPayload)
     * @param packed packed 参数（类型 AchieveEventPayload）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun enqueue(packed: AchieveEventPayload) {
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        scope.launch {
            // Turns a throwing operation into a Result instead of crashing
            // 将可能抛异常的操作转换为 Result，避免崩溃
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
                    applyProgressUpdates(def, raw.coerceIn(0, cap), out)
                }
                if (out.isNotEmpty()) {
                    flush.schedule()
                    _patches.emit(out)
                }
            }.onFailure { Log.w(TAG, "onSource ${packed.source} failed", it) }
        }
    }

    /**
     * Single-entry progress advance: frozen once claimable/claimed; in progress only writes the real progress
     * 单条目进度推进：一旦可领取/已领取即冻结；进行中只写入真实进度
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param def def (AchievementDef)
     * @param def def 参数（类型 AchievementDef）
     * @param prog prog (Int)
     * @param prog prog 参数（类型 Int）
     * @param out out (MutableList<ProgressPatch>)
     * @param out 退出（MutableList<ProgressPatch>）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun applyProgressUpdates(def: AchievementDef, prog: Int, out: MutableList<ProgressPatch>) {
        val ua = repo.findOrCreate(def.key)
        // Claimable / claimed: progress is frozen, avoiding progress bar jumps or duplicate unlocks after claiming
        // 已可领取 / 已领取：进度冻结，避免领取后进度条跳动、重复解锁
        if (ua.status != AchStatus.ONGOING) return
        if (prog.toLong() >= def.target) {
            if (prog != ua.progress) persistProgressUpdates(def, ua, prog)
            unlock(def, repo.readFromMemory(def.key) ?: ua.copy(progress = prog))
            out += ProgressPatch(def.key, prog, AchStatus.CLAIMABLE)
            return
        }
        if (prog == ua.progress) return
        persistProgressUpdates(def, ua, prog)
        out += ProgressPatch(def.key, prog, ua.status)
    }

    /**
     * Handles commit progress.
     * 处理提交进度。
     * @param def def (AchievementDef)
     * @param def def 参数（类型 AchievementDef）
     * @param ua parameter of type UserAchievement
     * @param ua 类型为 UserAchievement 的参数
     * @param prog prog (Int)
     * @param prog prog 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun persistProgressUpdates(def: AchievementDef, ua: UserAchievement, prog: Int) {
        val updated = ua.copy(progress = prog)
        repo.writeToMemory(def.key, updated)
        pending[def.key] = updated
    }

    /**
     * Handles unlock.
     * 处理解锁。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param def def (AchievementDef)
     * @param def def 参数（类型 AchievementDef）
     * @param ua parameter of type UserAchievement
     * @param ua 类型为 UserAchievement 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun unlock(def: AchievementDef, ua: UserAchievement) {
        val now = System.currentTimeMillis()
        val unlocked = ua.copy(status = AchStatus.CLAIMABLE, unlockedAt = now)
        repo.writeToMemory(def.key, unlocked)
        pending[def.key] = unlocked
        val toast = AchToast(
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
        // Every achievement (including exploration) is queued as its own card and paged one by one in the queue dialog, no longer stacking counts
        // 所有成就（含探索类）均作为独立卡片入队，由队列弹窗逐条翻页展示，不再叠加数量
        AchievementUnlockBus.emit(toast)
        AchievementTracker.unlock(def.key)
        AchievementUnlockPresenter.notifyUnlocked()
    }

    /**
     * Claim: the single reward entry
     * 领取：单条奖励记录
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param key lookup key
     * @param key 查找键
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    suspend fun claim(key: String): Boolean = claimLock.withLock {
        val def = registry[key] ?: return@withLock false
        val ua = repo.find(key)
        if (ua.status != AchStatus.CLAIMABLE) return@withLock false
        // Key: pop the dirty rows first, otherwise a later batch flush overwrites Claimed back to Claimable
        // 关键：先摘掉脏行，否则稍后的批量落库会把「已领取」覆盖回「可领取」
        pending.remove(key)
        val claimed = ua.copy(status = AchStatus.CLAIMED, claimedAt = System.currentTimeMillis())
        repo.writeToMemory(key, claimed)
        // Switches to the IO dispatcher for disk, database or network work
        // 切换到 IO 调度器执行磁盘、数据库或网络操作
        withContext(Dispatchers.IO) { repo.update(claimed) }
        // Persist before granting: if the DB write fails, skip the grant rather than ending up with a reward but no state change
        // 先落库再发奖：库写失败宁可这次不发，也不出现「发过奖但状态没转」
        PointsRepo.grant(def.reward)
        AchievementTracker.claim(key, def.reward)
        _patches.emit(listOf(ProgressPatch(key, claimed.progress, AchStatus.CLAIMED)))
        AchievementUnlockPresenter.notifyClaimableChanged(claimableCount())
        true
    }

    /**
     * For the page's first frame: full snapshot of achievement rows
     * 供页面首帧使用：成就行完整快照
     * @return the resulting list user achievement
     * @return 返回list<user achievement>
     */
    suspend fun loadStates(): List<UserAchievement> {
        repo.loadAllSongPlaybackProgress()
        return registry.all().map { repo.findOrCreate(it.key) }
    }

    /**
     * Handles state of.
     * 处理状态的。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting user achievement, or null when unavailable
     * @return 返回用户成就，不可用时为 null
     */
    fun stateOf(key: String): UserAchievement? = repo.readFromMemory(key)

    /**
     * For badges: number of claimable items (memory only)
     * 供角标使用：可领取条目数量（仅内存中）
     * @return the resulting int
     * @return 返回int
     */
    fun claimableCount(): Int = repo.getMemoryValues().count { it.status == AchStatus.CLAIMABLE }

    /**
     * Full recompute after launch / backup import (legacy RESYNC)
     * 启动/导入备份后的全量重算（旧版 RESYNC）
     * Notes:
     * 说明：
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     */
    fun resync() {
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        scope.launch {
            // Turns a throwing operation into a Result instead of crashing
            // 将可能抛异常的操作转换为 Result，避免崩溃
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
                        applyProgressUpdates(def, ev.eval(EvalContext(def, null)).coerceIn(0, cap), out)
                    }
                    if (out.isNotEmpty()) _patches.emit(out)
                }
                flush.schedule()
            }.onFailure {
                // Resync failures must not crash the main thread; log the stack for the next launch
                // 重新同步失败不能导致主线程崩溃；记录堆栈供下次启动排查
                LogUtils.e("AchievementEngine", "resync achievements failed", it)
            }
        }
    }

    /**
     * Data repair: stamps a timestamp on rows that are claimable without an unlock time / claimed without a claim time
     * 数据修复：为缺少解锁时间的可领取行、缺少领取时间的已领取行补写时间戳
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @return the resulting int
     * @return 返回int
     */
    suspend fun repair(): Int = withContext(Dispatchers.IO) { repo.repairClaims() }

    /**
     * Lifecycle wrap-up: prevent losing progress
     * 生命周期收尾：防止进度丢失
     * @return the resulting fun
     * @return 返回函数
     */
    suspend fun flushNow() {
        flush.flushNow()
    }

    /**
     * Cancels the pending work.
     * 取消待处理的工作。
     */
    fun cancel() {
        flush.close()
        scope.cancel()
    }

    /**
     * Handles flush pending.
     * 处理刷盘待处理。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun flushPending() {
        if (pending.isEmpty()) return
        val rows = pending.values.toList()
        repo.batchUpsert(rows)
        // Removes only the version that was flushed; dirty rows advanced during the flush stay pending
        // 只摘掉「已经落库的那一版」，落库期间又推进的脏行继续留在 pending
        rows.forEach { pending.remove(it.key, it) }
    }

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * Achievement engine (single global write entry): onSource/onEvent return immediately, evaluation is queued serially on the Default dispatcher, unlock decisions come from progress patches, dirty rows are flushed with debounce, and loading, claiming, resync and repair are supported.
     * 成就引擎（全局唯一写入口）：onSource/onEvent 立即返回，评估任务在 Default 调度器串行排队，按进度补丁判定解锁、维护脏行并通过防抖刷盘，支持加载状态、领取、重同步与修复。
     * Main members: TAG, INSTANCE, get.
     * 主要成员：TAG、INSTANCE、get。
     * Key behavior: Guards shared state for multi-threaded access.
     * 关键行为：保护多线程访问下的共享状态。
     */
    companion object {
        /**
         * tag: immutable constant; initialized to "AchievementEngine".
         * 标签：不可变常量；初始值为 "AchievementEngine"。
         */
        private const val TAG = "AchievementEngine"

        /**
         * instance: volatile flag visible across threads; initialized to null; type AchievementEngine?.
         * 实例：跨线程可见的 volatile 标志；初始值为 null；类型为 AchievementEngine?。
         */
        // Memory visibility: makes this flag immediately visible to other threads
        // 内存可见性：使该标志对其他线程立即可见
        @Volatile private var INSTANCE: AchievementEngine? = null

        /**
         * Retrieves the value for the given key.
         * 获取给定键对应的值。
         * Notes:
         * 说明：
         * - Guards shared state for multi-threaded access.
         * - 保护多线程访问下的共享状态。
         * @param app app (Context)
         * @param app 应用（Context）
         * @return the resulting achievement engine
         * @return 返回成就引擎
         */
        fun get(app: Context): AchievementEngine =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AchievementEngine(app.applicationContext).also { INSTANCE = it }
            }
    }
}
