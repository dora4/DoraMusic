/**
 * File: AchDialogs.kt
 * 文件：AchDialogs.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: The two code-built dialogs of the achievement center (claim reward and achievement details): colors follow the current theme so no layout copies are needed per skin, and an achievement share entry is provided.
 * 职责：成就中心的两个纯代码装配弹窗（领取奖励、成就详情）：颜色跟随当前主题，避免为多套皮肤复制 layout，并提供成就分享入口。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.ui

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import dora.util.LogUtils
import site.doramusic.app.R
import site.doramusic.app.achievement.AchCat
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.util.ThemeSelector

/**
 * Two dialogs: claim reward and achievement details. Built in code, colors follow the theme, no layout copies per skin.
 * 两个弹窗：领取奖励、成就详情。代码装配，颜色跟随主题，不用为每套皮肤复制 layout。
 *
 * The two code-built dialogs of the achievement center (claim reward and achievement details): colors follow the current theme so no layout copies are needed per skin, and an achievement share entry is provided.
 * 成就中心的两个纯代码装配弹窗（领取奖励、成就详情）：颜色跟随当前主题，避免为多套皮肤复制 layout，并提供成就分享入口。
 * Main members: showClaim, dialog, view, accent, pt, ok, icon, showDetail.
 * 主要成员：showClaim、dialog、view、accent、pt、ok、icon、showDetail。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
object AchDialogs {

    /**
     * Claim success dialog: notes +N / achievement name / achievement points
     * 领取成功对话框：音符 +N / 成就名称 / 成就音符奖励
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun showClaimAchievementDialog(activity: Activity, vm: AchieveItemVM) {
        val dialog = Dialog(activity, R.style.AchDialogTheme)
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_achievement_claim, null)
        val accent = ThemeSelector.getThemeColor(activity)
        view.findViewById<ImageView>(R.id.achClaimIcon).setImageResource(R.drawable.ic_ach_note)
        view.findViewById<TextView>(R.id.achClaimGain).text = "+${vm.reward}"
        view.findViewById<TextView>(R.id.achClaimName).text = vm.name
        val pt = view.findViewById<TextView>(R.id.achClaimPt)
        pt.text = activity.getString(R.string.ach_claim_points_format, vm.points)
        pt.setTextColor(accent)
        val ok = view.findViewById<TextView>(R.id.achClaimOk)
        ok.background = GradientDrawable().apply {
            cornerRadius = activity.dp(6f)
            setColor(accent)
        }
        ok.setOnClickListener { dialog.dismiss() }
        val icon = view.findViewById<ImageView>(R.id.achClaimIcon)
        icon.animate().rotation(-8f).setDuration(280).withEndAction {
            icon.animate().rotation(8f).setDuration(280).withEndAction {
                icon.animate().rotation(0f).setDuration(240).start()
            }.start()
        }.start()
        show(dialog, view, R.dimen.ach_dialog_claim_width)
    }

    /**
     * Detail dialog: quality, description, requirement, progress, reward, overall progress bar
     * 详情对话框：品质、描述、要求、进度、奖励、总进度条
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun showDetailView(activity: Activity, vm: AchieveItemVM) {
        val dialog = Dialog(activity, R.style.AchDialogTheme)
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_achievement_detail, null)
        val accent = ThemeSelector.getThemeColor(activity)
        val (light, base) = AchTheme.rarityPair(activity, vm.rarity)
        view.findViewById<FrameLayout>(R.id.achDetailBadgeBox).background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(light, base),
        ).apply { cornerRadius = activity.dp(6f) }
        view.findViewById<ImageView>(R.id.achDetailBadgeIcon).setImageResource(AchIcons.of(vm.icon))
        view.findViewById<TextView>(R.id.achDetailName).text = vm.name
        view.findViewById<TextView>(R.id.achDetailRarity).text =
            activity.getString(R.string.ach_detail_rarity_format, AchCat.title(vm.category), vm.rarity.label)
        // Added: description row (achDetailDesc is already in the layout)
        // 补：描述行（布局里已加 achDetailDesc）
        view.findViewById<TextView>(R.id.achDetailDesc)?.text = vm.desc
        view.findViewById<TextView>(R.id.achDetailCondition).text =
            activity.getString(R.string.ach_condition_format, vm.target, vm.unitLabel)
        view.findViewById<TextView>(R.id.achDetailProgress).text = vm.progressText
        view.findViewById<TextView>(R.id.achDetailReward).text =
            activity.getString(R.string.ach_detail_reward_format, vm.reward)
        view.findViewById<TextView>(R.id.achDetailPoints).text =
            activity.getString(R.string.ach_detail_points_format, vm.points)
        listOf(
            R.id.achDetailCondition,
            R.id.achDetailProgress,
            R.id.achDetailReward,
            R.id.achDetailPoints,
        ).forEach { view.findViewById<TextView>(it).setTextColor(accent) }
        val bar = view.findViewById<ProgressLine>(R.id.achDetailBar)
        bar.setColors(AchTheme.track(activity), accent)
        bar.setProgress(vm.progress, vm.target.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        val ok = view.findViewById<TextView>(R.id.achDetailOk)
        ok.background = GradientDrawable().apply {
            cornerRadius = activity.dp(6f)
            setColor(accent)
        }
        // Claimed: "Show off" to share with friends; otherwise: Got it
        // 已领取：「我要炫耀」，可分享给好友；其余：知道了
        ok.text = if (vm.isClaimed) {
            activity.getString(R.string.ach_btn_showoff)
        } else {
            activity.getString(R.string.ach_detail_known)
        }
        ok.setOnClickListener {
            dialog.dismiss()
            if (vm.isClaimed) shareAchievement(activity, vm)
        }
        show(dialog, view, R.dimen.ach_dialog_detail_width)
    }

    /**
     * Show-off achievement: system share with the achievement name plus the same download link as regular sharing
     * 炫耀成就：调用系统分享，包含成就名称与普通分享相同的下载链接
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     */
    fun shareAchievement(activity: Activity, vm: AchieveItemVM) {
        AchHelper.onShare(activity)
        val shareText = activity.getString(R.string.ach_showoff_content, vm.name) +
            "\n" + activity.getString(R.string.share_download_link)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching {
            activity.startActivity(Intent.createChooser(intent,
                activity.getString(R.string.select_sharing_method)))
        }.onFailure {
            // No activity can handle the share intent; log it instead of failing silently
            // 没有任何 Activity 能处理分享 Intent：记录日志，不再静默失败
            LogUtils.e("AchDialogs", "launch share chooser failed", it)
        }
    }

    /**
     * Shows the target.
     * 显示目标。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param dialog dialog (Dialog)
     * @param dialog 对话框（Dialog）
     * @param content content (View)
     * @param content 内容（View）
     * @param widthDimen width dimen (Int)
     * @param widthDimen width dimen 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun show(dialog: Dialog, content: View, widthDimen: Int) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(content)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            // Fixed width (282/292dp) with wrap height; no longer WRAP_CONTENT so it is not squeezed narrow
            // 固定宽度（282/292dp），高度仍 wrap；不再 WRAP_CONTENT 导致被挤窄
            setLayout(
                content.resources.getDimensionPixelSize(widthDimen),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setDimAmount(0.55f)
        }
        dialog.setCanceledOnTouchOutside(true)
        dialog.show()
        content.scaleX = 0.82f
        content.scaleY = 0.82f
        content.alpha = 0f
        content.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220).start()
    }
}