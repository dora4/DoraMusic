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

class AchievementCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : MaterialCardView(context, attrs, defStyleAttr) {

    private val badge: RarityBadgeView
    private val tvName: TextView
    private val tvDesc: TextView
    private val tvProgress: TextView
    private val tvGain: TextView
    private val bar: ProgressBar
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

    @DrawableRes
    private fun iconOf(category: String): Int = when (category) {
        "listen" -> R.drawable.ic_achv_listen
        "sign" -> R.drawable.ic_achv_sign
        "gallery" -> R.drawable.ic_achv_gallery
        "master" -> R.drawable.ic_achv_master
        else -> R.drawable.ic_achv_explore
    }
}
