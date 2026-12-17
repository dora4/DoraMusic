package site.doramusic.app.achievement.event

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 业务 → 引擎的**输入事件流**。
 *
 * 和 [site.doramusic.app.achievement.engine.AchievementEngine.onSource] 二选一即可：
 * 播放器/签到/图鉴侧更适合直接 `emit`（不用持有 Engine 单例），引擎在 init 里 collect 这个流。
 *
 * - 有缓冲、丢最旧：高频事件（每分钟 tick）不会阻塞调用方，也不会 OOM；
 * - 未知 source 也照常投递，交给引擎按注册表分发，没有对应成就时自然 0 成本。
 */
object AchievementEventStream {

    private val _events = MutableSharedFlow<AchieveEventPayload>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val events: SharedFlow<AchieveEventPayload> = _events.asSharedFlow()

    fun emit(source: String, payload: Any? = null) {
        _events.tryEmit(AchieveEvent.ofSource(source, payload))
    }

    fun emit(event: AchieveEvent, payload: Any? = null) {
        val source = if (event == AchieveEvent.EXPLORE) payload as? String ?: event.source else event.source
        _events.tryEmit(AchieveEventPayload(event, source, payload))
    }
}
