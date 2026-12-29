/**
 * File: PlayerBackgroundChangedEvent.kt
 * 文件：PlayerBackgroundChangedEvent.kt
 * Package: site.doramusic.app.event
 * 包名：site.doramusic.app.event
 * Responsibility: Player background changed event carrying the current background resource; null means restoring the default.
 * 职责：播放器背景变化事件：携带当前背景资源，为 null 时表示恢复默认背景。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.event

/**
 * Player background changed event.
 * 播放器背景变化事件。
 *
 * @param backgroundRes current background resource.
 * @param backgroundRes 当前背景资源。
 * null means restoring the default background.
 * 为 null 时表示恢复默认背景。
 *
 * Player background changed event carrying the current background resource; null means restoring the default.
 * 播放器背景变化事件：携带当前背景资源，为 null 时表示恢复默认背景。
 * Main members: backgroundRes.
 * 主要成员：backgroundRes。
 */
data class PlayerBackgroundChangedEvent(
    val backgroundRes: Int?
)