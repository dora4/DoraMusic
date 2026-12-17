package site.doramusic.app.achievement.event

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 解锁事件流：唯一生产者 = Engine，消费者 = 全局队列弹窗（[site.doramusic.app.achievement.AchievementUnlockPresenter]）。
 *
 * 用纯 SharedFlow（不用 Deque 队列）：
 * - 消费方（Presenter）自己维护展示队列，流只负责「有新成就达成」这一事实；
 * - 页面退出期间没有订阅者也不会积压旧卡片，回到页面不会补弹一堆过期提示；
 * - 支持多订阅者（比如埋点、调试面板同时监听）。
 */
object AchievementUnlockBus {

    private val _events = MutableSharedFlow<AchieveToast>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** 事件流，Presenter / 调试面板 collect */
    val events: SharedFlow<AchieveToast> = _events.asSharedFlow()

    /** 兼容旧命名 */
    val flow: SharedFlow<AchieveToast> get() = events

    fun emit(t: AchieveToast) {
        _events.tryEmit(t)
    }
}