/**
 * File: DoraChannelMsgList.kt
 * 文件：DoraChannelMsgList.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Response wrapper for the channel message list, used to deserialize batch-fetched messages.
 * 职责：频道消息列表响应包装模型，用于反序列化批量拉取的消息结果。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

/**
 * DoraChannelMsgList — Data model.
 * DoraChannelMsgList — 数据模型。
 * Response wrapper for the channel message list, used to deserialize batch-fetched messages.
 * 频道消息列表响应包装模型，用于反序列化批量拉取的消息结果。
 * Main members: list, nextCursor, hasMore.
 * 主要成员：list、nextCursor、hasMore。
 */
data class DoraChannelMsgList(
    val list: List<DoraChannelMsg>,
    // next page cursor
    // 下一页游标
    val nextCursor: Long?,
    val hasMore: Boolean
)
