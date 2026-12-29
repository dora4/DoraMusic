/**
 * File: ChannelMsgEvent.kt
 * 文件：ChannelMsgEvent.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Event payload for an arriving channel message, notifying subscribers of messages received over the WebSocket.
 * 职责：频道消息到达的事件载体，用于把 WebSocket 收到的消息通知给订阅方。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

/**
 * ChannelMsgEvent — Event definition.
 * ChannelMsgEvent — 事件定义。
 * Event payload for an arriving channel message, notifying subscribers of messages received over the WebSocket.
 * 频道消息到达的事件载体，用于把 WebSocket 收到的消息通知给订阅方。
 * Main members: msg.
 * 主要成员：msg。
 */
data class ChannelMsgEvent(val msg: DoraChannelMsg)