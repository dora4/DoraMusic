/**
 * File: MusicApp.kt
 * 文件：MusicApp.kt
 * Package: site.doramusic.app
 * 包名：site.doramusic.app
 * Responsibility: Application entry point: initializes the Dora framework, ARouter, crash collection, the background player, login and payments, HTTP and the database, and exposes a global init-complete flag used by the splash page.
 * 职责：Application 入口：初始化 Dora 框架、ARouter、崩溃收集、后台播放器、登录鉴权、支付、HTTP 与数据库，并提供全局初始化完成标记供启动页判断。
 * Role: Application entry
 * 角色：应用入口
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app

import androidx.core.content.ContextCompat
import com.dorachat.auth.AuthInterceptor
import com.dorachat.auth.AuthService
import com.dorachat.auth.DoraChatConfig
import com.dorachat.auth.DoraChatSDK
import com.dorachat.auth.DoraUserInfo
import dora.BaseApplication
import dora.db.Orm
import dora.db.OrmConfig
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.http.log.FormatLogInterceptor
import dora.http.retrofit.RetrofitManager
import dora.pay.DoraFund
import dora.pay.EVMChains
import dora.util.LogUtils
import dora.util.ThreadUtils
import dora.util.ToastUtils
import io.reactivex.exceptions.UndeliverableException
import io.reactivex.plugins.RxJavaPlugins
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.chat.ChatService
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.APP_NAME
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_ORDER_ID
import site.doramusic.app.conf.AppConfig.Companion.CONNECT_TIMEOUT
import site.doramusic.app.conf.AppConfig.Companion.DB_NAME
import site.doramusic.app.conf.AppConfig.Companion.DB_VERSION
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.conf.AppConfig.Companion.READ_TIMEOUT
import site.doramusic.app.conf.AppConfig.Companion.URL_DOMAIN
import site.doramusic.app.db.Album
import site.doramusic.app.db.Artist
import site.doramusic.app.db.Folder
import site.doramusic.app.db.Music
import site.doramusic.app.feedback.FeedbackService
import site.doramusic.app.http.service.AdService
import site.doramusic.app.http.service.FileService
import site.doramusic.app.http.service.GuessingService
import site.doramusic.app.model.Donation
import site.doramusic.app.model.DownloadTask
import site.doramusic.app.score.CheckIn
import site.doramusic.app.score.GalleryCard
import site.doramusic.app.score.PlayerBackground
import site.doramusic.app.score.PlayerBgFactory
import site.doramusic.app.score.PlayerBgManager
import site.doramusic.app.score.PointsRecord
import site.doramusic.app.score.UserPoints
import site.doramusic.app.stat.PlayRecord
import site.doramusic.app.sysmsg.SysMsgService
import site.doramusic.app.track.TrackService
import site.doramusic.app.upgrade.ApkService
import site.doramusic.app.util.ThemeSelector
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

/**
 * DoraMusic, free forever! An open-source local music player for Android. Instant playback at launch, built for focused work.
 * 朵拉音乐，永久免费！它是一个开源的Android手机本地音乐播放器。极致体验，启动秒播，为专注工作而生。
 * Take full control of the playback core and enjoy building your own music player.
 * 完全掌控音乐播放内核，体验DIY一个音乐播放器的乐趣。
 *
 * Application entry point: initializes the Dora framework, ARouter, crash collection, the background player, login and payments, HTTP and the database, and exposes a global init-complete flag used by the splash page.
 * Application 入口：初始化 Dora 框架、ARouter、崩溃收集、后台播放器、登录鉴权、支付、HTTP 与数据库，并提供全局初始化完成标记供启动页判断。
 * Main members: initScope, isAppInitialized, onCreate, startTime, endTime, init, initPlayerBg, initAuth.
 * 主要成员：initScope、isAppInitialized、onCreate、startTime、endTime、init、initPlayerBg、initAuth。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work; Logs the outcome or shows a user-facing hint.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务；记录日志或向用户展示提示。
 */
class MusicApp : BaseApplication(), AppConfig {

    /**
     * Holds the current init scope.
     * 保存当前的初始化作用域。
     */
    private val initScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineName("AppInit")
    )

    /**
     * Companion object — Application entry.
     * 伴生对象 — 应用入口。
     * Application entry point: initializes the Dora framework, ARouter, crash collection, the background player, login and payments, HTTP and the database, and exposes a global init-complete flag used by the splash page.
     * Application 入口：初始化 Dora 框架、ARouter、崩溃收集、后台播放器、登录鉴权、支付、HTTP 与数据库，并提供全局初始化完成标记供启动页判断。
     * Main members: isAppInitialized.
     * 主要成员：isAppInitialized。
     */
    companion object {

        /**
         * Marks initialization as complete so the main screen can be entered from the splash page.
         * 标记是否初始化完成，可以从启动页进入主界面。
         */
        var isAppInitialized = false
    }

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate() {
        super.onCreate()
        initRxErrorHandler()
        init()
        // Lazy loading
        // 懒加载
        ThreadUtils.lazyLoad {
            val startTime = System.currentTimeMillis()
            LogUtils.d("initPay start time:$startTime")
            initScope.launch {
                // Turns a throwing operation into a Result instead of crashing
                // 将可能抛异常的操作转换为 Result，避免崩溃
                runCatching {
                    // 1-second timeout
                    // 1 秒超时
                    withTimeout(1_000.milliseconds) { initializePayment() }
                }.onFailure {
                    // Payment initialization is lazy and retried on first use; log why the warm-up failed
                    // 支付初始化是懒加载的，首次使用时会重试；此处记录预热失败原因
                    LogUtils.e("MusicApp", "initializePayment warm-up failed", it)
                }
            }
            val endTime = System.currentTimeMillis()
            LogUtils.d("initPay end time:$endTime,cost ${(endTime - startTime) / 1000.0}s")
            isAppInitialized = true
        }
    }

    /**
     * Installs the RxJava error handler so exceptions from disposed or error-less subscribers do not crash the app.
     * 安装 RxJava 全局错误处理，避免已释放或未提供 onError 的订阅方抛出异常导致崩溃。
     */
    private fun initRxErrorHandler() {
        RxJavaPlugins.setErrorHandler { throwable ->
            // Unwrap RxJava's wrapper when an event cannot be delivered to a disposed observer
            // 事件无法投递给已释放的观察者时，拆开 RxJava 的外层包装
            val error = if (throwable is UndeliverableException) throwable.cause ?: throwable else throwable
            if (error is VirtualMachineError) {
                // Fatal VM errors (such as OutOfMemoryError) must keep propagating
                // 虚拟机级致命错误（例如 OutOfMemoryError）必须继续向上抛出
                throw error
            }
            // Log the real cause with its stack trace and keep the process alive
            // 记录真实原因及堆栈，并保持进程继续运行
            LogUtils.e("MusicApp", "undeliverable RxJava exception", error)
        }
    }

    /**
     * Initializes the component.
     * 初始化组件。
     * Notes:
     * 说明：
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun init() {
        val startTime = System.currentTimeMillis()
        LogUtils.d("init start time:$startTime")
        // initializes the SQLite database tables
        // 初始化 SQLite 数据库表
        initDatabase()
        // initializes the Dora Chat auth SDK
        // 初始化 Dora Chat 鉴权 SDK
        initAuth()
        // initializes the network stack
        // 初始化网络栈
        initHttpClient()
        // initializes the player background packs
        // 初始化播放器背景包
        initPlayerBackground()
        val endTime = System.currentTimeMillis()
        LogUtils.d("init end time:$endTime,cost ${(endTime - startTime) / 1000.0}s")
    }

    /**
     * Initializes player background.
     * 初始化播放器背景。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initPlayerBackground() {
        PlayerBgManager.allBgList = mutableListOf<PlayerBackground>().apply {
            addAll(PlayerBgFactory.createGalleryBackgroundItems(applicationContext))
            addAll(PlayerBgFactory.createSystemBackgroundItems(applicationContext))
            addAll(PlayerBgFactory.createMallBackgroundItems(applicationContext))
        }
    }

    /**
     * Initializes auth.
     * 初始化鉴权。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initAuth() {
        val config = DoraChatConfig.Builder(
            apiBaseUrl = AppConfig.URL_AUTH_SERVER,
            partitionId = PRODUCT_NAME,
            appName = APP_NAME,
            themeColor = ContextCompat.getColor(this, R.color.colorPrimary)
        )
            .enableLog(true)
            .showBrand(false)
            .loadAccessToken(true)
            .autoRefreshToken(true)
            .build()
        DoraChatSDK.init(this, config)
    }

    /**
     * Initializes pay.
     * 初始化支付。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * - Maintains the foreground notification.
     * - 维护前台服务通知栏。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initializePayment() {
        val skinThemeColor = ThemeSelector.getThemeColor(applicationContext)
        DoraFund.init(this, APP_NAME,
            getString(R.string.app_desc), URL_DOMAIN,
            arrayOf(EVMChains.ETHEREUM, EVMChains.POLYGON, EVMChains.AVALANCHE, EVMChains.BSC), skinThemeColor,
            object : DoraFund.PayListener {
                override fun onPayFailure(orderId: String, msg: String) {
                }

                override fun onSendTransactionToBlockchain(
                    orderId: String,
                    transactionHash: String
                ) {
                    val donation = DaoFactory.getDao(Donation::class.java).selectOne(
                        WhereBuilder.create().addWhereEqualTo(COLUMN_ORDER_ID, orderId)
                    )
                    if (donation != null) {
                        donation.transactionHash = transactionHash
                        donation.pending = true
                        DaoFactory.getDao(Donation::class.java).updateAsync(donation)
                        ToastUtils.showLong(getString(R.string.donate_successfully, transactionHash))
                    }
                }
            })
        DoraFund.createNotificationChannels(this)
    }

    /**
     * Initializes http.
     * 初始化HTTP。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initHttpClient() {
        RetrofitManager.initConfig {
            okhttp {
                connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
                readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
                addInterceptor(AuthInterceptor())
                addInterceptor(FormatLogInterceptor())
                build()
            }
            // Supports Observable requests
            // 支持Observable请求
            rxJava(true)
            // Supports Flow requests
            // 支持Flow请求
            flow(true)
            // Authentication
            // 认证
            mappingBaseUrl(AuthService::class.java, AppConfig.URL_AUTH_SERVER)
            // Chat room
            // 聊天室
            mappingBaseUrl(ChatService::class.java, AppConfig.URL_CHAT_SERVER)
            // Feedback and suggestions
            // 建议反馈
            mappingBaseUrl(FeedbackService::class.java, AppConfig.URL_FEEDBACK_SERVER)
            // Official product cluster
            // 官方产品簇
            mappingBaseUrl(AdService::class.java, AppConfig.URL_AD_SERVER)
            // App update
            // 应用更新
            mappingBaseUrl(ApkService::class.java, AppConfig.URL_APK_SERVER)
            // System message
            // 系统消息
            mappingBaseUrl(SysMsgService::class.java, AppConfig.URL_SYS_MSG_SERVER)
            // Files
            // 文件
            mappingBaseUrl(FileService::class.java, AppConfig.URL_FILE_SERVER)
            // Quiz
            // 竞猜
            mappingBaseUrl(GuessingService::class.java, GuessingService.SERVER_URL)
            // Analytics stats
            // 埋点统计
            mappingBaseUrl(TrackService::class.java, TrackService.SERVER_URL)
        }
    }

    /**
     * Initializes database.
     * 初始化数据库。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initDatabase() {
        Orm.init(this, OrmConfig.Builder()
            // custom database name
            // 自定义数据库名称
            .database(DB_NAME)
            // increments starting at 1
            // 从 1 开始递增
            .version(DB_VERSION)
            // The tables managed
            // 所管理的表
            .tables(
                // songs
                // 歌曲
                Music::class.java,
                // Artists
                // 歌手
                Artist::class.java,
                // albums
                // 专辑
                Album::class.java,
                // folders
                // 文件夹
                Folder::class.java,
                // donation records
                // 捐赠记录
                Donation::class.java,
                // download task queue (currently unused)
                // 下载任务队列（当前未使用）
                DownloadTask::class.java,
                // user profile
                // 用户资料
                DoraUserInfo::class.java,
                // gallery card
                // 图鉴卡片
                GalleryCard::class.java,
                // user points
                // 用户音符
                UserPoints::class.java,
                // points change records
                // 音符变动记录
                PointsRecord::class.java,
                // playback records
                // 播放记录
                PlayRecord::class.java,
                // daily check-in
                // 每日签到
                CheckIn::class.java,
                // user achievements
                // 用户成就
                UserAchievement::class.java
            )
            .build())
    }
}
