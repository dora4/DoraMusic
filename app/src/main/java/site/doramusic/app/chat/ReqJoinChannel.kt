/**
 * File: ReqJoinChannel.kt
 * 文件：ReqJoinChannel.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Request model for joining a chat channel; messages may only be sent after joining.
 * 职责：加入聊天频道的请求模型，加入后才允许在该频道发送消息。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import site.doramusic.app.http.BaseReq

/**
 * ReqJoinChannel — Network / protocol.
 * ReqJoinChannel — 网络与协议。
 * Request model for joining a chat channel; messages may only be sent after joining.
 * 加入聊天频道的请求模型，加入后才允许在该频道发送消息。
 * Main members: roomId.
 * 主要成员：roomId。
 */
data class ReqJoinChannel(
                     // Room ID
                     // 房间ID
                     val roomId: String) : BaseReq() {
    init {
        payload = sort()
    }
}