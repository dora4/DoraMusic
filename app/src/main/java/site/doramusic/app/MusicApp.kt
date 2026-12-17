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
 * 朵拉音乐，永久免费！它是一个开源的Android手机本地音乐播放器。极致体验，启动秒播，为专注工作而生。
 * 完全掌控音乐播放内核，体验DIY一个音乐播放器的乐趣。
 */
class MusicApp : BaseApplication(), AppConfig {

    private val initScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineName("AppInit")
    )

    companion object {

        /**
         * 标记是否初始化完成，可以从启动页进入主界面。
         */
        var isAppInitialized = false
    }

    override fun onCreate() {
        super.onCreate()
        init()
        // 懒加载
        ThreadUtils.lazyLoad {
            val startTime = System.currentTimeMillis()
            LogUtils.d("initPay start time:$startTime")
            initScope.launch {
                runCatching {
                    withTimeout(1_000.milliseconds) { initPay() } // 1秒超时
                }
            }
            val endTime = System.currentTimeMillis()
            LogUtils.d("initPay end time:$endTime,cost ${(endTime - startTime) / 1000.0}s")
            isAppInitialized = true
        }
    }

    private fun init() {
        val startTime = System.currentTimeMillis()
        LogUtils.d("init start time:$startTime")
        initDb()    // 初始化SQLite数据库的表
        initAuth()  // 初始化Dora Chat认证SDK
        initHttp()   // 初始化网络框架
        initPlayerBg()  // 初始化播放器背景包
        val endTime = System.currentTimeMillis()
        LogUtils.d("init end time:$endTime,cost ${(endTime - startTime) / 1000.0}s")
    }

    private fun initPlayerBg() {
        PlayerBgManager.allBgList = mutableListOf<PlayerBackground>().apply {
            addAll(PlayerBgFactory.createGalleryBackgrounds(applicationContext))
            addAll(PlayerBgFactory.createSystemBackgrounds(applicationContext))
            addAll(PlayerBgFactory.createMallBackgrounds(applicationContext))
        }
    }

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

    private fun initPay() {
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

    private fun initHttp() {
        RetrofitManager.initConfig {
            okhttp {
                connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
                readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
                addInterceptor(AuthInterceptor())
                addInterceptor(FormatLogInterceptor())
                build()
            }
            // 支持Observable请求
            rxJava(true)
            // 支持Flow请求
            flow(true)
            // 认证
            mappingBaseUrl(AuthService::class.java, AppConfig.URL_AUTH_SERVER)
            // 聊天室
            mappingBaseUrl(ChatService::class.java, AppConfig.URL_CHAT_SERVER)
            // 建议反馈
            mappingBaseUrl(FeedbackService::class.java, AppConfig.URL_FEEDBACK_SERVER)
            // 官方产品簇
            mappingBaseUrl(AdService::class.java, AppConfig.URL_AD_SERVER)
            // 应用更新
            mappingBaseUrl(ApkService::class.java, AppConfig.URL_APK_SERVER)
            // 系统消息
            mappingBaseUrl(SysMsgService::class.java, AppConfig.URL_SYS_MSG_SERVER)
            // 文件
            mappingBaseUrl(FileService::class.java, AppConfig.URL_FILE_SERVER)
            // 竞猜
            mappingBaseUrl(GuessingService::class.java, GuessingService.SERVER_URL)
            // 埋点统计
            mappingBaseUrl(TrackService::class.java, TrackService.SERVER_URL)
        }
    }

    private fun initDb() {
        Orm.init(this, OrmConfig.Builder()
            .database(DB_NAME)      // 自定义数据库名称
            .version(DB_VERSION)    // 从1开始递增
            // 所管理的表
            .tables(
                Music::class.java,  // 歌曲
                Artist::class.java, // 艺术家
                Album::class.java,  // 专辑
                Folder::class.java, // 文件夹
                Donation::class.java,  // 捐助记录
                DownloadTask::class.java,   // 下载任务队列（暂未使用）
                DoraUserInfo::class.java, // 用户资料
                GalleryCard::class.java,   // 图鉴卡片
                UserPoints::class.java, // 用户积分
                PointsRecord::class.java,    // 积分变更记录
                PlayRecord::class.java,  // 播放记录
                CheckIn::class.java, // 每日签到
                UserAchievement::class.java // 用户成就
            )
            .build())
    }
}
