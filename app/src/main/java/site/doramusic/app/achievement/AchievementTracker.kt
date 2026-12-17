package site.doramusic.app.achievement

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * 成就埋点：只上报，不做业务判断；全部异步 + 吞异常，埋点失败绝不影响解锁/发奖。
 *
 * 接你们工程：在 Application 里 `AchievementTracker.install { event, params -> TrackAnalysis.report(...) }`
 * 即可，不用在本模块里依赖 TrackAnalysis。
 */
object AchievementTracker {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private const val EV_VIEW = "achievement_view"
    private const val EV_UNLOCK = "achievement_unlock"
    private const val EV_CLAIM = "achievement_claim"
    private const val EV_LEVEL_UP = "achievement_level_up"

    private var sink: (String, Map<String, Any?>) -> Unit = { _, _ -> }

    /** 首次解锁时间，用于算「从注册到解锁用了几天」 */
    private val unlockedAt = ConcurrentHashMap<String, Long>()

    fun install(newSink: (String, Map<String, Any?>) -> Unit) { sink = newSink }

    fun view(category: String) = report(EV_VIEW, mapOf("category" to category))

    fun unlock(key: String) {
        val now = System.currentTimeMillis()
        val firstAt = unlockedAt.getOrPut(key) { now }
        val days = ((now - firstAt) / 86_400_000L).coerceAtLeast(0)
        report(EV_UNLOCK, mapOf("key" to key, "days_to_unlock" to days))
    }

    /** 注意：第二个参数是奖励音符数，不是 key（旧版这里写成了 key） */
    fun claim(key: String, reward: Int) = report(EV_CLAIM, mapOf("key" to key, "reward" to reward))

    fun levelUp(level: Int) = report(EV_LEVEL_UP, mapOf("level" to level))

    private fun report(event: String, params: Map<String, Any?>) {
        scope.launch {
            runCatching { sink(event, params) }
        }
    }
}
