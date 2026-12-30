/**
 * File: WsPacket.kt
 * 文件：WsPacket.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: WebSocket packet protocol model: wraps message type and payload to distinguish chat messages, system messages and business responses.
 * 职责：WebSocket 收发包协议模型：统一封装消息类型与载荷，用于区分聊天消息、系统消息与业务应答。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

/**
 * WsPacket — Data model.
 * WsPacket — 数据模型。
 * WebSocket packet protocol model: wraps message type and payload to distinguish chat messages, system messages and business responses.
 * WebSocket 收发包协议模型：统一封装消息类型与载荷，用于区分聊天消息、系统消息与业务应答。
 * Main members: type, data.
 * 主要成员：type、data。
 */
data class WsPacket<T>(

    /**
     * channel_msg: chat room message.
     * channel_msg：聊天室消息。
     */
    val type: String,
    val data: T?
)