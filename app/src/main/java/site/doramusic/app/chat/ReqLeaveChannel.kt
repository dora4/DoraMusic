/**
 * File: ReqLeaveChannel.kt
 * 文件：ReqLeaveChannel.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Request model for leaving a chat channel, kept to preserve protocol completeness.
 * 职责：离开聊天频道的请求模型，保留以维持协议设计完整性。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import site.doramusic.app.http.BaseReq

/**
 * ReqLeaveChannel — Network / protocol.
 * ReqLeaveChannel — 网络与协议。
 * Request model for leaving a chat channel, kept to preserve protocol completeness.
 * 离开聊天频道的请求模型，保留以维持协议设计完整性。
 * Main members: roomId.
 * 主要成员：roomId。
 */
data class ReqLeaveChannel(
                     // Room ID
                     // 房间ID
                     val roomId: String) : BaseReq() {
    init {
        payload = sort()
    }
}