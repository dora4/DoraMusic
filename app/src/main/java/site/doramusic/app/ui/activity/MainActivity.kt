/**
 * File: MainActivity.kt
 * 文件：MainActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Main screen: initializes the main UI and sidebar, imports external audio Uris, checks for updates, handles VPN permission and auto check-in, implements double-back-to-exit and skin refresh.
 * 职责：应用主界面：初始化主 UI 与侧边栏、处理外部音频 Uri 导入、版本检查、VPN 权限与自动签到、返回键双击退出及换肤刷新。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.GravityCompat
import androidx.core.view.WindowCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.alibaba.android.arouter.facade.annotation.Route
import com.dorachat.auth.ARouterPath
import com.dorachat.auth.AuthManager
import com.dorachat.auth.SignInEvent
import com.dorachat.auth.SignOutEvent
import com.dorachat.auth.UserManager
import dora.arouter.open
import dora.firebase.SpmUtils.spmSelectContent
import dora.http.DoraHttp
import dora.http.DoraHttp.api
import dora.http.DoraHttp.net
import dora.http.DoraHttp.result
import dora.http.DoraHttp.rxApi
import dora.http.retrofit.RetrofitManager
import dora.skin.SkinManager
import dora.pay.DoraFund
import dora.util.ApkUtils
import dora.util.IntentUtils
import dora.util.LogUtils
import dora.util.NetUtils
import dora.util.PermissionHelper
import dora.util.RxBus
import dora.util.StatusBarUtils
import dora.util.ToastUtils
import dora.widget.DoraBreathingView
import dora.widget.DoraDoubleButtonDialog
import dora.widget.DoraLoadingDialog
import dora.widget.DoraSingleButtonDialog
import io.reactivex.android.schedulers.AndroidSchedulers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import site.doramusic.app.BuildConfig
import site.doramusic.app.R
import site.doramusic.app.achievement.AchievementUnlockPresenter
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.engine.AchievementEngine
import site.doramusic.app.achievement.event.AchieveEvent
import site.doramusic.app.chat.ChatService
import site.doramusic.app.chat.ReqJoinChannel
import site.doramusic.app.ui.OnBackListener
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.DORA_FUND_ACCESS_KEY
import site.doramusic.app.conf.AppConfig.Companion.DORA_FUND_SECRET_KEY
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_ERC20
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.databinding.ActivityMainBinding
import site.doramusic.app.event.RefreshHomeItemEvent
import site.doramusic.app.http.SecureRequestBuilder
import site.doramusic.app.http.service.FileService
import site.doramusic.app.http.service.MusicService
import site.doramusic.app.media.MusicScanner
import site.doramusic.app.score.CheckIn
import site.doramusic.app.score.CheckInManager
import site.doramusic.app.score.PointsManager
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.ui.IBackNavigator
import site.doramusic.app.ui.fragment.HomeFragment
import site.doramusic.app.ui.layout.IMenuDrawer
import site.doramusic.app.upgrade.ApkService
import site.doramusic.app.util.IPFSUtils
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.util.ThemeSelector
import java.io.File

/**
 * Main screen.
 * 主界面。
 *
 * Main screen: initializes the main UI and sidebar, imports external audio Uris, checks for updates, handles VPN permission and auto check-in, implements double-back-to-exit and skin refresh.
 * 应用主界面：初始化主 UI 与侧边栏、处理外部音频 Uri 导入、版本检查、VPN 权限与自动签到、返回键双击退出及换肤刷新。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: lastTime, homeFragment, drawerHeader, backListeners, prefsManager, erc20AddrView, pointsView, helper.
 * 主要成员：lastTime、homeFragment、drawerHeader、backListeners、prefsManager、erc20AddrView、pointsView、helper。
 * Key behavior: Reads or writes persisted preferences; Checks or requests Android runtime permissions.
 * 关键行为：读写本地持久化偏好设置；检查或申请 Android 运行时权限。
 */
@Route(path = ARoutePath.ACTIVITY_MAIN)
class MainActivity : BaseSkinActivity<ActivityMainBinding>(), IMenuDrawer, IBackNavigator, AppConfig {

    /**
     * Records the last click time to handle repeated back presses.
     * 记录上次点击的时间，用于连续点击返回键的处理。
     */
    private var lastTime: Long = 0

    /**
     * home fragment: type HomeFragment.
     * home Fragment：类型为 HomeFragment。
     */
    private lateinit var homeFragment: HomeFragment

    /**
     * drawer header: type RelativeLayout.
     * 抽屉 header：类型为 RelativeLayout。
     */
    private lateinit var drawerHeader: RelativeLayout

    /**
     * back listeners: initialized to ArrayList(); type MutableList<OnBackListener>.
     * back listeners：初始值为 ArrayList()；类型为 MutableList<OnBackListener>。
     */
    private val backListeners: MutableList<OnBackListener> = ArrayList()

    /**
     * preferences manager: type PrefsManager.
     * 偏好设置管理器：类型为 PrefsManager。
     */
    private lateinit var prefsManager: PrefsManager

    /**
     * erc 20 addr view: initialized to null; type TextView?.
     * erc20 addr 视图：初始值为 null；类型为 TextView?。
     */
    private var erc20AddrView: TextView? = null

    /**
     * points view: initialized to null; type TextView?.
     * 音符视图：初始值为 null；类型为 TextView?。
     */
    private var pointsView: TextView? = null

    /**
     * helper: type PermissionHelper.
     * 辅助类：类型为 PermissionHelper。
     */
    private lateinit var helper: PermissionHelper

    /**
     * select music launcher: used by launch.
     * 选择歌曲 launcher：被 launch 使用。
     */
    private val selectMusicLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let {
                // Copy the file to the cache directory
                // 复制文件到缓存目录
                val file = copyUriToFile(uri, "selected_music")
                uploadMusicEmu(file)
            }
        }

    /**
     * Convert a content:// Uri into a File.
     * 将 content:// Uri 转为 File。
     *
     * @param uri URI (Uri)
     * @param uri URI 参数（类型 Uri）
     * @param fileName file name (String)
     * @param fileName 文件名称（String）
     * @return the resulting file
     * @return 返回文件
     */
    private fun copyUriToFile(uri: Uri, fileName: String): File {
        val inputStream = contentResolver.openInputStream(uri)!!
        val outFile = File(cacheDir, fileName)
        inputStream.use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return outFile
    }

    /**
     * Trigger file selection.
     * 触发选择文件。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun selectMusicFile() {
        selectMusicLauncher.launch(arrayOf(
            "audio/mpeg",   // mp3
            "audio/flac"    // flac
        ))
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_main
    }

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * Main screen: initializes the main UI and sidebar, imports external audio Uris, checks for updates, handles VPN permission and auto check-in, implements double-back-to-exit and skin refresh.
     * 应用主界面：初始化主 UI 与侧边栏、处理外部音频 Uri 导入、版本检查、VPN 权限与自动签到、返回键双击退出及换肤刷新。
     * Main members: REQUEST_VPN_PERMISSION, EVENT_TYPE_SCAN_PROMPT, EVENT_TYPE_SIGN_OUT, EVENT_TYPE_SHOW_UPDATE_INFO.
     * 主要成员：REQUEST_VPN_PERMISSION、EVENT_TYPE_SCAN_PROMPT、EVENT_TYPE_SIGN_OUT、EVENT_TYPE_SHOW_UPDATE_INFO。
     */
    companion object {

        /**
         * request VPN permission: immutable constant; initialized to 1.
         * 请求 VPN permission：不可变常量；初始值为 1。
         */
        const val REQUEST_VPN_PERMISSION = 1

        /**
         * event type scan prompt: immutable constant; initialized to "scan_prompt".
         * 事件类型扫描 prompt：不可变常量；初始值为 "scan_prompt"。
         */
        const val EVENT_TYPE_SCAN_PROMPT = "scan_prompt"

        /**
         * event type sign out: immutable constant; initialized to "sign_out".
         * 事件类型签名退出：不可变常量；初始值为 "sign_out"。
         */
        const val EVENT_TYPE_SIGN_OUT = "sign_out"

        /**
         * event type show update info: immutable constant; initialized to "show_update_info".
         * 事件类型显示更新信息：不可变常量；初始值为 "show_update_info"。
         */
        const val EVENT_TYPE_SHOW_UPDATE_INFO = "show_update_info"
    }

    /**
     * Callback for activity result.
     * 页面结果的回调。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param requestCode request code (Int)
     * @param requestCode 请求代码（Int）
     * @param resultCode result code (Int)
     * @param resultCode 结果代码（Int）
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_VPN_PERMISSION) {
                // Launch inside lifecycleScope so the job is cancelled with the Activity
                // 在 lifecycleScope 中启动，随 Activity 一起取消
                lifecycleScope.launch(Dispatchers.IO) {
                    DoraFund.connectVPN(this@MainActivity, DORA_FUND_ACCESS_KEY,
                        DORA_FUND_SECRET_KEY)
                }
            }
        }
    }

    /**
     * Callback for save instance state.
     * 保存实例状态的回调。
     * @param outState out state (Bundle)
     * @param outState 退出状态（Bundle）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSaveInstanceState(outState: Bundle) {
        // Let the framework save the view hierarchy and fragment state
        // 交给框架保存视图层级与 Fragment 状态
        super.onSaveInstanceState(outState)
    }

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Branches into 8 conditional paths for the different states.
     * - 根据状态分为 8 个条件分支。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Analytics when the app is launched by tapping the notification
        // 通知栏点击拉起APP埋点
        if (intent.getBooleanExtra(AppConfig.LAUNCH_FROM_NOTIFICATION, false)) {
            intent.removeExtra(AppConfig.LAUNCH_FROM_NOTIFICATION)
            TrackAnalysis.report(
                lifecycleScope,
                EventType.EVENT_TYPE_LAUNCH,
                mapOf("source" to "notification")
            )
        } else {
            TrackAnalysis.report(
                lifecycleScope,
                EventType.EVENT_TYPE_LAUNCH,
                mapOf("source" to "direct")
            )
        }
        helper = PermissionHelper.with(this).prepare(
            PermissionHelper.Permission.READ_MEDIA_AUDIO,
            PermissionHelper.Permission.READ_EXTERNAL_STORAGE,
            PermissionHelper.Permission.WRITE_EXTERNAL_STORAGE,
            PermissionHelper.Permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!helper.hasPermission(this, PermissionHelper.Permission.POST_NOTIFICATIONS)) {
                helper.permissions(PermissionHelper.Permission.POST_NOTIFICATIONS).request()
            }
        }
        if (prefsManager.isKeepScreenOnEnabled()) {
            // Keep the main screen awake
            // 保持主界面不息屏
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (prefsManager.isColdLaunchAutoConnectVPN() && NetUtils.checkNetworkAvailable(this)) {
            if (!PermissionHelper.hasStoragePermission(this)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    startActivity(IntentUtils.getRequestStoragePermissionIntent(packageName))
                } else {
                    helper.permissions(PermissionHelper.Permission.WRITE_EXTERNAL_STORAGE).request {
                        if (it) {
                            requestVpnPermission()
                        }
                    }
                }
            } else {
                requestVpnPermission()
            }
        }
    }

    /**
     * Check for app updates.
     * 检测应用更新。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun checkForAppUpdate() {
        net {
            val appInfo = result(ApkService::class) {
                checkForAppUpdate(PRODUCT_NAME)
            }?.data ?: return@net
            val curVerCode = ApkUtils.getVersionCode(this@MainActivity)
            // The forced update here keeps showing the update prompt at launch rather than blocking continued use
            // 这里的强制更新是在启动时一直弹更新信息，而不是必须更新了才能继续用
            if (appInfo.forceUpdate && appInfo.versionCode > curVerCode) {
                val tipDialog = DoraSingleButtonDialog(
                    this@MainActivity,
                    listener = object : DoraSingleButtonDialog.DialogListener {

                        override fun onButtonClick(eventType: String) {
                            if (eventType == EVENT_TYPE_SHOW_UPDATE_INFO) {
                                val intent = Intent(Intent.ACTION_VIEW)
                                intent.data = appInfo.downloadUrl.toUri()
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                try {
                                    startActivity(intent)
                                } catch (e: ActivityNotFoundException) {
                                    // No browser or app can handle the download link: tell the user instead of ignoring the tap
                                    // 没有浏览器或应用能处理下载链接：提示用户，而不是让点击毫无反应
                                    LogUtils.w("MainActivity", "open update download link failed: ${appInfo.downloadUrl}", e)
                                    showShortToast(getString(R.string.failed_to_open_link))
                                }
                            }
                        }
                    }
                )
                tipDialog.show(
                    EVENT_TYPE_SHOW_UPDATE_INFO,
                    appInfo.updateLog
                ) {
                    themeColor(
                        ThemeSelector.getThemeColor(this@MainActivity)
                    )
                }
            }
        }
    }

    /**
     * Requests VPN permission.
     * 请求VPN permission。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun requestVpnPermission() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            startActivityForResult(intent, REQUEST_VPN_PERMISSION)
        } else {
            this@MainActivity.onActivityResult(
                REQUEST_VPN_PERMISSION,
                RESULT_OK,
                null
            )
        }
    }

    /**
     * Open the sidebar.
     * 打开侧边栏。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    override fun openDrawer() {
        refreshUserPoints()
        mBinding.dlMain.openDrawer(GravityCompat.START)
    }

    /**
     * Close the sidebar.
     * 关闭侧边栏。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    override fun closeDrawer() {
        if (mBinding.dlMain.isDrawerOpen(GravityCompat.START)) {
            mBinding.dlMain.closeDrawer(GravityCompat.START)
        }
    }

    /**
     * Apply the skin.
     * 应用皮肤。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun applySkinTheme() {
        val manager = PrefsManager(this)
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (manager.getSkinType()) {
            0 -> {
                SkinManager.changeSkin("custom")
            }
            1 -> {
                SkinManager.changeSkin("cyan")
            }
            2 -> {
                SkinManager.changeSkin("orange")
            }
            3 -> {
                SkinManager.changeSkin("black")
            }
            4 -> {
                SkinManager.changeSkin("green")
            }
            5 -> {
                SkinManager.changeSkin("red")
            }
            6 -> {
                SkinManager.changeSkin("blue")
            }
            7 -> {
                SkinManager.changeSkin("purple")
            }
            8 -> {
                SkinManager.changeSkin("yellow")
            }
            9 -> {
                SkinManager.changeSkin("pink")
            }
            10 -> {
                SkinManager.changeSkin("gold")
            }
        }
    }

    /**
     * Automatic check-in when returning to the foreground.
     * 回到前台自动签到。
     *
     * Reward formula: base = max(10, min(floor(log10(T+1) * 10), 60)), then multiplied by the streak factor
     * 奖励口径：基线 = max(10, min(floor(log10(T+1) * 10), 60))，再乘连签系数
     * f(s) = 1 + 0.08 * min(s, 7), capped at 96; random Rand[0, floor(k * base)].
     * f(s) = 1 + 0.08 * min(s, 7)，裁到 96；随机 Rand[0, floor(k * 基线)]。
     * T is the cumulative listening minutes in SP at check-in time, not sliced by calendar day, so 0 minutes today still allows checking in.
     * T 为签到瞬间 SP 的累计听歌分钟，不按自然日切片，当天 0 分钟也能签。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun performAutoCheckInIfNeeded() {
        val sync = CheckInManager.checkInOnActivityResume(object : CheckInManager.CheckInCallback {

            override fun onCheckIn(record: CheckIn, isNew: Boolean) { handleCheckIn(record, isNew) }

            override fun onCheckInError(e: Exception) { }
        })
        // Cache hit: no callback this time; refresh the UI once with the synchronous result (isNew is always false, no toast)
        // 缓存命中：本次不会再回调，直接用同步结果刷新一次 UI（isNew 恒 false，不会弹 Toast）
        sync?.let { (record, isNew) -> handleCheckIn(record, isNew) }
    }

    /**
     * Handles check in.
     * 处理检查 in。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param record record (CheckIn)
     * @param record 记录（CheckIn）
     * @param isNew is new (Boolean)
     * @param isNew 判断 new（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun handleCheckIn(record: CheckIn, isNew: Boolean) {
        if (isNew) {
            val total = AchievementDataSource.get(this).signTotalDays() + 1
            // Persist first; evaluators read DataSource, not the payload
            // 先落库，评估器读的是 DataSource，不是 payload
            AchievementDataSource.get(this).onSign(record.streakDays, total)
            // Then push the event, exactly as MusicTimer does
            // 再推事件，和 MusicTimer 那行写法完全一致
            AchievementEngine.get(this)
                .onEvent(AchieveEvent.SIGN_STREAK, record.streakDays)
            AchievementEngine.get(this)
                .onEvent(AchieveEvent.SIGN_TOTAL_DAYS, total)
            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_DAILY_CHECK_IN,
                mapOf(
                    "points" to record.totalPoints,
                    "base" to record.basePoints,
                    "bonus" to record.bonusPoints,
                    "streak" to record.streakDays,
                    "stage" to record.stage
                )
            )
            if (!isFinishing && !isDestroyed) {
                showLongToast(getString(R.string.daily_check_in_reward, record.totalPoints))
            }
        }
        if (!isFinishing && !isDestroyed) refreshUserPoints()
    }

    /**
     * Callback for resume.
     * 恢复的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onResume() {
        super.onResume()
        closeDrawer()
        performAutoCheckInIfNeeded()
    }

    /**
     * Refreshes points.
     * 刷新音符。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun refreshUserPoints() {
        pointsView?.text = getString(
            R.string.my_points_format,
            PointsManager.getTotalPoints()
        )
    }

    /**
     * Initializes menu.
     * 初始化menu。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initializeMenu() {
        // Disable opening by swipe gesture
        // 禁用手势滑动打开
        mBinding.dlMain.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
        mBinding.dlMain.addDrawerListener(object : DrawerLayout.DrawerListener {

            override fun onDrawerSlide(drawerView: android.view.View, slideOffset: Float) {
                // Scrolling
                // 滑动中
            }

            override fun onDrawerOpened(drawerView: android.view.View) {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SLIDING_DRAWER)
                // Open state
                // 打开状态
                mBinding.dlMain.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            }

            override fun onDrawerClosed(drawerView: android.view.View) {
                // After closing, re-lock so it cannot be opened by swiping
                // 关闭后，重新锁定不允许滑动打开
                mBinding.dlMain.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            }

            override fun onDrawerStateChanged(newState: Int) {
                // State change
                // 状态变化
            }
        })
        val headerView = mBinding.nvMain.getHeaderView(0)
        drawerHeader = headerView.findViewById<RelativeLayout>(R.id.rl_drawer_header)
        val avatarView = headerView.findViewById<AppCompatImageView>(R.id.iv_drawer_header_avatar)
        erc20AddrView = headerView.findViewById<TextView>(R.id.tv_drawer_header_nickname)
        pointsView = headerView.findViewById<TextView>(R.id.tv_drawer_header_my_points)
        val versionNameView = headerView.findViewById<TextView>(R.id.tv_drawer_header_version_name)
        pointsView!!.text = getString(R.string.my_points_format, PointsManager.getTotalPoints())
        versionNameView.text = BuildConfig.APP_VERSION
        val user = UserManager.ins?.currentUser
        if (user != null) {
            erc20AddrView!!.text = user.erc20
        } else {
            // Show the breathing light only when logged out
            // 仅在未登录状态下显示呼吸灯
            val breathingView = headerView.findViewById<DoraBreathingView>(R.id.breathingView)
            breathingView.setText(getString(R.string.click_here))
            breathingView.setTextColor(ContextCompat.getColor(this, R.color.colorTextPrimary))
            breathingView.setTextSizeSp(12f)
            breathingView.blink(4)
        }
        avatarView.setOnClickListener {
            val user = UserManager.ins?.currentUser
            if (user != null) {
                val skinThemeColor = ThemeSelector.getThemeColor(this)
                DoraDoubleButtonDialog(this, listener = object : DoraDoubleButtonDialog.DialogListener {

                    override fun onConfirm(eventType: String) {
                        if (eventType == EVENT_TYPE_SIGN_OUT) {
                            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SIGN_OUT)
                            AuthManager.signOut()
                            closeDrawer()
                        }
                    }

                    override fun onCancel(eventType: String) {
                    }
                }).show(EVENT_TYPE_SIGN_OUT, getString(R.string.are_you_sure_sign_out)) {
                    themeColor(skinThemeColor)
                }
            } else {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_WANNA_SIGN_IN,
                    mapOf("source" to "direct")
                )
                open(ARouterPath.ACTIVITY_SIGN_IN)
                closeDrawer()
            }
        }
        mBinding.nvMain.setNavigationItemSelectedListener { item ->
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (item.itemId) {
//                // upload songs
// 上传歌曲
//                R.id.menu_upload_music -> selectMusicFile()
                // Scan songs
                // 扫描歌曲
                R.id.menu_scan_music -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_WANNA_SCAN_MUSIC)
                    runScanMusic()
                }
                // Chat room
                // 聊天室
                R.id.menu_chat_room -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_WANNA_CHAT_ROOM)
                    net {
                        try {
                            val user = UserManager.ins?.currentUser
                            if (user == null) {
                                showLongToast("请先登录")
                                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_WANNA_SIGN_IN,
                                    mapOf("source" to "sign in")
                                )
                                open(ARouterPath.ACTIVITY_SIGN_IN)
                                closeDrawer()
                                return@net
                            }
                            val req = ReqJoinChannel(roomId = PRODUCT_NAME)
                            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                                ?: return@net
                            val ok = rxApi(ChatService::class) { joinChannel(body.toRequestBody()) }?.data
                            if (ok == true) {
                                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHAT_ROOM)
                                open(ARoutePath.ACTIVITY_CHAT_ROOM) {
                                    withString(EXTRA_ERC20, user.erc20)
                                }
                            } else {
                                showLongToast("加入聊天室失败")
                            }
                        } catch (e: Exception) {
                            // Joining the chat room failed: log for diagnosis and keep the current screen
                            // 加入聊天室失败：记录日志便于排查，并停留在当前页面
                            LogUtils.e("MainActivity", "join chat room failed", e)
                            showLongToast(e.toString())
                        }
                    }
                }
                // My gallery
                // 我的图鉴
                R.id.menu_gallery_list -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_GALLERY)
                    open(ARoutePath.ACTIVITY_GALLERY_LIST)
                }
                // My achievements
                // 我的成就
                R.id.menu_achievement -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_ACHIEVEMENT_CENTER)
                    open(ARoutePath.ACTIVITY_ACHIEVEMENT_CENTER)
                }
                // Change skin
                // 换肤
                R.id.menu_change_skin -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SELECT_THEME_COLOR)
                    open(ARoutePath.ACTIVITY_COLOR_PICKER)
                }
                // Change background
                // 更换背景
                R.id.menu_change_bg -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SELECT_PLAYER_BG)
                    open(ARoutePath.ACTIVITY_PLAYER_BG_SELECT)
                }
                // Equalizer
                // 均衡器
                R.id.menu_equalizer -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_EQUALIZER)
                    open(ARoutePath.ACTIVITY_EQUALIZER)
                }
                // Settings
                // 设置
                R.id.menu_settings -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SETTINGS)
                    open(ARoutePath.ACTIVITY_SETTINGS)
                }
            }
            // Deselected
            // 不选中
            mBinding.dlMain.closeDrawers()
            true
        }
    }

    /**
     * Simulate song upload.
     * 上传歌曲模拟。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param file the target file
     * @param file 目标文件
     * @return the resulting fun
     * @return 返回函数
     */
    private fun uploadMusicEmu(file: File) {
        if (!DoraFund.isWalletConnected()) {
            showShortToast(getString(R.string.evm_login_first))
            return
        }
        val erc20Address = DoraFund.getCurrentAddress()
        net {
            val part = DoraHttp.createFilePart(file, "file", "audio/*")
            // Simulate uploading songs to decentralized storage
            // 模拟上传歌曲到去中心化存储
            val cid = result(FileService::class) { emulateIpfsRequest(part) }?.data
            if (cid != null) {
                try {
                    val ok = api(MusicService::class) {
                        saveMusicMetadata(erc20Address, cid)
                    }?.data as Boolean
                    if (ok) {
                        showShortToast(getString(R.string.uploaded_successfully))
                    }
                } catch (e: Exception) {
                    // Saving the uploaded metadata failed: report it and keep the uploaded file untouched
                    // 保存上传歌曲元数据失败：提示用户，已上传的文件保持不变
                    LogUtils.e("MainActivity", "save uploaded music metadata failed", e)
                    showShortToast(e.toString())
                }
            }
        }
    }

    /**
     * Upload songs.
     * 上传歌曲。
     *
     * @param file the target file
     * @param file 目标文件
     * @return the resulting fun
     * @return 返回函数
     */
    private fun uploadMusic(file: File) {
        if (!DoraFund.isWalletConnected()) {
            showShortToast(getString(R.string.evm_login_first))
            return
        }
        val erc20Address = DoraFund.getCurrentAddress()
        // Upload songs to decentralized storage
        // 上传歌曲到去中心化存储
        IPFSUtils.uploadToWeb3Storage(file, {
            net {
                val ok = result {
                    RetrofitManager.getService(MusicService::class.java).saveMusicMetadata(erc20Address, it)
                }?.data as Boolean
                if (ok) {
                    showShortToast(getString(R.string.uploaded_successfully))
                }
            }
        }, {
            showShortToast(it)
        })
    }

    /**
     * Scan songs.
     * 扫描歌曲。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun runScanMusic() {
        mBinding.dlMain.closeDrawer(
            GravityCompat.START
        )
        open(ARoutePath.ACTIVITY_SCAN_MUSIC)
    }

    /**
     * Scan songs.
     * 扫描歌曲。
     *
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * - Branches into 7 conditional paths for the different states.
     * - 根据状态分为 7 个条件分支。
     */
    @SuppressLint("CheckResult")
    private fun scanMusic() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (PermissionHelper.hasStoragePermission(this)) {
                // Android 11～12
                scanning()
            } else {
                // Opened from settings
                // 通过设置打开
                startActivity(IntentUtils.getRequestStoragePermissionIntent(packageName))
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13 splits out file read permissions
                // Android 13 细分文件读取权限
                DoraSingleButtonDialog(
                    this,
                    listener = object : DoraSingleButtonDialog.DialogListener {
                        override fun onButtonClick(eventType: String) {
                            if (eventType == EVENT_TYPE_SCAN_PROMPT) {
                                helper.permissions(
                                    PermissionHelper.Permission.READ_MEDIA_AUDIO
                                ).request {
                                    if (it) {
                                        scanning()
                                    }
                                }
                            }
                        }
                    })
                    .show(
                        EVENT_TYPE_SCAN_PROMPT, getString(R.string.storage_permission_prompt)
                    ) {
                        themeColor(ThemeSelector.getThemeColor(this@MainActivity))
                    }
                if (!PermissionHelper.hasStoragePermission(this)) {
                    startActivity(IntentUtils.getRequestStoragePermissionIntent(packageName))
                }
            } else {
                helper.permissions(
                    PermissionHelper.Permission.READ_EXTERNAL_STORAGE
                ).request {
                    if (it) {
                        scanning()
                    }
                }
            }
        }
    }

    /**
     * Handles scanning.
     * 处理scanning。
     * Notes:
     * 说明：
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun scanning() {
        val dialog = DoraLoadingDialog(this).show(getString(R.string.scaning)) {
            setCancelable(false)
            setCanceledOnTouchOutside(false)
        }
        // Scan music and return the list
        // 扫描音乐，返回列表
        MusicScanner
            .scan(this@MainActivity)
            .doFinally {
                dialog.dismiss()
            }
            .subscribe({ list ->
                spmSelectContent("扫描歌曲")
                if (list.isNotEmpty()) {
                    ToastUtils.showShort(
                        String.format(
                            getString(R.string.music_scan_successfully),
                            list.size
                        )
                    )
                } else {
                    ToastUtils.showShort(getString(R.string.no_songs_scanned))
                }
                homeFragment.onRefreshLocalMusic()
            }, { error ->
                showShortToast(error.toString())
            })
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityMainBinding)
     * @param binding 绑定（ActivityMainBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityMainBinding) {
        prefsManager = PrefsManager(this)
        StatusBarUtils.setStatusBarWithDrawerLayout(this, binding.dlMain,
            ThemeSelector.getThemeColor(this), StatusBarUtils.ALPHA_FULL)
        val darkMode = prefsManager.getDarkMode()
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        // isAppearanceLightStatusBars = true -> dark icons; false -> light icons (light text; dark mode needs false)
        // isAppearanceLightStatusBars = true → 黑色图标；false → 白色图标（浅色文字，深色模式需要false）
        controller.isAppearanceLightStatusBars = !darkMode
        homeFragment = HomeFragment()
        supportFragmentManager.beginTransaction().replace(R.id.fl_main, homeFragment).commit()
        // Initialize the sidebar menu
        // 初始化侧边栏菜单
        initializeMenu()
        // Apply the correct skin
        // 应用正确皮肤
        applySkinTheme()
        // Disable battery optimization to keep alive
        // 关闭电池优化，保活
        IntentUtils.ensureIgnoreBatteryOptimization(this)
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(SignInEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    erc20AddrView?.text = it.erc20
                }
        )
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(SignOutEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    erc20AddrView?.text = ""
                }
        )
        // Back key handling
        // 返回键处理
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (homeFragment.isHome) {
                    if (mBinding.dlMain.isDrawerOpen(GravityCompat.START)) {
                        closeDrawer()
                    } else {
                        val currTime = System.currentTimeMillis()
                        if (currTime - lastTime > 2000) {
                            showShortToast(getString(R.string.press_again_to_back))
                            lastTime = currTime
                        } else {
                            moveTaskToBack(false)
                        }
                    }
                } else {
                    if (homeFragment.isSlidingDrawerOpened) {
                        homeFragment.hideDrawer()
                    } else {
                        if (backListeners.isNotEmpty()) {
                            for (listener in backListeners) {
                                listener.onBack()
                            }
                        }
                        // Returning to the home page this way also needs a refresh; the other refresh happens in UIManager#setCurrentItem()
                        // 这种方式返回首页也要刷新，另一种刷新是在UIManager#setCurrentItem()
                        if (homeFragment.isHome) {
                            RxBus.getInstance().post(RefreshHomeItemEvent())
                        }
                    }
                }
            }
        })
        // Fetch the latest version info
        // 拉取最新版本信息
        checkForAppUpdate()
    }

    /**
     * Registers back listener.
     * 注册back 监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     * @return the resulting fun
     * @return 返回函数
     */
    override fun registerBackListener(listener: OnBackListener) {
        if (!backListeners.contains(listener)) {
            backListeners.add(listener)
        }
    }

    /**
     * Unregisters back listener.
     * 注销back 监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     * @return the resulting fun
     * @return 返回函数
     */
    override fun unregisterBackListener(listener: OnBackListener) {
        // Remove only when present; otherwise nothing happens
        // 仅在存在时移除，否则什么都不做
        if (backListeners.contains(listener)) {
            backListeners.remove(listener)
        }
    }

    /**
     * Callback for post resume.
     * 投递恢复的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onPostResume() {
        AchievementUnlockPresenter.attach(this)
        super.onPostResume()
    }

    /**
     * Callback for pause.
     * 暂停的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onPause() {
        AchievementUnlockPresenter.detach(this)
        super.onPause()
    }

    /**
     * Releases subscriptions, listeners and pending callbacks before the Activity is destroyed.
     * Activity 销毁前释放订阅、监听器与待执行回调。
     * Notes:
     * 说明：
     * - BaseActivity only auto-disposes when isAutoDispose() is true; MainActivity registers RxBus subscriptions itself.
     * - BaseActivity 仅在 isAutoDispose() 为 true 时自动释放；MainActivity 自行注册了 RxBus 订阅。
     * - Manual cleanup keeps a recreated Activity from receiving stale callbacks and leaks.
     * - 手动清理可避免重建后的 Activity 收到过期回调并造成内存泄漏。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Release subscriptions collected through addDisposable
        // 释放通过 addDisposable 收集的订阅
        dispose()
        // Drop page back listeners held by the Activity
        // 清空 Activity 持有的页面返回监听器
        backListeners.clear()
        super.onDestroy()
    }
}