/**
 * File: ReqDeleteChannelMsg.kt
 * 文件：ReqDeleteChannelMsg.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Request model for deleting a channel message, carrying the target message identifier.
 * 职责：删除频道消息的请求模型，携带目标消息标识。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import site.doramusic.app.http.BaseReq

/**
 * ReqDeleteChannelMsg — Network / protocol.
 * ReqDeleteChannelMsg — 网络与协议。
 * Request model for deleting a channel message, carrying the target message identifier.
 * 删除频道消息的请求模型，携带目标消息标识。
 * Main members: roomId, msgId.
 * 主要成员：roomId、msgId。
 */
data class ReqDeleteChannelMsg(
                     // Room ID
                     // 房间ID
                     val roomId: String,
                     // Message ID
                     // 消息ID
                     val msgId: Long) : BaseReq() {
    init {
        payload = sort()
    }
}