/**
 * File: SplashActivity.kt
 * 文件：SplashActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Splash page: waits for MusicApp initialization, shows the loading state and navigates to the main screen, cancelling tasks on destroy to avoid leaks.
 * 职责：启动页：等待 MusicApp 初始化完成后展示加载态并跳转主界面，销毁时取消任务避免泄漏。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatDelegate
import com.alibaba.android.arouter.facade.annotation.Route
import com.dorachat.auth.AuthManager
import dora.arouter.openWithFinish
import dora.util.SPUtils
import dora.util.StatusBarUtils
import site.doramusic.app.MusicApp
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivitySplashBinding
import site.doramusic.app.util.MusicUtils
import site.doramusic.app.util.PrefsManager

/**
 * Splash page.
 * 启动页。
 *
 * Splash page: waits for MusicApp initialization, shows the loading state and navigates to the main screen, cancelling tasks on destroy to avoid leaks.
 * 启动页：等待 MusicApp 初始化完成后展示加载态并跳转主界面，销毁时取消任务避免泄漏。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: onSetStatusBar, initData, launchMain, splashLoading, handler, runnable, run, onDestroy.
 * 主要成员：onSetStatusBar、initData、launchMain、splashLoading、handler、runnable、run、onDestroy。
 * Key behavior: Reads or writes persisted preferences; Publishes an event to subscribers.
 * 关键行为：读写本地持久化偏好设置；向订阅方发布事件。
 */
@Route(path = ARoutePath.ACTIVITY_SPLASH)
class SplashActivity : BaseSkinActivity<ActivitySplashBinding>() {

    /**
     * handler: drives the initialization polling loop; initialized to Handler(Looper.getMainLooper()); type Handler.
     * 处理器：驱动初始化轮询循环；初始值为 Handler(Looper.getMainLooper())；类型为 Handler。
     */
    private val handler = Handler(Looper.getMainLooper())

    /**
     * is launched: prevents duplicate navigation to the main screen; initialized to false; type Boolean.
     * 判断已跳转：防止重复进入主界面；初始值为 false；类型为 Boolean。
     */
    private var isLaunched = false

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
     * @param binding binding (ActivitySplashBinding)
     * @param binding 绑定（ActivitySplashBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivitySplashBinding) {
        splashLoading()
    }

    /**
     * Handles launch main.
     * 启动main。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun launchMain() {
        // Ignore late callbacks once the activity is finishing or already navigating
        // 页面正在结束或已开始跳转时忽略迟到的回调
        if (isLaunched || isFinishing || isDestroyed) {
            return
        }
        AuthManager.checkToken {
            // The token check is asynchronous: re-check before touching the Activity
            // Token 校验是异步的：操作 Activity 前再检查一次
            if (isLaunched || isFinishing || isDestroyed) {
                return@checkToken
            }
            isLaunched = true
            // Always follow the dark mode saved in the app
            // 始终以软件保存的暗色模式为准
            if (SPUtils.readBoolean(this@SplashActivity, PrefsManager.PREFS_DAY_NIGHT_MODE)) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
            openWithFinish(ARoutePath.ACTIVITY_MAIN)
        }
    }

    /**
     * Handles splash loading.
     * 处理splash loading。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun splashLoading() {
        val runnable = object : Runnable {
            override fun run() {
                // Stop polling when the page is no longer active
                // 页面不再活跃时停止轮询
                if (isFinishing || isDestroyed) {
                    return
                }
                if (MusicApp.isAppInitialized) {
                    launchMain()
                } else {
                    // Initialization is not complete yet; check again in 50ms
                    // 还没初始化完成，50ms后再次检查
                    handler.postDelayed(this, 50)
                }
            }
        }
        // Start polling immediately
        // 立即开始轮询
        handler.post(runnable)
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Remove pending polling callbacks so the destroyed Activity is not retained
        // 移除待执行的轮询回调，避免已销毁的 Activity 被持有
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
        MusicUtils.clearCache()
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_splash
    }
}
