/**
 * File: ReqChannelMsgList.kt
 * 文件：ReqChannelMsgList.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Request model for fetching channel messages, specifying the channel and cursor/count range.
 * 职责：拉取频道消息列表的请求模型，指定频道与游标/数量范围。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import site.doramusic.app.http.BaseReq

/**
 * ReqChannelMsgList — Network / protocol.
 * ReqChannelMsgList — 网络与协议。
 * Request model for fetching channel messages, specifying the channel and cursor/count range.
 * 拉取频道消息列表的请求模型，指定频道与游标/数量范围。
 * Main members: roomId, cursor, msgSeq, limit.
 * 主要成员：roomId、cursor、msgSeq、limit。
 */
data class ReqChannelMsgList(
    // Room ID
    // 房间ID
    val roomId: String,
    // Cursor, null = newest
    // 游标，null = 最新
    val cursor: Long? = null,
    // Atomically incrementing sequence from the backend for message ordering, preventing concurrent overwrites
    // 后端用于标记消息发送顺序的原子递增序号，用于防止被并发写穿
    val msgSeq: Long? = null,
    // Messages fetched per page
    // 每页拉取消息数量
    val limit: Int = 20) : BaseReq() {

    init {
        payload = sort()
    }
}
