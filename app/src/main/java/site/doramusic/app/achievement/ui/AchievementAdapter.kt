package site.doramusic.app.achievement.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.achievement.vm.AchieveStatus

interface AchievementAdapterCallback {

    fun onClaim(vm: AchieveItemVM)
    fun onDetail(vm: AchieveItemVM)
    fun onShare(vm: AchieveItemVM)
}

class AchievementAdapter(
    private val accent: Int,
    private val callback: AchievementAdapterCallback,
) : BaseQuickAdapter<AchieveItemVM, BaseViewHolder>(R.layout.item_achievement) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return AchVH(inflater.inflate(R.layout.item_achievement, parent, false))
    }

    override fun convert(holder: BaseViewHolder, item: AchieveItemVM) {
        (holder as AchVH).bind(item, accent, callback)
    }

    override fun onViewRecycled(holder: BaseViewHolder) {
        super.onViewRecycled(holder)
        (holder as AchVH).stopAnims()
    }

    fun indexOfKey(key: String): Int = data.indexOfFirst { it.key == key }

    fun submitList(list: List<AchieveItemVM>) { setList(list) }

    class AchVH(view: View) : BaseViewHolder(view) {
        private val root: View = view.findViewById(R.id.achItemRoot)
        private val badge: FrameLayout = view.findViewById(R.id.achBadgeBox)
        private val badgeIcon: ImageView = view.findViewById(R.id.achBadgeIcon)
        private val name: TextView = view.findViewById(R.id.achName)
        private val desc: TextView = view.findViewById(R.id.achDesc)
        private val hotTag: TextView = view.findViewById(R.id.achHotTag)
        private val progress: ProgressLine = view.findViewById(R.id.achProgress)
        private val progressText: TextView = view.findViewById(R.id.achProgressText)
        private val reward: TextView = view.findViewById(R.id.achReward)
        private val claimBtn: TextView = view.findViewById(R.id.achClaimBtn)
        private var breath: ObjectAnimator? = null

        fun bind(item: AchieveItemVM, accent: Int, callback: AchievementAdapterCallback) {
            val ctx = itemView.context
            badgeIcon.setImageResource(AchIcons.of(item.icon))
            name.text = item.name
            desc.text = item.desc
            reward.text = item.reward.toString()
            hotTag.background = GradientDrawable().apply {
                cornerRadius = ctx.dp(4f); setColor(ctx.getColor(R.color.ach_hot))
            }
            progress.setProgress(item.progress,
                item.target.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), animate = false)
            progressText.text = item.progressText
            progressText.visibility = View.VISIBLE
            root.background = GradientDrawable().apply {
                cornerRadius = ctx.dp(6f)
                setColor(AchTheme.panelFg(ctx))
                if (item.isClaimable || item.highlighted && !item.isClaimed) {
                    setStroke(ctx.dpInt(1f), accent)
                }
            }
            if (item.isClaimed) applyClaimedStyle(ctx, item, accent) else applyNormalStyle(ctx, item, accent)
            if (item.isOngoing) {
                root.isClickable = true
                root.setOnClickListener { callback.onDetail(item) }
            } else {
                root.isClickable = false
                root.setOnClickListener(null)
            }
            bindClaimButton(ctx, item, accent, callback)
        }

        private fun applyNormalStyle(ctx: Context, item: AchieveItemVM, accent: Int) {
            // 恢复默认点击水波纹
            root.foreground = rippleDrawable(ctx)
            val (light, base) = AchTheme.rarityPair(ctx, item.rarity)
            badge.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR, intArrayOf(light, base),
            ).apply { cornerRadius = ctx.dp(6f) }
            badgeIcon.imageTintList =
                android.content.res.ColorStateList.valueOf(AchTheme.onTheme(ctx))
            name.setTextColor(AchTheme.textPrimary(ctx))
            desc.setTextColor(AchTheme.textSecondary(ctx))
            progressText.setTextColor(AchTheme.textSecondary(ctx))
            reward.setTextColor(AchTheme.note(ctx))
            hotTag.visibility = if (item.hot) View.VISIBLE else View.GONE
            progress.setColors(AchTheme.track(ctx), accent)
        }

        private fun applyClaimedStyle(ctx: Context, item: AchieveItemVM, accent: Int) {
            val (light, base) = AchTheme.rarityPair(ctx, item.rarity)
            badge.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR, intArrayOf(light, base),
            ).apply { cornerRadius = ctx.dp(6f) }
            badgeIcon.imageTintList =
                android.content.res.ColorStateList.valueOf(AchTheme.onTheme(ctx))
            name.setTextColor(AchTheme.textPrimary(ctx))
            desc.setTextColor(AchTheme.textSecondary(ctx))
            progressText.setTextColor(AchTheme.textSecondary(ctx))
            reward.setTextColor(AchTheme.note(ctx))
            hotTag.visibility = if (item.hot) View.VISIBLE else View.GONE
            progress.setColors(AchTheme.track(ctx), accent)
            root.foreground = rippleDrawable(ctx)
        }

        private fun rippleDrawable(ctx: Context): Drawable? {
            val ta = ctx.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
            val d = ta.getDrawable(0)
            ta.recycle()
            return d ?: ContextCompat.getDrawable(ctx, android.R.drawable.list_selector_background)
        }

        private fun bindClaimButton(
            ctx: Context, vm: AchieveItemVM, accent: Int,
            callback: AchievementAdapterCallback,
        ) {
            stopBreath()
            claimBtn.translationX = 0f
            claimBtn.alpha = 1f
            claimBtn.isClickable = false
            claimBtn.setOnClickListener(null)
            claimBtn.background = null
            when (vm.status) {
                AchieveStatus.CLAIMED -> {
                    claimBtn.text = ctx.getString(R.string.ach_btn_showoff)
                    claimBtn.setTextColor(accent)
                    claimBtn.background = GradientDrawable().apply {
                        cornerRadius = ctx.dp(5f)
                        setColor(Color.TRANSPARENT)
                        setStroke(ctx.dpInt(1f), accent)
                    }
                    claimBtn.isClickable = true
                    claimBtn.setOnClickListener { callback.onShare(vm) }
                }
                AchieveStatus.CLAIMABLE -> {
                    claimBtn.text = ctx.getString(R.string.ach_btn_claim)
                    claimBtn.background = GradientDrawable().apply {
                        cornerRadius = ctx.dp(5f); setColor(accent)
                    }
                    claimBtn.setTextColor(AchTheme.onTheme(ctx))
                    claimBtn.isClickable = true
                    claimBtn.setOnClickListener { callback.onClaim(vm) }
                    breath = ObjectAnimator.ofFloat(claimBtn, "alpha", 1f, 0.74f).apply {
                        duration = 800
                        repeatMode = ValueAnimator.REVERSE
                        repeatCount = ValueAnimator.INFINITE
                        start()
                    }
                }
                else -> {
                    claimBtn.text = ctx.getString(R.string.ach_btn_ongoing)
                    claimBtn.setTextColor(AchTheme.textSecondary(ctx))
                }
            }
        }

        fun stopBreath() { breath?.cancel(); breath = null; claimBtn.alpha = 1f }

        fun stopAnims() { stopBreath() }
    }
}
