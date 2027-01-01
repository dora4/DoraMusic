/**
 * File: AchievementAdapter.kt
 * 文件：AchievementAdapter.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: RecyclerView adapter for the achievement list: binds the normal/claimed/claimable card styles, breathing animation and claim/detail/share callbacks, stopping animations on recycle to avoid leaks.
 * 职责：成就列表 RecyclerView 适配器：绑定常规/已领取/可领取三种卡片样式、呼吸动效、领取与详情/分享回调，并在回收时停止动画避免泄漏。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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
import site.doramusic.app.achievement.vm.AchStatus

/**
 * AchievementAdapterCallback — List adapter.
 * AchievementAdapterCallback — 列表适配器。
 * RecyclerView adapter for the achievement list: binds the normal/claimed/claimable card styles, breathing animation and claim/detail/share callbacks, stopping animations on recycle to avoid leaks.
 * 成就列表 RecyclerView 适配器：绑定常规/已领取/可领取三种卡片样式、呼吸动效、领取与详情/分享回调，并在回收时停止动画避免泄漏。
 * Main members: onClaim, onDetail, onShare.
 * 主要成员：onClaim、onDetail、onShare。
 */
interface AchievementAdapterCallback {

    /**
     * Callback for claim.
     * 领取的回调。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun onClaim(vm: AchieveItemVM)

    /**
     * Callback for detail.
     * 详情的回调。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun onDetail(vm: AchieveItemVM)

    /**
     * Callback for share.
     * 分享的回调。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun onShare(vm: AchieveItemVM)
}

/**
 * AchievementAdapter — List adapter.
 * AchievementAdapter — 列表适配器。
 * RecyclerView adapter for the achievement list: binds the normal/claimed/claimable card styles, breathing animation and claim/detail/share callbacks, stopping animations on recycle to avoid leaks.
 * 成就列表 RecyclerView 适配器：绑定常规/已领取/可领取三种卡片样式、呼吸动效、领取与详情/分享回调，并在回收时停止动画避免泄漏。
 * Main members: accent, callback, onCreateViewHolder, inflater, convert, onViewRecycled, indexOfKey, submitList.
 * 主要成员：accent、callback、onCreateViewHolder、inflater、convert、onViewRecycled、indexOfKey、submitList。
 */
class AchievementAdapter(
    private val accent: Int,
    private val callback: AchievementAdapterCallback,
) : BaseQuickAdapter<AchieveItemVM, BaseViewHolder>(R.layout.item_achievement) {

    /**
     * Callback for create view holder.
     * 创建视图 ViewHolder的回调。
     * @param parent parent (ViewGroup)
     * @param parent parent 参数（类型 ViewGroup）
     * @param viewType view type (Int)
     * @param viewType 视图类型（Int）
     * @return the resulting base view holder
     * @return 返回base 视图 ViewHolder
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return AchVH(inflater.inflate(R.layout.item_achievement, parent, false))
    }

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (AchieveItemVM)
     * @param item 条目（AchieveItemVM）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: AchieveItemVM) {
        (holder as AchVH).bind(item, accent, callback)
    }

    /**
     * Callback for view recycled.
     * 视图 recycled的回调。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onViewRecycled(holder: BaseViewHolder) {
        super.onViewRecycled(holder)
        (holder as AchVH).stopAnims()
    }

    /**
     * Handles index of key.
     * 处理索引的键。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting int
     * @return 返回int
     */
    fun indexOfKey(key: String): Int = data.indexOfFirst { it.key == key }

    /**
     * Submits list.
     * 提交列表。
     * @param list list (List<AchieveItemVM>)
     * @param list 列表（List<AchieveItemVM>）
     */
    fun submitList(list: List<AchieveItemVM>) { setList(list) }

    /**
     * AchVH — List adapter.
     * AchVH — 列表适配器。
     * RecyclerView adapter for the achievement list: binds the normal/claimed/claimable card styles, breathing animation and claim/detail/share callbacks, stopping animations on recycle to avoid leaks.
     * 成就列表 RecyclerView 适配器：绑定常规/已领取/可领取三种卡片样式、呼吸动效、领取与详情/分享回调，并在回收时停止动画避免泄漏。
     * Main members: root, badge, badgeIcon, name, desc, hotTag, progress, progressText.
     * 主要成员：root、badge、badgeIcon、name、desc、hotTag、progress、progressText。
     * Key behavior: Updates views or list rendering.
     * 关键行为：更新视图或列表渲染。
     */
    class AchVH(view: View) : BaseViewHolder(view) {
        /**
         * root: used by findViewById, onDetail, setOnClickListener; initialized to view.findViewById(R.id.achItemRoot); type View.
         * root：被 findViewById、onDetail、setOnClickListener 使用；初始值为 view.findViewById(R.id.achItemRoot)；类型为 View。
         */
        private val root: View = view.findViewById(R.id.achItemRoot)
        /**
         * badge: used by findViewById; initialized to view.findViewById(R.id.achBadgeBox); type FrameLayout.
         * badge：被 findViewById 使用；初始值为 view.findViewById(R.id.achBadgeBox)；类型为 FrameLayout。
         */
        private val badge: FrameLayout = view.findViewById(R.id.achBadgeBox)
        /**
         * badge icon: used by findViewById, setImageResource, of; initialized to view.findViewById(R.id.achBadgeIcon); type ImageView.
         * badge icon：被 findViewById、setImageResource、of 使用；初始值为 view.findViewById(R.id.achBadgeIcon)；类型为 ImageView。
         */
        private val badgeIcon: ImageView = view.findViewById(R.id.achBadgeIcon)
        /**
         * name: used by findViewById; initialized to view.findViewById(R.id.achName); type TextView.
         * 名称：被 findViewById 使用；初始值为 view.findViewById(R.id.achName)；类型为 TextView。
         */
        private val name: TextView = view.findViewById(R.id.achName)
        /**
         * desc: used by findViewById; initialized to view.findViewById(R.id.achDesc); type TextView.
         * 描述：被 findViewById 使用；初始值为 view.findViewById(R.id.achDesc)；类型为 TextView。
         */
        private val desc: TextView = view.findViewById(R.id.achDesc)
        /**
         * hot tag: used by findViewById; initialized to view.findViewById(R.id.achHotTag); type TextView.
         * hot 标签：被 findViewById 使用；初始值为 view.findViewById(R.id.achHotTag)；类型为 TextView。
         */
        private val hotTag: TextView = view.findViewById(R.id.achHotTag)
        /**
         * progress: used by findViewById, setProgress; initialized to view.findViewById(R.id.achProgress); type ProgressLine.
         * 进度：被 findViewById、setProgress 使用；初始值为 view.findViewById(R.id.achProgress)；类型为 ProgressLine。
         */
        private val progress: ProgressLine = view.findViewById(R.id.achProgress)
        /**
         * progress text: used by findViewById; initialized to view.findViewById(R.id.achProgressText); type TextView.
         * 进度文本：被 findViewById 使用；初始值为 view.findViewById(R.id.achProgressText)；类型为 TextView。
         */
        private val progressText: TextView = view.findViewById(R.id.achProgressText)
        /**
         * reward: used by findViewById; initialized to view.findViewById(R.id.achReward); type TextView.
         * 奖励：被 findViewById 使用；初始值为 view.findViewById(R.id.achReward)；类型为 TextView。
         */
        private val reward: TextView = view.findViewById(R.id.achReward)
        /**
         * claim button: used by findViewById; initialized to view.findViewById(R.id.achClaimBtn); type TextView.
         * 领取按钮：被 findViewById 使用；初始值为 view.findViewById(R.id.achClaimBtn)；类型为 TextView。
         */
        private val claimBtn: TextView = view.findViewById(R.id.achClaimBtn)
        /**
         * breath: initialized to null; type ObjectAnimator?.
         * breath：初始值为 null；类型为 ObjectAnimator?。
         */
        private var breath: ObjectAnimator? = null

        /**
         * Binds the target.
         * 绑定目标。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * - Branches into 3 conditional paths for the different states.
         * - 根据状态分为 3 个条件分支。
         * @param item item (AchieveItemVM)
         * @param item 条目（AchieveItemVM）
         * @param accent accent (Int)
         * @param accent accent 参数（类型 Int）
         * @param callback callback that receives the result
         * @param callback 接收结果回调的对象
         */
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
            if (item.isClaimed) applyClaimedAchievementStyle(ctx, item, accent) else applyNormalAchievementStyle(ctx, item, accent)
            if (item.isOngoing) {
                root.isClickable = true
                root.setOnClickListener { callback.onDetail(item) }
            } else {
                root.isClickable = false
                root.setOnClickListener(null)
            }
            bindClaimButton(ctx, item, accent, callback)
        }

        /**
         * Applies normal style.
         * 应用normal style。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param ctx ctx (Context)
         * @param ctx ctx 参数（类型 Context）
         * @param item item (AchieveItemVM)
         * @param item 条目（AchieveItemVM）
         * @param accent accent (Int)
         * @param accent accent 参数（类型 Int）
         * @return the resulting fun
         * @return 返回函数
         */
        private fun applyNormalAchievementStyle(ctx: Context, item: AchieveItemVM, accent: Int) {
            // Restore the default click ripple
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

        /**
         * Applies claimed style.
         * 应用已领取 style。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param ctx ctx (Context)
         * @param ctx ctx 参数（类型 Context）
         * @param item item (AchieveItemVM)
         * @param item 条目（AchieveItemVM）
         * @param accent accent (Int)
         * @param accent accent 参数（类型 Int）
         * @return the resulting fun
         * @return 返回函数
         */
        private fun applyClaimedAchievementStyle(ctx: Context, item: AchieveItemVM, accent: Int) {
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

        /**
         * Handles ripple drawable.
         * 处理ripple drawable。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param ctx ctx (Context)
         * @param ctx ctx 参数（类型 Context）
         * @return the resulting drawable, or null when unavailable
         * @return 返回drawable，不可用时为 null
         */
        private fun rippleDrawable(ctx: Context): Drawable? {
            val ta = ctx.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
            val d = ta.getDrawable(0)
            ta.recycle()
            return d ?: ContextCompat.getDrawable(ctx, android.R.drawable.list_selector_background)
        }

        /**
         * Binds claim button.
         * 绑定领取 button。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param ctx ctx (Context)
         * @param ctx ctx 参数（类型 Context）
         * @param vm parameter of type AchieveItemVM
         * @param vm 类型为 AchieveItemVM 的参数
         * @param accent accent (Int)
         * @param accent accent 参数（类型 Int）
         * @param callback callback that receives the result
         * @param callback 接收结果回调的对象
         * @return the resulting fun
         * @return 返回函数
         */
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
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (vm.status) {
                AchStatus.CLAIMED -> {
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
                AchStatus.CLAIMABLE -> {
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

        /**
         * Stops breath.
         * 停止breath。
         */
        fun stopBreath() { breath?.cancel(); breath = null; claimBtn.alpha = 1f }

        /**
         * Stops anims.
         * 停止anims。
         */
        fun stopAnims() { stopBreath() }
    }
}
