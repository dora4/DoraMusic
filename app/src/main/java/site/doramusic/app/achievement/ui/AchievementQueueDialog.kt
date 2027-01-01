/**
 * File: AchievementQueueDialog.kt
 * 文件：AchievementQueueDialog.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: Achievement-unlocked queue dialog: shows one batch of unlocked achievements in a single dialog paged with Next, appending newly unlocked ones to the tail and updating the button state.
 * 职责：「成就达成」队列弹窗：把同一批解锁的成就装在一次弹窗中通过「下一个」翻页，展示期间新达成的成就追加到队尾并刷新按钮状态。
 * Role: Dialog UI
 * 角色：弹窗界面
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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
import dora.util.LogUtils
import site.doramusic.app.R
import site.doramusic.app.achievement.Rarity
import site.doramusic.app.achievement.event.AchToast
import site.doramusic.app.achievement.widget.RarityBadgeView
import site.doramusic.app.util.ThemeSelector

/**
 * Achievement-unlocked queue dialog (the "Achievement Unlocked" dialog in the design).
 * 成就达成队列弹窗（设计稿「成就达成」弹窗）。
 *
 * Show the whole batch of unlocked achievements in one dialog and page through with "Next" instead of closing and reopening per card:
 * 一次把同一批解锁的成就装在弹窗里，用「下一个」翻页，不再关一张弹一张：
 * - Left button: shows "Next" while more are queued (tap to page); at the tail shows "Got it" (tap to close);
 * - 左键：还有下一个时显示「下一个」，点击翻页；到队尾显示「知道了」，点击关闭；
 * - Right button: always "Go claim", jumps to the achievement center with the current key auto-highlighted;
 * - 右键：始终「前往领取」，带当前成就 key 跳成就中心自动高亮；
 * - The quality badge keeps only the icon and gradient, hiding the quality text per the design;
 * - 品质徽章只保留图标与渐变，按设计稿隐藏品质文字；
 * - The page counter is shown only when multiple achievements stack; hidden for a single one.
 * - 页码仅在多条叠加时显示，单个成就隐藏。
 *
 * Achievement-unlocked queue dialog: shows one batch of unlocked achievements in a single dialog paged with Next, appending newly unlocked ones to the tail and updating the button state.
 * 「成就达成」队列弹窗：把同一批解锁的成就装在一次弹窗中通过「下一个」翻页，展示期间新达成的成就追加到队尾并刷新按钮状态。
 * Main members: activity, onClosed, items, index, badge, tvAchieved, tvDesc, tvGain.
 * 主要成员：activity、onClosed、items、index、badge、tvAchieved、tvDesc、tvGain。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class AchievementQueueDialog(
    private val activity: Activity,
    toasts: List<AchToast>,
    private val onClosed: () -> Unit,
) : Dialog(activity, R.style.AchDialogTheme) {

    /**
     * items: used by toMutableList; initialized to toasts.toMutableList().
     * items：被 toMutableList 使用；初始值为 toasts.toMutableList()。
     */
    private val items = toasts.toMutableList()

    /**
     * index: initialized to 0.
     * 索引：初始值为 0。
     */
    private var index = 0

    /**
     * badge: used by findViewById; type RarityBadgeView.
     * badge：被 findViewById 使用；类型为 RarityBadgeView。
     */
    private lateinit var badge: RarityBadgeView

    /**
     * tv achieved: used by findViewById; type TextView.
     * tv achieved：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvAchieved: TextView

    /**
     * tv desc: used by findViewById; type TextView.
     * tv 描述：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvDesc: TextView

    /**
     * tv gain: used by findViewById; type TextView.
     * tv gain：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvGain: TextView

    /**
     * tv point: used by findViewById; type TextView.
     * tv 音符：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvPoint: TextView

    /**
     * tv pager: used by findViewById; type TextView.
     * tv 分页：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvPager: TextView

    /**
     * button next: used by findViewById; type TextView.
     * 按钮下一首：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var btnNext: TextView

    /**
     * button claim: used by findViewById, setText, setTextColor, onTheme; type TextView.
     * 按钮领取：被 findViewById、setText、setTextColor、onTheme 使用；类型为 TextView。
     */
    private lateinit var btnClaim: TextView

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @return the resulting fun
     * @return 返回函数
     */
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
        // Primary button: go claim (carries the route key so the page auto-highlights the achievement)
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
            // Turns a throwing operation into a Result instead of crashing
            // 将可能抛异常的操作转换为 Result，避免崩溃
            runCatching {
                activity.startActivity(
                    Intent(activity, AchievementCenterActivity::class.java)
                        .putExtra(AchievementCenterActivity.EXTRA_FOCUS_KEY, key),
                )
            }.onFailure {
                // The achievement center failed to open: record the target key for diagnosis
                // 成就中心打开失败：记录目标 key 便于排查
                LogUtils.e("AchievementQueueDialog", "open achievement center failed: $key", it)
            }
        }
        // Secondary button: page to the next if any, otherwise close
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

    /**
     * If more achievements unlock while the dialog is open: append to the tail and refresh the current page's button state
     * 对话框打开期间若解锁了更多成就：追加到尾部并刷新当前页按钮状态
     * @param newToasts new toasts collection
     * @param newToasts new toasts集合
     */
    fun append(newToasts: List<AchToast>) {
        if (newToasts.isEmpty()) return
        items.addAll(newToasts)
        if (isShowing) render()
    }

    /**
     * Handles render.
     * 处理render。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun render() {
        val toast = items[index]
        val rarity = Rarity.of(toast.rarity)
        val iconRes = AchIcons.of(if (toast.icon.isNotEmpty()) toast.icon else "star")

        // Quality badge: the quality text is hidden per the design, keeping only the gradient background + icon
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

        // Page counter: shown only when multiple entries stack
        // 页码：仅叠加多条时显示
        if (items.size > 1) {
            tvPager.visibility = View.VISIBLE
            tvPager.text = activity.getString(R.string.ach_card_progress, index + 1, items.size)
        } else {
            tvPager.visibility = View.GONE
        }

        // Left button: shows "Next" while more are queued (pages forward); at the tail shows "Got it" and closes
        // 左键：还有下一个显示「下一个」并翻页；队尾显示「知道了」并关闭
        btnNext.setText(
            if (index < items.lastIndex) R.string.ach_toast_next else R.string.ach_detail_known
        )
    }
}
