package site.doramusic.app.achievement.ui

import site.doramusic.app.R

/**
 * 成就图标 key -> 矢量图。图标 key 来自 [site.doramusic.app.achievement.AchievementDef.icon]，
 * 与设计稿的 Material 实心图标一一对应（res/drawable/ic_ach_*.xml）。
 */
object AchIcons {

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
