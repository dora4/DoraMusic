/**
 * File: AchievementCardView.kt
 * 文件：AchievementCardView.kt
 * Package: site.doramusic.app.achievement.widget
 * 包名：site.doramusic.app.achievement.widget
 * Responsibility: Custom achievement card view: renders icon, title, progress and rarity colors per achievement state and resolves icon keys to vector drawables.
 * 职责：成就卡片自定义 View：按成就状态渲染图标、标题、进度与品质配色，并提供图标 key 到矢量资源的解析。
 * Role: Custom view
 * 角色：自定义控件
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.widget

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.card.MaterialCardView
import site.doramusic.app.R
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.achievement.vm.AchieveStatus
import site.doramusic.app.util.ThemeSelector

/**
 * AchievementCardView — Custom view.
 * AchievementCardView — 自定义控件。
 * Custom achievement card view: renders icon, title, progress and rarity colors per achievement state and resolves icon keys to vector drawables.
 * 成就卡片自定义 View：按成就状态渲染图标、标题、进度与品质配色，并提供图标 key 到矢量资源的解析。
 * Annotations: @JvmOverloads.
 * 注解：@JvmOverloads。
 * Main members: badge, tvName, tvDesc, tvProgress, tvGain, bar, btnClaim, radiusDimen.
 * 主要成员：badge、tvName、tvDesc、tvProgress、tvGain、bar、btnClaim、radiusDimen。
 * Key behavior: Clamps values to safe bounds.
 * 关键行为：对数值做安全边界钳制。
 */
class AchievementCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : MaterialCardView(context, attrs, defStyleAttr) {

    /**
     * badge: used by bind; type RarityBadgeView.
     * badge：被 bind 使用；类型为 RarityBadgeView。
     */
    private val badge: RarityBadgeView
    /**
     * tv name: type TextView.
     * tv 名称：类型为 TextView。
     */
    private val tvName: TextView
    /**
     * tv desc: type TextView.
     * tv 描述：类型为 TextView。
     */
    private val tvDesc: TextView
    /**
     * tv progress: used by getString; type TextView.
     * tv 进度：被 getString 使用；类型为 TextView。
     */
    private val tvProgress: TextView
    /**
     * tv gain: used by setTextColor; type TextView.
     * tv gain：被 setTextColor 使用；类型为 TextView。
     */
    private val tvGain: TextView
    /**
     * bar: used by valueOf; type ProgressBar.
     * 栏：被 valueOf 使用；类型为 ProgressBar。
     */
    private val bar: ProgressBar
    /**
     * button claim: used by getString, setTextColor, setBackgroundResource; type TextView.
     * 按钮领取：被 getString、setTextColor、setBackgroundResource 使用；类型为 TextView。
     */
    private val btnClaim: TextView

    init {
        LayoutInflater.from(context).inflate(R.layout.item_achievement_card, this, true)
        badge = findViewById(R.id.badge)
        tvName = findViewById(R.id.tv_name)
        tvDesc = findViewById(R.id.tv_desc)
        tvProgress = findViewById(R.id.progress)
        tvGain = findViewById(R.id.tv_gain)
        bar = findViewById(R.id.progressBar)
        btnClaim = findViewById(R.id.btn_claim)
        val radiusDimen = resources.getDimension(R.dimen.ach_card_corner)
        radius = radiusDimen
        strokeWidth = 0
        cardElevation = 0f
    }

    /**
     * Binds the target.
     * 绑定目标。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun bind(vm: AchieveItemVM) {
        val theme = ThemeSelector.getThemeColor(context)
        badge.bind(
            rarity = vm.rarity,
            iconRes = iconOf(vm.category),
            dimmed = vm.status == AchieveStatus.CLAIMED
        )
        tvName.text = vm.name
        tvDesc.text = vm.desc
        tvGain.text = "+${vm.reward}"
        tvGain.setTextColor(theme)
        val ongoing = vm.status == AchieveStatus.ONGOING
        bar.isVisible = ongoing
        tvProgress.isVisible = ongoing
        if (ongoing) {
            val targetInt = vm.target.coerceAtLeast(1L).toInt()
            val progressInt = vm.progress.coerceIn(0, vm.target.toInt())
            bar.max = targetInt
            bar.progress = progressInt
            bar.progressTintList = ColorStateList.valueOf(theme)
            tvProgress.text = context.getString(R.string.ach_card_progress, vm.progress, vm.target)
        }
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (vm.status) {
            AchieveStatus.CLAIMABLE -> {
                btnClaim.isVisible = true
                btnClaim.text = context.getString(R.string.ach_card_claim)
                btnClaim.setTextColor(theme)
                btnClaim.setBackgroundResource(R.drawable.bg_achv_claim_btn)
            }
            AchieveStatus.CLAIMED -> {
                btnClaim.isVisible = true
                btnClaim.text = context.getString(R.string.ach_card_claimed)
                val secondary = ContextCompat.getColor(context, R.color.achv_text_secondary)
                btnClaim.setTextColor(secondary)
                btnClaim.setBackgroundResource(R.drawable.bg_achv_claimed_btn)
            }
            AchieveStatus.ONGOING -> {
                btnClaim.isVisible = false
            }
        }
        val strokePx = if (vm.status == AchieveStatus.CLAIMABLE) {
            resources.getDimensionPixelSize(R.dimen.achv_stroke)
        } else {
            0
        }
        strokeWidth = strokePx
        strokeColor = if (vm.status == AchieveStatus.CLAIMABLE) {
            ColorStateList.valueOf(theme).defaultColor
        } else {
            ColorStateList.valueOf(ContextCompat.getColor(context, R.color.transparent)).defaultColor
        }

        val bgColorRes = if (vm.status == AchieveStatus.CLAIMED) {
            R.color.achv_card_bg_dim
        } else {
            R.color.achv_card_bg
        }
        setCardBackgroundColor(ContextCompat.getColor(context, bgColorRes))
    }

    /**
     * Handles icon of.
     * 处理icon 的。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param category category (String)
     * @param category category 参数（类型 String）
     * @return the resulting int
     * @return 返回int
     */
    @DrawableRes
    private fun iconOf(category: String): Int = when (category) {
        "listen" -> R.drawable.ic_achv_listen
        "sign" -> R.drawable.ic_achv_sign
        "gallery" -> R.drawable.ic_achv_gallery
        "master" -> R.drawable.ic_achv_master
        else -> R.drawable.ic_achv_explore
    }
}
