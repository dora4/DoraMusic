/**
 * File: SendMsgResult.kt
 * 文件：SendMsgResult.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Lightweight result model for message sending, letting the UI tell success from failure.
 * 职责：消息发送结果的轻量数据模型，供 UI 判断发送成功与否。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

/**
 * SendMsgResult — Data model.
 * SendMsgResult — 数据模型。
 * Lightweight result model for message sending, letting the UI tell success from failure.
 * 消息发送结果的轻量数据模型，供 UI 判断发送成功与否。
 * Main members: msgId, msgSeq.
 * 主要成员：msgId、msgSeq。
 */
data class SendMsgResult(
    val msgId: Long,
    val msgSeq: Long
)