/**
 * File: AchievementEventStream.kt
 * 文件：AchievementEventStream.kt
 * Package: site.doramusic.app.achievement.event
 * 包名：site.doramusic.app.achievement.event
 * Responsibility: Input event stream from business code to the achievement engine: the single emit entry that forwards business events to the engine.
 * 职责：业务到成就引擎的输入事件流：统一 emit 入口，将业务事件转发给引擎消费。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.event

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The **input event stream** from business code to the engine.
 * 业务 → 引擎的**输入事件流**。
 *
 * Use either this or [site.doramusic.app.achievement.engine.AchievementEngine.onSource]:
 * 和 [site.doramusic.app.achievement.engine.AchievementEngine.onSource] 二选一即可：
 * The player/check-in/gallery side should `emit` directly (no Engine singleton needed); the engine collects this flow in init.
 * 播放器/签到/图鉴侧更适合直接 `emit`（不用持有 Engine 单例），引擎在 init 里 collect 这个流。
 *
 * - Buffered, drop-oldest: high-frequency events (per-minute ticks) never block the caller nor OOM;
 * - 有缓冲、丢最旧：高频事件（每分钟 tick）不会阻塞调用方，也不会 OOM；
 * - Unknown sources are delivered as usual and dispatched by the engine's registry, costing nothing when no achievement matches.
 * - 未知 source 也照常投递，交给引擎按注册表分发，没有对应成就时自然 0 成本。
 *
 * Input event stream from business code to the achievement engine: the single emit entry that forwards business events to the engine.
 * 业务到成就引擎的输入事件流：统一 emit 入口，将业务事件转发给引擎消费。
 * Main members: _events, events, emit, source.
 * 主要成员：_events、events、emit、source。
 * Key behavior: Publishes an event to subscribers.
 * 关键行为：向订阅方发布事件。
 */
object AchievementEventStream {

    /**
     * events: used by asSharedFlow, tryEmit, ofSource.
     * events：被 asSharedFlow、tryEmit、ofSource 使用。
     */
    private val _events = MutableSharedFlow<AchieveEventPayload>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /**
     * events: used by asSharedFlow; initialized to _events.asSharedFlow(); type SharedFlow<AchieveEventPayload>.
     * events：被 asSharedFlow 使用；初始值为 _events.asSharedFlow()；类型为 SharedFlow<AchieveEventPayload>。
     */
    val events: SharedFlow<AchieveEventPayload> = _events.asSharedFlow()

    /**
     * Handles emit.
     * 处理发出。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @param payload payload (Any?)
     * @param payload 载荷（Any?）
     */
    fun emit(source: String, payload: Any? = null) {
        _events.tryEmit(AchieveEvent.ofSource(source, payload))
    }

    /**
     * Handles emit.
     * 处理发出。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param event event (AchieveEvent)
     * @param event 事件（AchieveEvent）
     * @param payload payload (Any?)
     * @param payload 载荷（Any?）
     */
    fun emit(event: AchieveEvent, payload: Any? = null) {
        val source = if (event == AchieveEvent.EXPLORE) payload as? String ?: event.source else event.source
        _events.tryEmit(AchieveEventPayload(event, source, payload))
    }
}
