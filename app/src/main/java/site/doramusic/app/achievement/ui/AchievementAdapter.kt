package site.doramusic.app.achievement.ui

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R
import site.doramusic.app.achievement.AchCat
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.achievement.vm.AchieveStatus
import site.doramusic.app.achievement.vm.CategoryVM
import site.doramusic.app.achievement.vm.LevelVM

sealed class AchListItem {
    data class Header(
        val level: LevelVM,
        val tabs: List<CategoryVM>,
        val cat: String,
        val count: Int,
    ) : AchListItem()
    data class Item(val vm: AchieveItemVM) : AchListItem()
}

interface AchievementAdapterCallback {
    fun onTabSelected(cat: String)
    fun onClaim(vm: AchieveItemVM)
    fun onDetail(vm: AchieveItemVM)
}

class AchievementAdapter(
    private val accent: Int,
    private val callback: AchievementAdapterCallback,
) : BaseQuickAdapter<AchListItem, BaseViewHolder>(R.layout.item_achievement) {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }

    override fun getItemViewType(position: Int): Int = when (data[position]) {
        is AchListItem.Header -> TYPE_HEADER
        is AchListItem.Item -> TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderVH(inflater.inflate(R.layout.view_achievement_header, parent, false))
        } else {
            AchVH(inflater.inflate(R.layout.item_achievement, parent, false))
        }
    }

    override fun convert(holder: BaseViewHolder, item: AchListItem) {
        when (item) {
            is AchListItem.Header -> (holder as HeaderVH).bind(item, accent, callback)
            is AchListItem.Item -> (holder as AchVH).bind(item.vm, accent, callback)
        }
    }

    override fun onViewRecycled(holder: BaseViewHolder) {
        super.onViewRecycled(holder)
        if (holder is AchVH) holder.stopBreath()
    }

    fun indexOfKey(key: String): Int =
        data.indexOfFirst { it is AchListItem.Item && it.vm.key == key }

    fun submitList(list: List<AchListItem>) { setList(list) }

    class HeaderVH(view: View) : BaseViewHolder(view) {
        private val card: LinearLayout = view.findViewById(R.id.achLevelCard)
        private val pill: TextView = view.findViewById(R.id.achLevelPill)
        private val sub: TextView = view.findViewById(R.id.achLevelSub)
        private val bar: ProgressLine = view.findViewById(R.id.achLevelBar)
        private val current: TextView = view.findViewById(R.id.achLevelCurrent)
        private val next: TextView = view.findViewById(R.id.achLevelNext)
        private val tabs: LinearLayout = view.findViewById(R.id.achTabs)
        private val listHead: TextView = view.findViewById(R.id.achListHead)
        private val listCount: TextView = view.findViewById(R.id.achListCount)

        fun bind(data: AchListItem.Header, accent: Int, callback: AchievementAdapterCallback) {
            val ctx = itemView.context
            card.background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR, intArrayOf(accent, accent),
            ).apply { cornerRadius = ctx.dp(6f) }
            pill.text = data.level.levelText
            sub.text = data.level.name
            bar.setColors(0x4DFFFFFF.toInt(), Color.WHITE)
            bar.setProgress((data.level.progress * 100).toInt(), 100, animate = false)
            current.text = "${data.level.points} 成就点"
            next.text = if (data.level.nextThreshold == Int.MAX_VALUE) "MAX"
            else "${data.level.nextThreshold} 点"
            listHead.text = AchCat.title(data.cat)
            val countStr = data.count.toString()
            val spannable = SpannableString("共 $countStr 项")
            spannable.setSpan(
                ForegroundColorSpan(accent),
                "共 ".length, "共 ".length + countStr.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            listCount.text = spannable
            buildTabs(ctx, data.tabs, data.cat, accent, callback)
        }

        private fun buildTabs(
            ctx: Context, tabs: List<CategoryVM>, activeCat: String,
            accent: Int, callback: AchievementAdapterCallback,
        ) {
            this@HeaderVH.tabs.removeAllViews()
            val secondary = AchTheme.textSecondary(ctx)
            val lineHeight = maxOf(ctx.dpInt(2.5f), 2)
            val lineWidth = ctx.dpInt(22f)
            AchCat.TABS.forEach { (key, label) ->
                val active = key == activeCat
                val cell = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    isClickable = true; isFocusable = true
                    setOnClickListener { callback.onTabSelected(key) }
                }
                val text = TextView(ctx).apply {
                    this.text = label; textSize = 12.5f; maxLines = 1; gravity = Gravity.CENTER
                    setTextColor(if (active) accent else secondary)
                    if (active) setTypeface(typeface, Typeface.BOLD)
                    setPadding(0, ctx.dpInt(11f), 0, ctx.dpInt(10f))
                }
                cell.addView(text, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                val indicator = View(ctx).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = ctx.dp(2f)
                        setColor(if (active) accent else Color.TRANSPARENT)
                    }
                }
                cell.addView(indicator, LinearLayout.LayoutParams(lineWidth, lineHeight).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                })
                this@HeaderVH.tabs.addView(cell)
            }
        }
    }

    class AchVH(view: View) : BaseViewHolder(view) {
        private val root: LinearLayout = view.findViewById(R.id.achItemRoot)
        private val badge: FrameLayout = view.findViewById(R.id.achBadgeBox)
        private val badgeIcon: ImageView = view.findViewById(R.id.achBadgeIcon)
        private val badgeRarity: TextView = view.findViewById(R.id.achBadgeRarity)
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
            badgeRarity.text = item.rarity.label
            badgeRarity.translationY = ctx.dp(5f)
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

            // —— 卡片背景：已领取=沉底色+弱描边；可领取/高亮=纯白+主题色描边；普通=纯白无描边 ——
            root.background = GradientDrawable().apply {
                cornerRadius = ctx.dp(6f)
                when {
                    item.isClaimed -> {
                        setColor(AchTheme.cardBgDim(ctx))
                        setStroke(ctx.dpInt(1f), AchTheme.claimedStroke(ctx))
                    }
                    item.isClaimable || item.highlighted -> {
                        setColor(AchTheme.panelFg(ctx))
                        setStroke(ctx.dpInt(1f), accent)
                    }
                    else -> setColor(AchTheme.panelFg(ctx))
                }
            }
            if (item.isClaimed) applyClaimedStyle(ctx) else applyNormalStyle(ctx, item, accent)

            root.setOnClickListener { callback.onDetail(item) }
            bindClaimButton(ctx, item, accent, callback)
        }

        private fun applyNormalStyle(ctx: Context, item: AchieveItemVM, accent: Int) {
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
            badgeRarity.setTextColor(AchTheme.onTheme(ctx))
            hotTag.visibility = if (item.hot) View.VISIBLE else View.GONE   // ← 按 JSON hot 字段
            progress.setColors(AchTheme.track(ctx), accent)
        }

        private fun applyClaimedStyle(ctx: Context) {
            val c = AchTheme.claimed(ctx)
            badge.background = GradientDrawable().apply {
                cornerRadius = ctx.dp(6f); setColor(c.badge)
            }
            badgeIcon.imageTintList = null
            badgeRarity.setTextColor(c.name)
            name.setTextColor(c.name)
            desc.setTextColor(c.desc)
            progressText.setTextColor(c.desc)
            reward.setTextColor(c.reward)
            hotTag.visibility = View.GONE
            progress.setColors(AchTheme.track(ctx), c.bar)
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
            claimBtn.setTextColor(AchTheme.textSecondary(ctx))
            when (vm.status) {
                AchieveStatus.CLAIMED -> {
                    claimBtn.text = ctx.getString(R.string.ach_btn_claimed)
                    claimBtn.background = GradientDrawable().apply {
                        cornerRadius = ctx.dp(5f); setColor(AchTheme.claimedBtnBg(ctx))
                    }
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
                        repeatMode = android.animation.ValueAnimator.REVERSE
                        repeatCount = android.animation.ValueAnimator.INFINITE
                        start()
                    }
                }
                else -> claimBtn.text = ctx.getString(R.string.ach_btn_ongoing)
            }
        }

        fun stopBreath() { breath?.cancel(); breath = null; claimBtn.alpha = 1f }
    }
}