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
import android.widget.TextView
import site.doramusic.app.R
import site.doramusic.app.achievement.Rarity
import site.doramusic.app.achievement.event.AchieveToast
import site.doramusic.app.achievement.widget.RarityBadgeView
import site.doramusic.app.util.ThemeSelector

/**
 * 成就达成队列弹窗（设计稿「成就达成」弹窗）。
 *
 * 一次把同一批解锁的成就装在弹窗里，用「下一个」翻页，不再关一张弹一张：
 * - 左键：还有下一个时显示「下一个」，点击翻页；到队尾显示「知道了」，点击关闭；
 * - 右键：始终「前往领取」，带当前成就 key 跳成就中心自动高亮；
 * - 品质徽章只保留图标与渐变，按设计稿隐藏品质文字；
 * - 页码仅在多条叠加时显示，单个成就隐藏。
 */
class AchievementQueueDialog(
    private val activity: Activity,
    toasts: List<AchieveToast>,
    private val onClosed: () -> Unit,
) : Dialog(activity, R.style.AchDialogTheme) {

    private val items = toasts.toMutableList()
    private var index = 0

    private lateinit var badge: RarityBadgeView
    private lateinit var tvAchieved: TextView
    private lateinit var tvDesc: TextView
    private lateinit var tvGain: TextView
    private lateinit var tvPoint: TextView
    private lateinit var tvPager: TextView
    private lateinit var btnNext: TextView
    private lateinit var btnClaim: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val accent = ThemeSelector.getThemeColor(activity)

        val root = View.inflate(activity, R.layout.dialog_achievement_queue, null)
        badge = root.findViewById(R.id.badge)
        tvAchieved = root.findViewById(R.id.tv_achieved)
        tvDesc = root.findViewById(R.id.tv_desc)
        tvGain = root.findViewById(R.id.tv_gain)
        tvPoint = root.findViewById(R.id.tv_point)
        tvPager = root.findViewById(R.id.tv_pager)
        btnNext = root.findViewById(R.id.btn_next)
        btnClaim = root.findViewById(R.id.btn_claim)

        // 主按钮：前往领取（带路由 key，进页面自动高亮当前成就）
        btnClaim.setText(R.string.ach_toast_go)
        btnClaim.background = GradientDrawable().apply {
            cornerRadius = activity.resources.getDimension(R.dimen.ach_dialog_radius) * 0.5f
            setColor(accent)
        }
        btnClaim.setTextColor(AchTheme.onTheme(activity))
        btnClaim.setOnClickListener {
            val key = items[index].key
            dismiss()
            runCatching {
                activity.startActivity(
                    Intent(activity, AchievementCenterActivity::class.java)
                        .putExtra(AchievementCenterActivity.EXTRA_FOCUS_KEY, key),
                )
            }
        }

        // 次按钮：还有下一个则翻页，否则关闭
        btnNext.setOnClickListener {
            if (index < items.lastIndex) {
                index++
                render()
            } else {
                dismiss()
            }
        }

        render()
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

    /** 弹窗展示期间又有成就达成：追加到队尾，并刷新当前页按钮状态 */
    fun append(newToasts: List<AchieveToast>) {
        if (newToasts.isEmpty()) return
        items.addAll(newToasts)
        if (isShowing) render()
    }

    private fun render() {
        val toast = items[index]
        val rarity = Rarity.of(toast.rarity)
        val iconRes = AchIcons.of(if (toast.icon.isNotEmpty()) toast.icon else "star")

        // 品质徽章：按设计稿隐藏品质文字，仅保留渐变底 + 图标
        badge.bind(
            rarity = rarity,
            iconRes = iconRes,
            dimmed = false,
            showLabel = false,
        )
        tvAchieved.text = toast.name
        tvDesc.text = toast.desc
        tvGain.text = "+${toast.reward}"
        tvPoint.text = activity.getString(R.string.ach_toast_point, toast.points)

        // 页码：仅叠加多条时显示
        if (items.size > 1) {
            tvPager.visibility = View.VISIBLE
            tvPager.text = activity.getString(R.string.ach_card_progress, index + 1, items.size)
        } else {
            tvPager.visibility = View.GONE
        }

        // 左键：还有下一个显示「下一个」并翻页；队尾显示「知道了」并关闭
        btnNext.setText(
            if (index < items.lastIndex) R.string.ach_toast_next else R.string.ach_detail_known
        )
    }
}
