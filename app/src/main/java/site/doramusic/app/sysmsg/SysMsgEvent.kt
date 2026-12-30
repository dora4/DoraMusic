/**
 * File: SysMsgEvent.kt
 * 文件：SysMsgEvent.kt
 * Package: site.doramusic.app.sysmsg
 * 包名：site.doramusic.app.sysmsg
 * Responsibility: System message arrival event notifying subscribers to refresh message hints.
 * 职责：系统消息到达事件，用于通知订阅方刷新消息提示。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sysmsg

/**
 * SysMsgEvent — Event definition.
 * SysMsgEvent — 事件定义。
 * System message arrival event notifying subscribers to refresh message hints.
 * 系统消息到达事件，用于通知订阅方刷新消息提示。
 * Main members: sysMsg.
 * 主要成员：sysMsg。
 */
data class SysMsgEvent(val sysMsg: DoraSysMsg)