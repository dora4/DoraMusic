/**
 * File: FeedbackActivity.kt
 * 文件：FeedbackActivity.kt
 * Package: site.doramusic.app.feedback
 * 包名：site.doramusic.app.feedback
 * Responsibility: Feedback page: edits the feedback text, counts CJK/full-width characters toward the length limit, and assembles device info to submit through FeedbackService.
 * 职责：意见反馈页：编辑反馈内容、统计中英文字符宽度限制字数，并组装设备信息提交 FeedbackService。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.feedback

import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.lifecycleScope

import dora.firebase.SpmUtils
import dora.http.DoraHttp.api
import dora.http.DoraHttp.net
import dora.util.DensityUtils
import dora.util.LogUtils
import dora.util.NetUtils
import dora.util.StatusBarUtils
import dora.util.TextUtils
import dora.util.ViewUtils
import dora.widget.DoraRadioGroup
import dora.widget.DoraTitleBar
import dora.widget.panel.MenuPanelItemRoot
import dora.widget.panel.menu.InputMenuPanelItem
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.databinding.ActivityFeedbackBinding
import site.doramusic.app.http.SecureRequestBuilder
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.ui.activity.BaseSkinActivity
import site.doramusic.app.util.ThemeSelector

/**
 * FeedbackActivity — UI screen (Activity).
 * FeedbackActivity — 界面（Activity）。
 * Feedback page: edits the feedback text, counts CJK/full-width characters toward the length limit, and assembles device info to submit through FeedbackService.
 * 意见反馈页：编辑反馈内容、统计中英文字符宽度限制字数，并组装设备信息提交 FeedbackService。
 * Main members: feedbackType, getLayoutId, onSetStatusBar, skinThemeColor, initData, onIconBackClick, onIconMenuClick, etInput.
 * 主要成员：feedbackType、getLayoutId、onSetStatusBar、skinThemeColor、initData、onIconBackClick、onIconMenuClick、etInput。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread.
 * 关键行为：通过协程/调度器执行，避免占用主线程。
 */
class FeedbackActivity : BaseSkinActivity<ActivityFeedbackBinding>() {

    /**
     * feedback type: initialized to 0.
     * 反馈类型：初始值为 0。
     */
    private var feedbackType = 0

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_feedback
    }

    /**
     * Callback for set status bar.
     * 设置状态栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetStatusBar() {
        val skinThemeColor = ThemeSelector.getThemeColor(this)
        StatusBarUtils.setStatusBarColor(this, skinThemeColor)
    }


    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityFeedbackBinding)
     * @param binding 绑定（ActivityFeedbackBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityFeedbackBinding) {
        ThemeSelector.applyViewThemeStyle(binding.titlebar)
        binding.titlebar.addMenuButton(R.drawable.ic_save,
            resources.getDimension(R.dimen.title_bar_icon_size).toInt())
            .setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

                override fun onIconBackClick(icon: AppCompatImageView) {}

                override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
                    if (!NetUtils.checkNetworkAvailable()) {
                        showLongToast(getString(R.string.no_internet_connection))
                        return
                    }
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_FEEDBACK)
                    SpmUtils.selectContent(this@FeedbackActivity, "提交反馈信息")
                    val etInput = binding.menuPanel.getViewByPosition(
                        0,
                        InputMenuPanelItem.ID_EDIT_TEXT_INPUT
                    ) as EditText
                    val content = ViewUtils.getText(etInput)
                    if (TextUtils.isEmpty(content)) {
                        showShortToast(getString(R.string.please_input_content))
                        return
                    }
                    showShortToast(getString(R.string.submitting_please_wait))
                    net {
                        val req = ReqFeedback(productName = PRODUCT_NAME,
                            feedbackType = feedbackType, feedbackContent = content)
                        val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                        if (body == null) {
                            showShortToast(getString(R.string.failed_to_feedback))
                            return@net
                        }
                        try {
                            val ok = api(FeedbackService::class) { submitFeedback(body.toRequestBody()) }?.data as Boolean
                            if (ok) {
                                showLongToast(getString(R.string.feedback_successfully))
                                finish()
                            } else {
                                showLongToast(getString(R.string.failed_to_feedback))
                            }
                        } catch (e: Exception) {
                            // Submission failed: log the stack and keep the editor open so the text is not lost
                            // 提交失败：记录堆栈并保留编辑页，避免用户输入丢失
                            LogUtils.e("FeedbackActivity", "submit feedback failed", e)
                            showLongToast(getString(R.string.failed_to_feedback))
                        }
                    }
                }
            })
        binding.radioGroup.check(R.id.rb_suggestion)
        binding.radioGroup.setOnCheckedChangeListener(object : DoraRadioGroup.OnCheckedChangeListener {
            override fun onCheckedChanged(
                group: DoraRadioGroup?,
                checkedId: Int
            ) {
                // Branches by state or type to handle each case
                // 按状态或类型分支处理不同场景
                when (checkedId) {
                    R.id.rb_suggestion -> feedbackType = 0
                    R.id.rb_question -> feedbackType = 1
                }
            }
        })
        binding.menuPanel
            .setPanelBgColor(getColor(R.color.colorPanelBg))
            .addMenu(
            InputMenuPanelItem(
                0,
                getString(R.string.feedback_title),
                MenuPanelItemRoot.Span(DensityUtils.DP10),
                getString(R.string.input_feedback_content),
                "",
                null,
                getColor(R.color.colorTextPrimary),
                watcher = object : InputMenuPanelItem.ContentWatcher {
                    override fun onContentChanged(
                        item: InputMenuPanelItem,
                        content: String
                    ) {
                        val used = countCharWidth(content)
                        val text = "$used/512"
                        val usedStr = used.toString()
                        val spanned = SpannableStringBuilder(text).apply {
                            setSpan(
                                ForegroundColorSpan(
                                    ThemeSelector.getThemeColor(this@FeedbackActivity)
                                ),
                                0,
                                usedStr.length,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                            )
                        }
                        binding.tvInputLimit.text = spanned
                    }
                }
            )
        )
        val etInput = binding.menuPanel.getViewByPosition(0, InputMenuPanelItem.ID_EDIT_TEXT_INPUT) as EditText
        etInput.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            DensityUtils.dp2px(240f)
        )
        etInput.gravity = Gravity.TOP
        etInput.isSingleLine = false
        ViewUtils.setMaxLength(etInput, 256, 512)
    }

    /**
     * Computes the character width of a string.
     * 计算字符串占用的字符数。
     * Chinese / full-width character = 2
     * 中文 / 全角字符 = 2
     * other characters = 1
     * 其他字符 = 1
     *
     * @param text text (String)
     * @param text 文本（String）
     * @return the resulting int
     * @return 返回int
     */
    fun countCharWidth(text: String): Int {
        var count = 0
        for (c in text) {
            count += if (isFullWidth(c)) 2 else 1
        }
        return count
    }

    /**
     * Checks whether a character is Chinese / full-width.
     * 判断是否为中文 / 全角字符。
     *
     * @param c parameter of type Char
     * @param c 类型为 Char 的参数
     * @return true when full width holds
     * @return 当full width成立时为 true
     */
    fun isFullWidth(c: Char): Boolean {
        val ub = Character.UnicodeBlock.of(c)
        return ub === Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                ub === Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
                ub === Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
                ub === Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
                ub === Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION ||
                ub === Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS
    }
}