/**
 * File: AchTheme.kt
 * 文件：AchTheme.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: Achievement center theme colors: gradients, claimed greys and strokes per rarity, refreshing card and button colors when a skin change event arrives.
 * 职责：成就中心主题配色：按品质提供渐变、已领取灰度与描边，并监听换肤事件动态刷新卡片与按钮颜色。
 * Role: Theme / styling
 * 角色：主题与样式
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.ui

import android.content.Context
import androidx.core.content.ContextCompat
import site.doramusic.app.R
import site.doramusic.app.achievement.Rarity

/**
 * AchTheme — Theme / styling.
 * AchTheme — 主题与样式。
 * Achievement center theme colors: gradients, claimed greys and strokes per rarity, refreshing card and button colors when a skin change event arrives.
 * 成就中心主题配色：按品质提供渐变、已领取灰度与描边，并监听换肤事件动态刷新卡片与按钮颜色。
 * Main members: panelFg, cardBgDim, textPrimary, textSecondary, track, note, onTheme, claimedStroke.
 * 主要成员：panelFg、cardBgDim、textPrimary、textSecondary、track、note、onTheme、claimedStroke。
 */
object AchTheme {

    /**
     * Handles panel fg.
     * 处理panel fg。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun panelFg(ctx: Context): Int = ctx.color(R.color.ach_panel_fg)

    /**
     * Handles card background dim.
     * 处理卡片背景 dim。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun cardBackgroundDim(ctx: Context): Int = ctx.color(R.color.achv_card_bg_dim)

    /**
     * Handles text primary.
     * 处理文本 primary。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun textPrimary(ctx: Context): Int = ctx.color(R.color.ach_text_primary)

    /**
     * Handles text secondary.
     * 处理文本 secondary。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun textSecondary(ctx: Context): Int = ctx.color(R.color.ach_text_secondary)

    /**
     * Tracks the target.
     * 追踪目标。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun track(ctx: Context): Int = ctx.color(R.color.ach_track)

    /**
     * Handles note.
     * 处理note。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun note(ctx: Context): Int = ctx.color(R.color.ach_note)

    /**
     * Callback for theme.
     * 主题的回调。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun onTheme(ctx: Context): Int = ctx.color(R.color.ach_on_theme)

    /**
     * Handles claimed stroke.
     * 处理已领取描边。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun claimedStroke(ctx: Context): Int = ctx.color(R.color.achv_stroke_claimed)

    /**
     * Quality gradient (light, base)
     * 品质渐变（浅色、基色）
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @param r parameter of type Rarity
     * @param r 类型为 Rarity 的参数
     * @return the resulting pair int int
     * @return 返回pair<int,int>
     */
    fun rarityPair(ctx: Context, r: Rarity): Pair<Int, Int> = when (r) {
        Rarity.BRONZE -> ctx.color(R.color.ach_bronze_light) to ctx.color(R.color.ach_bronze)
        Rarity.SILVER -> ctx.color(R.color.ach_silver_light) to ctx.color(R.color.ach_silver)
        Rarity.GOLD -> ctx.color(R.color.ach_gold_light) to ctx.color(R.color.ach_gold)
        Rarity.DIAMOND -> ctx.color(R.color.ach_diamond_light) to ctx.color(R.color.ach_diamond)
        Rarity.LEGEND -> ctx.color(R.color.ach_legend_light) to ctx.color(R.color.ach_legend)
    }

    /**
     * Claimed items are greyed out individually
     * 已领取条目逐项置灰
     * Achievement center theme colors: gradients, claimed greys and strokes per rarity, refreshing card and button colors when a skin change event arrives.
     * 成就中心主题配色：按品质提供渐变、已领取灰度与描边，并监听换肤事件动态刷新卡片与按钮颜色。
     * Main members: badge, name, desc, bar, reward.
     * 主要成员：badge、name、desc、bar、reward。
     */
    data class ClaimedColors(
        val badge: Int, val name: Int, val desc: Int, val bar: Int, val reward: Int,
    )

    /**
     * Handles claimed.
     * 处理已领取。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting claimed colors
     * @return 返回已领取 colors
     */
    fun claimed(ctx: Context): ClaimedColors = ClaimedColors(
        badge = ctx.color(R.color.ach_claimed_badge),
        name = ctx.color(R.color.ach_claimed_name),
        desc = ctx.color(R.color.ach_claimed_desc),
        bar = ctx.color(R.color.ach_claimed_bar),
        reward = ctx.color(R.color.ach_claimed_reward),
    )

    /**
     * Handles claimed button background.
     * 处理已领取按钮背景。
     * @param ctx ctx (Context)
     * @param ctx ctx 参数（类型 Context）
     * @return the resulting int
     * @return 返回int
     */
    fun claimedButtonBackground(ctx: Context): Int = ctx.color(R.color.ach_claimed_btn_bg)

    /**
     * Handles color.
     * 处理颜色。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @return the resulting int
     * @return 返回int
     */
    private fun Context.color(id: Int): Int = ContextCompat.getColor(this, id)
}