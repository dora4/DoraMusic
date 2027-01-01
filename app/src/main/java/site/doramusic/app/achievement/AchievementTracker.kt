/**
 * File: AchievementTracker.kt
 * 文件：AchievementTracker.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Achievement analytics reporting: observes unlock, view, claim and level-up events and reports them asynchronously, swallowing all exceptions so reporting failures never affect unlocking or rewarding.
 * 职责：成就埋点上报：监听解锁、查看、领取与升级事件并异步上报，全程吞异常以保证统计失败不影响解锁与发奖主流程。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import dora.util.LogUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Achievement analytics: report only, no business decisions; fully async and exception-swallowing, so failures never affect unlocking or rewards.
 * 成就埋点：只上报，不做业务判断；全部异步 + 吞异常，埋点失败绝不影响解锁/发奖。
 *
 * Integration: in your Application call `AchievementTracker.install { event, params -> TrackAnalysis.report(...) }`
 * 接你们工程：在 Application 里 `AchievementTracker.install { event, params -> TrackAnalysis.report(...) }`
 * is enough; this module does not need to depend on TrackAnalysis.
 * 即可，不用在本模块里依赖 TrackAnalysis。
 *
 * Achievement analytics reporting: observes unlock, view, claim and level-up events and reports them asynchronously, swallowing all exceptions so reporting failures never affect unlocking or rewarding.
 * 成就埋点上报：监听解锁、查看、领取与升级事件并异步上报，全程吞异常以保证统计失败不影响解锁与发奖主流程。
 * Main members: scope, EV_VIEW, EV_UNLOCK, EV_CLAIM, EV_LEVEL_UP, sink, unlockedAt, install.
 * 主要成员：scope、EV_VIEW、EV_UNLOCK、EV_CLAIM、EV_LEVEL_UP、sink、unlockedAt、install。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work; Clamps values to safe bounds.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务；对数值做安全边界钳制。
 */
object AchievementTracker {

    /**
     * Holds the current scope.
     * 保存当前的作用域。
     */
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * ev view: immutable constant; initialized to "achievement_view".
     * ev 视图：不可变常量；初始值为 "achievement_view"。
     */
    private const val EV_VIEW = "achievement_view"

    /**
     * ev unlock: immutable constant; initialized to "achievement_unlock".
     * ev 解锁：不可变常量；初始值为 "achievement_unlock"。
     */
    private const val EV_UNLOCK = "achievement_unlock"

    /**
     * ev claim: immutable constant; initialized to "achievement_claim".
     * ev 领取：不可变常量；初始值为 "achievement_claim"。
     */
    private const val EV_CLAIM = "achievement_claim"

    /**
     * ev level up: immutable constant; initialized to "achievement_level_up".
     * ev 等级抬起：不可变常量；初始值为 "achievement_level_up"。
     */
    private const val EV_LEVEL_UP = "achievement_level_up"

    /**
     * sink: type (String, Map<String, Any?>) -> Unit.
     * sink：类型为 (String, Map<String, Any?>) -> Unit。
     */
    private var sink: (String, Map<String, Any?>) -> Unit = { _, _ -> }

    /** First unlock time, used to compute days from registration to unlock */
    /** 首次解锁时间，用于算「从注册到解锁用了几天」 */
    private val unlockedAt = ConcurrentHashMap<String, Long>()

    /**
     * Handles install.
     * 处理安装。
     * @param newSink new sink ((String, Map<String, Any?>) -> Unit)
     * @param newSink new sink 参数（类型 (String, Map<String, Any?>) -> Unit）
     */
    fun install(newSink: (String, Map<String, Any?>) -> Unit) { sink = newSink }

    /**
     * Handles view.
     * 处理视图。
     * @param category category (String)
     * @param category category 参数（类型 String）
     */
    fun view(category: String) = report(EV_VIEW, mapOf("category" to category))

    /**
     * Handles unlock.
     * 处理解锁。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param key lookup key
     * @param key 查找键
     */
    fun unlock(key: String) {
        val now = System.currentTimeMillis()
        val firstAt = unlockedAt.getOrPut(key) { now }
        val days = ((now - firstAt) / 86_400_000L).coerceAtLeast(0)
        report(EV_UNLOCK, mapOf("key" to key, "days_to_unlock" to days))
    }

    /**
     * Note: the second parameter is the reward note count, not a key (older code passed a key here)
     * 注意：第二个参数是奖励音符数量，不是键（旧代码此处传入的是键）
     * @param reward reward (Int)
     * @param reward 奖励（Int）
     */
    fun claim(key: String, reward: Int) = report(EV_CLAIM, mapOf("key" to key, "reward" to reward))

    /**
     * Handles level up.
     * 处理等级抬起。
     * @param level level (Int)
     * @param level 等级（Int）
     */
    fun levelUp(level: Int) = report(EV_LEVEL_UP, mapOf("level" to level))

    /**
     * Reports the target.
     * 上报目标。
     * Notes:
     * 说明：
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param event event (String)
     * @param event 事件（String）
     * @param params parameters to apply
     * @param params 要应用的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun report(event: String, params: Map<String, Any?>) {
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        scope.launch {
            // Turns a throwing operation into a Result instead of crashing
            // 将可能抛异常的操作转换为 Result，避免崩溃
            runCatching { sink(event, params) }.onFailure {
                // Analytics must never break the user flow; still keep a trace when a sink throws
                // 埋点绝不能打断用户流程，但 sink 抛异常时仍需留下记录
                LogUtils.w("AchievementTracker", "report event failed: $event", it)
            }
        }
    }
}
