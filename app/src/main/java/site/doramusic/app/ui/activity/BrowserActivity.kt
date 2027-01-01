/**
 * File: BrowserActivity.kt
 * 文件：BrowserActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: In-app browser page: loads the user agreement/privacy policy and handles back key, picture-in-picture, foreground/background lifecycle and WebView release.
 * 职责：内置浏览器页：加载用户协议/隐私政策等网页，处理返回键、画中画与前后台生命周期及 WebView 释放。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatImageView
import com.alibaba.android.arouter.facade.annotation.Route
import com.just.agentweb.AgentWeb
import com.just.agentweb.WebIndicator
import dora.util.IntentUtils
import dora.util.StatusBarUtils
import dora.util.ViewUtils
import dora.widget.DoraTitleBar
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TITLE
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_URL
import site.doramusic.app.databinding.ActivityBrowserBinding
import site.doramusic.app.util.ThemeSelector

/**
 * Browser page, mainly for loading the user agreement and privacy policy.
 * 浏览器页面，主要用于加载用户协议和隐私权政策等。
 *
 * In-app browser page: loads the user agreement/privacy policy and handles back key, picture-in-picture, foreground/background lifecycle and WebView release.
 * 内置浏览器页：加载用户协议/隐私政策等网页，处理返回键、画中画与前后台生命周期及 WebView 释放。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: title, url, agentWeb, getLayoutId, onGetExtras, onSetStatusBar, skinThemeColor, onConfigurationChanged.
 * 主要成员：title、url、agentWeb、getLayoutId、onGetExtras、onSetStatusBar、skinThemeColor、onConfigurationChanged。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_BROWSER)
class BrowserActivity : BaseSkinActivity<ActivityBrowserBinding>() {

    /**
     * title: used by getStringExtra; initialized to null; type String?.
     * 标题：被 getStringExtra 使用；初始值为 null；类型为 String?。
     */
    private var title: String? = null

    /**
     * URL: used by getStringExtra, go; initialized to null; type String?.
     * URL：被 getStringExtra、go 使用；初始值为 null；类型为 String?。
     */
    private var url: String? = null

    /**
     * agent web: used by with; initialized to null; type AgentWeb?.
     * agent web：被 with 使用；初始值为 null；类型为 AgentWeb?。
     */
    private var agentWeb: AgentWeb? = null

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_browser
    }

    /**
     * Callback for get extras.
     * 获取 extras的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param action action (String?)
     * @param action 操作（String?）
     * @param bundle data bundle
     * @param bundle 数据 Bundle
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onGetExtras(action: String?, bundle: Bundle?, intent: Intent) {
        title = IntentUtils.getStringExtra(intent, EXTRA_TITLE)
        url = IntentUtils.getStringExtra(intent, EXTRA_URL)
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
     * Callback for configuration changed.
     * configuration 变化的回调。
     * @param newConfig new config (Configuration)
     * @param newConfig new 配置（Configuration）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        ViewUtils.showSystemBar(window)
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityBrowserBinding)
     * @param binding 绑定（ActivityBrowserBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityBrowserBinding) {
        val skinThemeColor = ThemeSelector.getThemeColor(this)
        ThemeSelector.applyViewThemeStyle(binding.titlebar)
        title?.let { binding.titlebar.title = it }
        val webIndicator = WebIndicator(this)
        webIndicator.setColor(skinThemeColor)
        agentWeb = AgentWeb.with(this)
            .setAgentWebParent(
                binding.rlBrowserWebPage,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            .setCustomIndicator(webIndicator)
            .createAgentWeb()
            .ready()
            .go(url)
        binding.titlebar.addMenuButton(R.drawable.ic_min,
                resources.getDimension(R.dimen.title_bar_icon_size).toInt())
        binding.titlebar.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {
            override fun onIconBackClick(icon: AppCompatImageView) {
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
                // Picture-in-picture mode
                // 画中画模式
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    enterPictureInPictureMode()
                }
            }
        })
    }

    /**
     * Callback for picture in picture mode changed.
     * picture in picture 模式变化的回调。
     * @param isInPictureInPictureMode is in picture in picture mode (Boolean)
     * @param isInPictureInPictureMode 判断 in picture in picture 模式（Boolean）
     * @param newConfig new config (Configuration)
     * @param newConfig new 配置（Configuration）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            mBinding.titlebar.visibility = View.GONE
        } else {
            mBinding.titlebar.visibility = View.VISIBLE
        }
    }

    /**
     * Callback for pointer capture changed.
     * pointer capture 变化的回调。
     * @param hasCapture has capture (Boolean)
     * @param hasCapture 判断是否具有 capture（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onPointerCaptureChanged(hasCapture: Boolean) {}

    /**
     * Callback for key down.
     * 键按下的回调。
     * @param keyCode key code (Int)
     * @param keyCode 键代码（Int）
     * @param event event (KeyEvent)
     * @param event 事件（KeyEvent）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return agentWeb?.handleKeyEvent(keyCode, event) ?: super.onKeyDown(keyCode, event)
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Destroy the AgentWeb instance before the activity is destroyed to stop page loading
        // 在 Activity 销毁前销毁 AgentWeb 实例，停止页面加载
        agentWeb?.destroy()
        agentWeb = null
        super.onDestroy()
    }
}