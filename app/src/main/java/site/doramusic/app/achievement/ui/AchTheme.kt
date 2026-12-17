package site.doramusic.app.achievement.ui

import android.content.Context
import androidx.core.content.ContextCompat
import site.doramusic.app.R
import site.doramusic.app.achievement.Rarity

object AchTheme {

    fun panelFg(ctx: Context): Int = ctx.color(R.color.ach_panel_fg)
    fun cardBgDim(ctx: Context): Int = ctx.color(R.color.achv_card_bg_dim)
    fun textPrimary(ctx: Context): Int = ctx.color(R.color.ach_text_primary)
    fun textSecondary(ctx: Context): Int = ctx.color(R.color.ach_text_secondary)
    fun track(ctx: Context): Int = ctx.color(R.color.ach_track)
    fun note(ctx: Context): Int = ctx.color(R.color.ach_note)
    fun onTheme(ctx: Context): Int = ctx.color(R.color.ach_on_theme)
    fun claimedStroke(ctx: Context): Int = ctx.color(R.color.achv_stroke_claimed)

    /** 品质渐变(light, base) */
    fun rarityPair(ctx: Context, r: Rarity): Pair<Int, Int> = when (r) {
        Rarity.BRONZE -> ctx.color(R.color.ach_bronze_light) to ctx.color(R.color.ach_bronze)
        Rarity.SILVER -> ctx.color(R.color.ach_silver_light) to ctx.color(R.color.ach_silver)
        Rarity.GOLD -> ctx.color(R.color.ach_gold_light) to ctx.color(R.color.ach_gold)
        Rarity.DIAMOND -> ctx.color(R.color.ach_diamond_light) to ctx.color(R.color.ach_diamond)
        Rarity.LEGEND -> ctx.color(R.color.ach_legend_light) to ctx.color(R.color.ach_legend)
    }

    /** 已领取逐元素灰 */
    data class ClaimedColors(
        val badge: Int, val name: Int, val desc: Int, val bar: Int, val reward: Int,
    )
    fun claimed(ctx: Context): ClaimedColors = ClaimedColors(
        badge = ctx.color(R.color.ach_claimed_badge),
        name = ctx.color(R.color.ach_claimed_name),
        desc = ctx.color(R.color.ach_claimed_desc),
        bar = ctx.color(R.color.ach_claimed_bar),
        reward = ctx.color(R.color.ach_claimed_reward),
    )

    fun claimedBtnBg(ctx: Context): Int = ctx.color(R.color.ach_claimed_btn_bg)

    private fun Context.color(id: Int): Int = ContextCompat.getColor(this, id)
}