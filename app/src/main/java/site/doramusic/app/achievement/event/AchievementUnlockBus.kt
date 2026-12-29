/**
 * File: AchievementUnlockBus.kt
 * 文件：AchievementUnlockBus.kt
 * Package: site.doramusic.app.achievement.event
 * 包名：site.doramusic.app.achievement.event
 * Responsibility: Output event stream for achievement unlocks: produced only by AchievementEngine and consumed by the global queue dialog Presenter and the debug panel.
 * 职责：成就解锁输出事件流：唯一生产者为 AchievementEngine，消费者为全局队列弹窗 Presenter 与调试面板。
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
 * Unlock event stream: single producer = Engine, consumer = global queue dialog ([site.doramusic.app.achievement.AchievementUnlockPresenter]).
 * 解锁事件流：唯一生产者 = Engine，消费者 = 全局队列弹窗（[site.doramusic.app.achievement.AchievementUnlockPresenter]）。
 *
 * Uses a pure SharedFlow (no Deque queue):
 * 用纯 SharedFlow（不用 Deque 队列）：
 * - The consumer (Presenter) maintains its own display queue; the flow only reports that a new achievement was unlocked;
 * - 消费方（Presenter）自己维护展示队列，流只负责「有新成就达成」这一事实；
 * - With no subscribers while the page is gone, stale cards do not pile up, so returning does not replay expired prompts;
 * - 页面退出期间没有订阅者也不会积压旧卡片，回到页面不会补弹一堆过期提示；
 * - Supports multiple subscribers (e.g. analytics and debug panel at once).
 * - 支持多订阅者（比如埋点、调试面板同时监听）。
 *
 * Output event stream for achievement unlocks: produced only by AchievementEngine and consumed by the global queue dialog Presenter and the debug panel.
 * 成就解锁输出事件流：唯一生产者为 AchievementEngine，消费者为全局队列弹窗 Presenter 与调试面板。
 * Main members: _events, events, flow, emit.
 * 主要成员：_events、events、flow、emit。
 * Key behavior: Publishes an event to subscribers.
 * 关键行为：向订阅方发布事件。
 */
object AchievementUnlockBus {

    /**
     * events: used by asSharedFlow, tryEmit.
     * events：被 asSharedFlow、tryEmit 使用。
     */
    private val _events = MutableSharedFlow<AchieveToast>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** Event flow, collected by the Presenter / debug panel */
    /** 事件流，Presenter / 调试面板 collect */
    val events: SharedFlow<AchieveToast> = _events.asSharedFlow()

    /** Legacy naming compatibility */
    /** 兼容旧命名 */
    val flow: SharedFlow<AchieveToast> get() = events

    /**
     * Handles emit.
     * 处理发出。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param t parameter of type AchieveToast
     * @param t 类型为 AchieveToast 的参数
     */
    fun emit(t: AchieveToast) {
        _events.tryEmit(t)
    }
}