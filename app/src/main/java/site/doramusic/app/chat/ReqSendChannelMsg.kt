/**
 * File: ReqSendChannelMsg.kt
 * 文件：ReqSendChannelMsg.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Request model for sending a channel message, carrying channel, content and message type.
 * 职责：发送频道消息的请求模型，携带频道、内容与消息类型等字段。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import site.doramusic.app.http.BaseReq

/**
 * ReqSendChannelMsg — Network / protocol.
 * ReqSendChannelMsg — 网络与协议。
 * Request model for sending a channel message, carrying channel, content and message type.
 * 发送频道消息的请求模型，携带频道、内容与消息类型等字段。
 * Main members: roomId, msgType, msgContent.
 * 主要成员：roomId、msgType、msgContent。
 */
data class ReqSendChannelMsg(
                     // Room ID
                     // 房间ID
                     val roomId: String,
                     // Message type: 0 - text
                     // 消息类型：0-文字
                     val msgType: Int,
                     // Message content: text or a JSON string
                     // 消息内容：text或JSON字符串
                     val msgContent: String) : BaseReq() {
    init {
        payload = sort()
    }
}