/**
 * File: ChannelMsgDispatcher.kt
 * 文件：ChannelMsgDispatcher.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Unified channel message dispatcher: tracks the highest received message sequence to avoid duplicate dispatch when the WebSocket backfills after reconnecting, with initialization and reset.
 * 职责：频道消息统一分发器：维护已接收消息的最大序号，防止 WebSocket 重连补包时重复分发，并提供初始化与重置。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import dora.util.RxBus
import java.util.concurrent.atomic.AtomicLong

/**
 * Used for unified message dispatch.
 * 用于统一分发消息。
 *
 * Unified channel message dispatcher: tracks the highest received message sequence to avoid duplicate dispatch when the WebSocket backfills after reconnecting, with initialization and reset.
 * 频道消息统一分发器：维护已接收消息的最大序号，防止 WebSocket 重连补包时重复分发，并提供初始化与重置。
 * Main members: localMaxMsgSeq, getMaxSeq, initMaxSeq, dispatch, seq, last, reset.
 * 主要成员：localMaxMsgSeq、getMaxSeq、initMaxSeq、dispatch、seq、last、reset。
 * Key behavior: Guards shared state for multi-threaded access; Publishes an event to subscribers.
 * 关键行为：保护多线程访问下的共享状态；向订阅方发布事件。
 */
object ChannelMsgDispatcher {

    /**
     * local max message seq: used by get, set, compareAndSet; initialized to AtomicLong(0).
     * 本地最大消息 seq：被 get、set、compareAndSet 使用；初始值为 AtomicLong(0)。
     */
    private val localMaxMsgSeq = AtomicLong(0)

    /**
     * Returns max seq.
     * 返回最大 seq。
     * @return the resulting long
     * @return 返回长按
     */
    fun getMaxSeq() : Long {
        return localMaxMsgSeq.get()
    }

    /**
     * Initializes max seq.
     * 初始化最大 seq。
     * @param seq seq (Long)
     * @param seq seq 参数（类型 Long）
     */
    fun initializeMaxSequence(seq: Long) {
        localMaxMsgSeq.set(seq)
    }

    /**
     * Handles dispatch.
     * 处理分发。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param msg message text or object
     * @param msg 消息文本或对象
     */
    fun dispatch(msg: DoraChannelMsg) {
        val seq = msg.msgSeq
        val last = localMaxMsgSeq.get()
        // Preserve order, de-duplicate
        // 保证顺序，去重
        if (seq <= last) return
        if (!localMaxMsgSeq.compareAndSet(last, seq)) {
            return
        }
        RxBus.getInstance().post(ChannelMsgEvent(msg))
    }

    /**
     * Resets to the initial state.
     * 重置到初始状态。
     */
    fun reset() {
        localMaxMsgSeq.set(0)
    }
}
