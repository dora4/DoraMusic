/**
 * File: AchIcons.kt
 * 文件：AchIcons.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: Mapping from achievement icon keys to vector drawables, where the key comes from the achievements.json configuration.
 * 职责：成就图标 key 到矢量资源的映射，图标 key 来自 achievements.json 配置。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.ui

import site.doramusic.app.R

/**
 * Achievement icon key -> vector drawable. The icon key comes from [site.doramusic.app.achievement.AchievementDef.icon],
 * 成就图标 key -> 矢量图。图标 key 来自 [site.doramusic.app.achievement.AchievementDef.icon]，
 * Maps one-to-one to the Material filled icons in the design (res/drawable/ic_ach_*.xml).
 * 与设计稿的 Material 实心图标一一对应（res/drawable/ic_ach_*.xml）。
 *
 * Mapping from achievement icon keys to vector drawables, where the key comes from the achievements.json configuration.
 * 成就图标 key 到矢量资源的映射，图标 key 来自 achievements.json 配置。
 * Main members: of.
 * 主要成员：of。
 */
object AchIcons {

    /**
     * Handles of.
     * 处理的。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting int
     * @return 返回int
     */
    fun of(key: String): Int = when (key) {
        "note" -> R.drawable.ic_ach_note
        "music" -> R.drawable.ic_ach_music
        "headphone" -> R.drawable.ic_ach_headphone
        "play" -> R.drawable.ic_ach_play
        "clock" -> R.drawable.ic_ach_clock
        "calendar" -> R.drawable.ic_ach_calendar
        "fire" -> R.drawable.ic_ach_fire
        "moon" -> R.drawable.ic_ach_moon
        "card" -> R.drawable.ic_ach_card
        "book" -> R.drawable.ic_ach_book
        "crown" -> R.drawable.ic_ach_crown
        "star" -> R.drawable.ic_ach_star
        "bolt" -> R.drawable.ic_ach_bolt
        "eq" -> R.drawable.ic_ach_eq
        "shake" -> R.drawable.ic_ach_shake
        "palette" -> R.drawable.ic_ach_palette
        "timer" -> R.drawable.ic_ach_timer
        "heart" -> R.drawable.ic_ach_heart
        "target" -> R.drawable.ic_ach_target
        "drag" -> R.drawable.ic_ach_drag
        "loop" -> R.drawable.ic_ach_loop
        "volume" -> R.drawable.ic_ach_volume
        "scan" -> R.drawable.ic_ach_scan
        "share" -> R.drawable.ic_ach_share
        "chat" -> R.drawable.ic_ach_chat
        "update" -> R.drawable.ic_ach_update
        "image" -> R.drawable.ic_ach_image
        "check" -> R.drawable.ic_ach_check
        "skip" -> R.drawable.ic_ach_skip
        else -> R.drawable.ic_ach_star
    }
}
