/**
 * File: ProtocolActivity.kt
 * 文件：ProtocolActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: User agreement and privacy policy page: picks localized text by system language and simplified/traditional Chinese, and exposes a JsBridge for web-native interaction.
 * 职责：用户协议与隐私政策页：按系统语言与简繁体选择本地化协议文本，内含 JsBridge 供网页与原生交互。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import com.alibaba.android.arouter.facade.annotation.Route
import dora.util.StatusBarUtils
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TITLE
import site.doramusic.app.databinding.ActivityProtocolBinding
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.util.ThemeSelector
import java.util.Locale

/**
 * User agreement and privacy policy.
 * 用户协议和隐私政策。
 *
 * User agreement and privacy policy page: picks localized text by system language and simplified/traditional Chinese, and exposes a JsBridge for web-native interaction.
 * 用户协议与隐私政策页：按系统语言与简繁体选择本地化协议文本，内含 JsBridge 供网页与原生交互。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: webView, title, prefsManager, onGetExtras, onDestroy, onSetStatusBar, localeSuffix, locale.
 * 主要成员：webView、title、prefsManager、onGetExtras、onDestroy、onSetStatusBar、localeSuffix、locale。
 * Key behavior: Reads or writes persisted preferences; Talks to the system or other components via Intent or broadcast.
 * 关键行为：读写本地持久化偏好设置；通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_PROTOCOL)
class ProtocolActivity : BaseSkinActivity<ActivityProtocolBinding>() {

    /**
     * web view: used by destroy; initialized to null; type WebView?.
     * web 视图：被 destroy 使用；初始值为 null；类型为 WebView?。
     */
    private var webView: WebView? = null

    /**
     * title: used by getStringExtra; initialized to null; type String?.
     * 标题：被 getStringExtra 使用；初始值为 null；类型为 String?。
     */
    private var title: String? = null
    
    /**
     * preferences manager: type PrefsManager.
     * 偏好设置管理器：类型为 PrefsManager。
     */
    private lateinit var prefsManager: PrefsManager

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
        title = intent.getStringExtra(EXTRA_TITLE)
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Destroy the WebView and drop its container before the activity goes away
        // 在 Activity 销毁前销毁 WebView 并移除其容器
        mBinding.webViewContainer.removeAllViews()
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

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
     * Language suffix: returns "-xx" for a supported language, "" otherwise (English fallback).
     * 语言后缀：命中支持的语言返回 "-xx"，未命中返回 ""（英文兜底）。
     * Chinese distinguishes simplified/traditional: zh-CN / zh-SG use "-zh", zh-TW / zh-HK / zh-MO use "-zhtw".
     * 中文区分简繁：zh-CN / zh-SG 走 "-zh"，zh-TW / zh-HK / zh-MO 走 "-zhtw"。
     *
     * @return the resulting string
     * @return 返回string
     */
    private fun localeSuffix(): String {
        val locale = Locale.getDefault()
        val lang = locale.language
        if (lang.equals("zh", ignoreCase = true)) {
            val region = locale.country.uppercase(Locale.US)
            return if (region == "TW" || region == "HK" || region == "MO") "-zhtw" else "-zh"
        }
        return when {
            lang.startsWith("de", true) -> "-de"
            lang.startsWith("fr", true) -> "-fr"
            lang.startsWith("ja", true) -> "-ja"
            lang.startsWith("ko", true) -> "-ko"
            lang.startsWith("ru", true) -> "-ru"
            lang.startsWith("es", true) -> "-es"
            lang.startsWith("pt", true) -> "-pt"
            lang.startsWith("id", true) -> "-id"
            lang.startsWith("ms", true) -> "-ms"
            lang.startsWith("th", true) -> "-th"
            lang.startsWith("vi", true) -> "-vi"
            else -> ""
        }
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     */
    @SuppressLint("SetJavaScriptEnabled")
    override fun initData(savedInstanceState: Bundle?, binding: ActivityProtocolBinding) {
        binding.statusbarPrivacyPolicy.layoutParams = LinearLayout
            .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarPrivacyPolicy)
        ThemeSelector.applyViewThemeStyle(binding.titlebarPrivacyPolicy)
        prefsManager = PrefsManager(this)
        webView = WebView(applicationContext)
        val params = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        webView?.setOnLongClickListener { true }
        webView?.layoutParams = params
        val webSettings = webView?.settings
        webSettings?.javaScriptEnabled = true
        webSettings?.domStorageEnabled = true
        webSettings?.allowFileAccess = true
        webSettings?.mediaPlaybackRequiresUserGesture = false
        // Disable user zooming
        // 禁止用户缩放
        webSettings?.setSupportZoom(false)
        webSettings?.builtInZoomControls = false
        webSettings?.displayZoomControls = false
        webView?.addJavascriptInterface(JsBridge(), "Android")
        webView?.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                // Page loaded; pass the app's saved dark mode state to the HTML
                // 页面加载完成，把App保存的深色状态传给html
                val dark = prefsManager.getDarkMode()
                webView?.evaluateJavascript("javascript:setDarkMode($dark)", null)
            }
        }
        // Adds the WebView dynamically, avoiding the memory leak from an XML-inflated WebView holding the Activity Context
        // 动态添加WebView，解决在xml引用WebView持有Activity的Context对象，导致内存泄露
        binding.webViewContainer.addView(webView)
        binding.titlebarPrivacyPolicy.title = title.toString()
        val dark = prefsManager.getDarkMode()
        val suffix = localeSuffix()
        val base = when (title) {
            getString(R.string.user_agreement_title) ->
                "file:///android_asset/user_agreement$suffix.html"
            getString(R.string.privacy_policy_title) ->
                "file:///android_asset/privacy_policy$suffix.html"
            else -> null
        }
        base?.let {
            val separator = if (it.contains("?")) "&" else "?"
            webView?.loadUrl("$it${separator}dark=$dark")
        }
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_protocol
    }

    /**
     * JsBridge — UI screen (Activity).
     * JsBridge — 界面（Activity）。
     * User agreement and privacy policy page: picks localized text by system language and simplified/traditional Chinese, and exposes a JsBridge for web-native interaction.
     * 用户协议与隐私政策页：按系统语言与简繁体选择本地化协议文本，内含 JsBridge 供网页与原生交互。
     * Main members: isDark.
     * 主要成员：isDark。
     */
    inner class JsBridge {

        /**
         * Checks whether dark.
         * 判断是否深色模式。
         * @return true when dark holds
         * @return 当深色模式成立时为 true
         */
        @JavascriptInterface
        fun isDark(): Boolean {
            return prefsManager.getDarkMode()
        }
    }
}