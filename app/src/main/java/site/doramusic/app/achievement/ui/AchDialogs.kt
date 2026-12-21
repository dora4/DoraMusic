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
import site.doramusic.app.R
import site.doramusic.app.achievement.AchCat
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.util.ThemeSelector

/**
 * 两个弹窗：领取奖励、成就详情。代码装配，颜色跟随主题，不用为每套皮肤复制 layout。
 */
object AchDialogs {

    /** 领取成功弹窗：音符 +N / 成就名 / 成就点 */
    fun showClaim(activity: Activity, vm: AchieveItemVM) {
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

    /** 详情弹窗：品质、描述、条件、进度、奖励、总进度条 */
    fun showDetail(activity: Activity, vm: AchieveItemVM) {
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
        // ★ 补：描述行（布局里已加 achDetailDesc）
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

    /** 炫耀成就：系统分享，文案带成就名 + 与普通分享一致的下载链接 */
    fun shareAchievement(activity: Activity, vm: AchieveItemVM) {
        AchHelper.onShare(activity)
        val shareText = activity.getString(R.string.ach_showoff_content, vm.name) +
            "\n" + activity.getString(R.string.share_download_link)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            activity.startActivity(Intent.createChooser(intent,
                activity.getString(R.string.select_sharing_method)))
        }
    }

    private fun show(dialog: Dialog, content: View, widthDimen: Int) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(content)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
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