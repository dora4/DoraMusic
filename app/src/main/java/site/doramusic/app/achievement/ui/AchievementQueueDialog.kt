package site.doramusic.app.achievement.ui

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import site.doramusic.app.R
import site.doramusic.app.achievement.Rarity
import site.doramusic.app.achievement.event.AchieveToast
import site.doramusic.app.achievement.widget.RarityBadgeView
import site.doramusic.app.util.ThemeSelector

/**
 * 单张解锁卡弹窗（设计稿「成就达成」弹窗）。
 * 多张排队不在这里做：Presenter 订阅事件流，关一张再弹下一张，天然串行。
 */
class AchievementQueueDialog(
    private val activity: Activity,
    private val toast: AchieveToast,
    private val onClosed: () -> Unit,
) : Dialog(activity, R.style.AchDialogTheme) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val accent = ThemeSelector.getThemeColor(activity)

        val root = View.inflate(activity, R.layout.dialog_achievement_queue, null)

        // 品质徽章：渐变底 + 白色图标
        val rarity = Rarity.of(toast.rarity)
        val (light, base) = AchTheme.rarityPair(activity, rarity)
        // 品质徽章：自绘 View，用 bind() 设置品质 + 图标（无 setRarity）
        val badge: RarityBadgeView = root.findViewById(R.id.badge)
        badge.bind(
            rarity = rarity,
            iconRes = AchIcons.of(if (toast.icon.isNotEmpty()) toast.icon else "star"),
            dimmed = false,
        )
        // 顶部音符图标（弹跳的那个，与徽章是两个元素）
        val note: ImageView = root.findViewById(R.id.iv_note)
        note.setImageResource(AchIcons.of(if (toast.icon.isNotEmpty()) toast.icon else "star"))
        note.imageTintList = android.content.res.ColorStateList.valueOf(AchTheme.note(activity))

        // 文案
        root.findViewById<TextView>(R.id.tv_achieved).text = toast.name
        root.findViewById<TextView>(R.id.tv_desc).text = toast.desc
        root.findViewById<TextView>(R.id.tv_gain).text = "+${toast.reward}"
        root.findViewById<TextView>(R.id.tv_point).text =
            activity.getString(R.string.ach_toast_point, toast.points)
        // 单张弹窗不显示页码
        root.findViewById<TextView>(R.id.tv_pager)?.visibility = View.GONE

        // 主按钮：前往领取（带路由 key，进页面自动高亮）
        val btnClaim: TextView = root.findViewById(R.id.btn_claim)
        btnClaim.background = GradientDrawable().apply {
            cornerRadius = activity.resources.getDimension(R.dimen.ach_dialog_radius) * 0.5f
            setColor(accent)
        }
        btnClaim.setTextColor(AchTheme.onTheme(activity))
        btnClaim.setOnClickListener {
            dismiss()
            runCatching {
                activity.startActivity(
                    Intent(activity, AchievementCenterActivity::class.java)
                        .putExtra(AchievementCenterActivity.EXTRA_FOCUS_KEY, toast.key),
                )
            }
        }

        // 次按钮：下一个 / 关闭
        val btnNext: TextView = root.findViewById(R.id.btn_next)
        btnNext.setOnClickListener { dismiss() }

        setContentView(root)
        window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                activity.resources.getDimensionPixelSize(R.dimen.ach_dialog_queue_width),
                WindowManager.LayoutParams.WRAP_CONTENT,
            )
            setDimAmount(0.5f)
            setGravity(Gravity.CENTER)
        }
        setCanceledOnTouchOutside(true)
        setOnDismissListener { onClosed() }
    }
}