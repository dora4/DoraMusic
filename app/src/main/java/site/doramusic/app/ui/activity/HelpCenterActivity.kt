/**
 * File: HelpCenterActivity.kt
 * 文件：HelpCenterActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Help center page showing frequently asked questions and usage notes.
 * 职责：帮助中心页面，展示常见问题与使用说明。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.alibaba.android.arouter.facade.annotation.Route
import dora.util.StatusBarUtils
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityHelpCenterBinding
import site.doramusic.app.R
import site.doramusic.app.util.ThemeSelector

/**
 * HelpCenterActivity — UI screen (Activity).
 * HelpCenterActivity — 界面（Activity）。
 * Help center page showing frequently asked questions and usage notes.
 * 帮助中心页面，展示常见问题与使用说明。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: getLayoutId, onSetStatusBar, initData, inflater, tv1, tv2, tv3.
 * 主要成员：getLayoutId、onSetStatusBar、initData、inflater、tv1、tv2、tv3。
 */
@Route(path = ARoutePath.ACTIVITY_HELP_CENTER)
class HelpCenterActivity : BaseSkinActivity<ActivityHelpCenterBinding>() {

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int = R.layout.activity_help_center

    /**
     * Callback for set status bar.
     * 设置状态栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetStatusBar() {
        StatusBarUtils.setTransparencyStatusBar(this)
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityHelpCenterBinding)
     * @param binding 绑定（ActivityHelpCenterBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityHelpCenterBinding) {
        binding.statusbarHelpCenter.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                StatusBarUtils.getStatusBarHeight()
            )
        ThemeSelector.applyViewThemeStyle(
            binding.statusbarHelpCenter
        )
        ThemeSelector.applyViewThemeStyle(
            binding.titlebarHelpCenter
        )
        val inflater = LayoutInflater.from(this)
        val tv1 = inflater.inflate(R.layout.view_expandable_faq, null) as TextView
        tv1.text = getString(R.string.faq1_a)
        binding.expandFaq1.setContent(tv1)
        binding.expandFaq1.onToggle = { expanded -> }
        val tv2 = inflater.inflate(R.layout.view_expandable_faq, null) as TextView
        tv2.text = getString(R.string.faq2_a)
        binding.expandFaq2.setContent(tv2)
        binding.expandFaq2.onToggle = { expanded -> }
        val tv3 = inflater.inflate(R.layout.view_expandable_faq, null) as TextView
        tv3.text = getString(R.string.faq3_a)
        binding.expandFaq3.setContent(tv3)
        binding.expandFaq3.onToggle = { expanded -> }
    }
}
