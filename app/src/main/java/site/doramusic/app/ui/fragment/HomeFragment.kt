/**
 * File: HomeFragment.kt
 * 文件：HomeFragment.kt
 * Package: site.doramusic.app.ui.fragment
 * 包名：site.doramusic.app.ui.fragment
 * Responsibility: Home fragment: aggregates library counts, listening stats, system announcements, banner ads, the timed-pause entry and quiz/guest-session initialization, with debounced stat refreshes.
 * 职责：首页 Fragment：聚合曲库数量、听歌统计、系统公告、横幅广告、定时暂停入口与竞猜/游客会话初始化，统计刷新带防抖。
 * Role: UI page (Fragment)
 * 角色：页面（Fragment）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.fragment

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.audiofx.Equalizer
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.dorachat.auth.UserManager
import dora.BaseFragment
import dora.arouter.open
import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.firebase.SpmUtils.spmAdImpression
import dora.firebase.SpmUtils.spmSelectContent
import dora.http.DoraHttp.api
import dora.http.DoraHttp.net
import dora.http.DoraHttp.result
import dora.pay.DoraFund
import dora.util.*
import dora.widget.DoraBannerView
import dora.widget.DoraFlipperView
import dora.widget.DoraPopupWindow
import dora.widget.DoraSingleButtonDialog
import dora.widget.DoraTitleBar
import dora.widget.banner.BannerAdapter
import io.reactivex.android.schedulers.AndroidSchedulers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.APP_NAME
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TITLE
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TOKEN
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_URL
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_USER_ID
import site.doramusic.app.conf.AppConfig.Companion.MUSIC_MENU_GRID_COLUMN_NUM
import site.doramusic.app.conf.AppConfig.Companion.MAX_RECENT_MUSIC_NUM
import site.doramusic.app.conf.AppConfig.Companion.MUSIC_MENU_PAD_GRID_COLUMN_NUM
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.databinding.FragmentHomeBinding
import site.doramusic.app.db.Album
import site.doramusic.app.db.Artist
import site.doramusic.app.db.Folder
import site.doramusic.app.db.Music
import site.doramusic.app.event.ChangeSkinEvent
import site.doramusic.app.event.HomeBannerEvent
import site.doramusic.app.event.PlayMusicEvent
import site.doramusic.app.event.RefreshFavoriteEvent
import site.doramusic.app.event.RefreshHomeItemEvent
import site.doramusic.app.event.RefreshStatEvent
import site.doramusic.app.http.GuestSession
import site.doramusic.app.http.service.AdService
import site.doramusic.app.http.service.GuessingService
import site.doramusic.app.media.FloatingAutoPause
import site.doramusic.app.media.FloatingPlayer
import site.doramusic.app.media.IMediaService
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.MusicControl
import site.doramusic.app.stat.PlayStatManager
import site.doramusic.app.sysmsg.DoraSysMsg
import site.doramusic.app.sysmsg.SysMsgEvent
import site.doramusic.app.sysmsg.SysMsgService
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.activity.BrowserActivity
import site.doramusic.app.ui.activity.PlayVideoActivity
import site.doramusic.app.ui.adapter.HomeAdapter
import site.doramusic.app.ui.layout.IPlayerLyricDrawer
import site.doramusic.app.ui.layout.IMenuDrawer
import site.doramusic.app.ui.layout.UIBottomBar
import site.doramusic.app.ui.layout.UIMusicPlay
import site.doramusic.app.util.MusicTimer
import site.doramusic.app.util.MusicUtils
import site.doramusic.app.util.PadUtils
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.util.ThemeSelector
import java.util.*

/**
 * HomeFragment — UI page (Fragment).
 * HomeFragment — 页面（Fragment）。
 * Home fragment: aggregates library counts, listening stats, system announcements, banner ads, the timed-pause entry and quiz/guest-session initialization, with debounced stat refreshes.
 * 首页 Fragment：聚合曲库数量、听歌统计、系统公告、横幅广告、定时暂停入口与竞猜/游客会话初始化，统计刷新带防抖。
 * Main members: prefsManager, uiManager, bottomBar, musicPlay, musicTimer, defaultArtwork, musicDao, artistDao.
 * 主要成员：prefsManager、uiManager、bottomBar、musicPlay、musicTimer、defaultArtwork、musicDao、artistDao。
 * Key behavior: Reads or writes persisted preferences; Reads or writes the local ORM/SQLite database; Updates views or list rendering.
 * 关键行为：读写本地持久化偏好设置；读写本地 ORM/SQLite 数据库；更新视图或列表渲染。
 */
class HomeFragment : BaseFragment<FragmentHomeBinding>(), AppConfig,
    MusicControl.OnConnectCompletionListener, IPlayerLyricDrawer {

    /**
     * preferences manager: type PrefsManager.
     * 偏好设置管理器：类型为 PrefsManager。
     */
    private lateinit var prefsManager: PrefsManager

    /**
     * UI manager: type UIManager.
     * 界面管理器：类型为 UIManager。
     */
    private lateinit var uiManager: UIManager

    /**
     * bottom bar: type UIBottomBar.
     * bottom 栏：类型为 UIBottomBar。
     */
    private lateinit var bottomBar: UIBottomBar

    /**
     * music play: type UIMusicPlay.
     * 歌曲播放：类型为 UIMusicPlay。
     */
    private lateinit var musicPlay: UIMusicPlay

    /**
     * music timer: type MusicTimer.
     * 歌曲计时器：类型为 MusicTimer。
     */
    private lateinit var musicTimer: MusicTimer

    /**
     * default artwork: type Bitmap.
     * 默认封面图：类型为 Bitmap。
     */
    private lateinit var defaultArtwork: Bitmap

    /**
     * music dao: type OrmDao<Music>.
     * 歌曲 DAO：类型为 OrmDao<Music>。
     */
    private lateinit var musicDao: OrmDao<Music>

    /**
     * artist dao: type OrmDao<Artist>.
     * 歌手 DAO：类型为 OrmDao<Artist>。
     */
    private lateinit var artistDao: OrmDao<Artist>

    /**
     * album dao: type OrmDao<Album>.
     * 专辑 DAO：类型为 OrmDao<Album>。
     */
    private lateinit var albumDao: OrmDao<Album>

    /**
     * folder dao: type OrmDao<Folder>.
     * 文件夹 DAO：类型为 OrmDao<Folder>。
     */
    private lateinit var folderDao: OrmDao<Folder>

    /**
     * adapter: initialized to HomeAdapter().
     * 适配器：初始值为 HomeAdapter()。
     */
    private val adapter = HomeAdapter()

    /**
     * sys message list: used by clear, addAll; initialized to mutableListOf<DoraSysMsg>().
     * sys 消息列表：被 clear、addAll 使用；初始值为 mutableListOf<DoraSysMsg>()。
     */
    private val sysMsgList = mutableListOf<DoraSysMsg>()

    /**
     * tip dialog: type DoraSingleButtonDialog.
     * tip 对话框：类型为 DoraSingleButtonDialog。
     */
    private lateinit var tipDialog: DoraSingleButtonDialog

    /**
     * is refreshing stats: initialized to false.
     * 判断 refreshing 统计：初始值为 false。
     */
    // Debounce flag preventing repeated stats refreshes in a short window
    // 防抖标记，防止短时间多次刷新统计
    private var isRefreshingStat = false

    /**
     * is home: initialized to uiManager.isLocal && !musicPlay.isOpened; type Boolean get().
     * 判断 home：初始值为 uiManager.isLocal && !musicPlay.isOpened；类型为 Boolean get()。
     */
    val isHome: Boolean
        get() = uiManager.isLocal && !musicPlay.isOpened

    /**
     * is sliding drawer opened: initialized to musicPlay.isOpened; type Boolean get().
     * 判断 sliding 抽屉 opened：初始值为 musicPlay.isOpened；类型为 Boolean get()。
     */
    val isSlidingDrawerOpened: Boolean
        get() = musicPlay.isOpened

    /**
     * Companion object — UI page (Fragment).
     * 伴生对象 — 页面（Fragment）。
     * Home fragment: aggregates library counts, listening stats, system announcements, banner ads, the timed-pause entry and quiz/guest-session initialization, with debounced stat refreshes.
     * 首页 Fragment：聚合曲库数量、听歌统计、系统公告、横幅广告、定时暂停入口与竞猜/游客会话初始化，统计刷新带防抖。
     * Main members: EVENT_TYPE_SHOW_SYS_MSG_CONTENT.
     * 主要成员：EVENT_TYPE_SHOW_SYS_MSG_CONTENT。
     */
    companion object {
        
        /**
         * event type show sys message content: immutable constant; initialized to "show_sys_msg_content".
         * 事件类型显示 sys 消息内容：不可变常量；初始值为 "show_sys_msg_content"。
         */
        const val EVENT_TYPE_SHOW_SYS_MSG_CONTENT = "show_sys_msg_content"
    }

    /**
     * HomeItem — Data model.
     * HomeItem — 数据模型。
     * Home fragment: aggregates library counts, listening stats, system announcements, banner ads, the timed-pause entry and quiz/guest-session initialization, with debounced stat refreshes.
     * 首页 Fragment：聚合曲库数量、听歌统计、系统公告、横幅广告、定时暂停入口与竞猜/游客会话初始化，统计刷新带防抖。
     * Annotations: @JvmOverloads, @DrawableRes.
     * 注解：@JvmOverloads, @DrawableRes。
     * Main members: iconRes, name, musicNum, getMusicNum.
     * 主要成员：iconRes、name、musicNum、getMusicNum。
     * Key behavior: Updates views or list rendering.
     * 关键行为：更新视图或列表渲染。
     */
    data class HomeItem @JvmOverloads constructor(
        @DrawableRes val iconRes: Int, val name: String,
        val musicNum: Long = 0
    ) {

        /**
         * Returns music number.
         * 返回歌曲数量。
         * @return the resulting string
         * @return 返回string
         */
        fun getMusicCount(): String {
            return musicNum.toString()
        }
    }

    /**
     * Loads sys message.
     * 加载sys 消息。
     * @param binding binding (FragmentHomeBinding)
     * @param binding 绑定（FragmentHomeBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadSystemMessages(binding: FragmentHomeBinding) {
        if (!NetUtils.checkNetworkAvailable(requireContext())) {
            binding.fpHome.visibility = View.GONE
            return
        }
        net {
            val list = result(SysMsgService::class) { getSystemMessageList(PRODUCT_NAME) }?.data
            val visibleList = list?.filter { it.visible == 1 }
            if (visibleList.isNullOrEmpty()) {
                binding.fpHome.visibility = View.GONE
                return@net
            }
            showSystemMessageToast(visibleList)
        }
    }

    /**
     * Shows sys message.
     * 显示sys 消息。
     * @param list list (List<DoraSysMsg>)
     * @param list 列表（List<DoraSysMsg>）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showSystemMessageToast(list: List<DoraSysMsg>) {
        sysMsgList.clear()
        sysMsgList.addAll(list)

        mBinding.fpHome.visibility = View.VISIBLE
        mBinding.fpHome.clear()
        sysMsgList.forEach {
            mBinding.fpHome.addText(it.title)
        }
        mBinding.fpHome.setFlipperListener(object : DoraFlipperView.FlipperListener {
            override fun onFlipStart() {
            }

            override fun onFlipFinish() {
                // Hide when playback completes
                // 全部播完隐藏
                mBinding.fpHome.visibility = View.GONE
            }

            override fun onItemClick(index: Int, text: String) {
                val sysMsg = sysMsgList[index]
                tipDialog.show(
                    EVENT_TYPE_SHOW_SYS_MSG_CONTENT, sysMsg.content
                ) {
                    themeColor(ThemeSelector.getThemeColor(requireContext()))
                }
            }

            override fun onLoadText(index: Int, text: String) {
            }
        })
    }

    /**
     * Callback for resume.
     * 恢复的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onResume() {
        super.onResume()
        // Refresh listening stats as soon as the app returns from background
        // 后台恢复立即刷新听歌统计
        if (!isRefreshingStat) {
            loadStatisticsData(mBinding)
        }
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (FragmentHomeBinding)
     * @param binding 绑定（FragmentHomeBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: FragmentHomeBinding) {
        musicDao = DaoFactory.getDao(Music::class.java)
        artistDao = DaoFactory.getDao(Artist::class.java)
        albumDao = DaoFactory.getDao(Album::class.java)
        folderDao = DaoFactory.getDao(Folder::class.java)
        tipDialog = DoraSingleButtonDialog(
            requireActivity(),
            listener = object : DoraSingleButtonDialog.DialogListener {
                override fun onButtonClick(eventType: String) {
                }
            })
        defaultArtwork = BitmapFactory.decodeResource(
            resources,
            R.drawable.bottom_bar_cover_bg
        )
        prefsManager = PrefsManager(requireContext())
        uiManager = UIManager(this, binding.root)
        bottomBar = UIBottomBar(this, uiManager)
        musicPlay = UIMusicPlay(this, uiManager)
        musicTimer = MusicTimer(bottomBar.handler, musicPlay.handler)
        musicPlay.setMusicPlaybackTimer(musicTimer)
        if (!prefsManager.isBannerClosed()) {
            loadAdvertisements(binding)
        }
        loadGuessingData(binding)
        binding.statusbarHome.layoutParams = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight()
        )
        StatusBarUtils.setLightDarkStatusBar(activity, true, false)
        val drawable = BitmapDrawable()
        drawable.setBounds(
            0, 0, ScreenUtils.getScreenWidth(context),
            DensityUtils.DP26
        )
        val skinThemeColor = ThemeSelector.getThemeColor(requireContext())
        binding.titlebarHome.addMenuButton(R.drawable.ic_alarm,
            resources.getDimension(R.dimen.title_bar_icon_size).toInt(),
            skinThemeColor)
        binding.titlebarHome.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {
            override fun onIconBackClick(icon: AppCompatImageView) {
                (context as IMenuDrawer).openDrawer()
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
                if (position == 0) {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SLEEP_TIMER_POPUP)
                    showAutoPauseSettingsPopup(icon)
                }
            }
        })
        loadSystemMessages(binding)
        loadStatisticsData(binding)
        binding.rvHomeModule.adapter = adapter
        binding.rvHomeModule.setBackgroundResource(R.drawable.shape_home_module)
        binding.rvHomeModule.itemAnimator = DefaultItemAnimator()
        val spanCount = if (PadUtils.isPadLandscape(requireContext()))
            MUSIC_MENU_PAD_GRID_COLUMN_NUM else MUSIC_MENU_GRID_COLUMN_NUM
        binding.rvHomeModule.layoutManager = GridLayoutManager(context, spanCount)
        adapter.setOnItemClickListener { _, _, position ->
            var from = -1
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (position) {
                // My Music
                // 我的音乐
                0
                    -> from = AppConfig.ROUTE_START_FROM_LOCAL
                // artists
                // 歌手
                1
                    -> from = AppConfig.ROUTE_START_FROM_ARTIST
                // albums
                // 专辑
                2
                    -> from = AppConfig.ROUTE_START_FROM_ALBUM
                // folders
                // 文件夹
                3
                    -> from = AppConfig.ROUTE_START_FROM_FOLDER
                // My Favorites
                // 我的收藏
                4
                    -> from = AppConfig.ROUTE_START_FROM_FAVORITE
                // recently played
                // 最近播放
                5
                    -> from = AppConfig.ROUTE_START_FROM_LATEST
            }
            uiManager.setContentType(from)
        }
        adapter.setList(getHomeItems())
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(SysMsgEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    sysMsgList.add(it.sysMsg)
                    mBinding.fpHome.visibility = View.VISIBLE
                    mBinding.fpHome.addText(it.sysMsg.title)
                }
        )
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(RefreshHomeItemEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                onRefreshLocalMusic()
            })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(RefreshFavoriteEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                onRefreshLocalMusic()
            })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(ChangeSkinEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                bottomBar.updateProgressColor()
                musicPlay.updateBottomBarColor()
                val skinThemeColor = ThemeSelector.getThemeColor(requireContext())
                // Update the color of the auto-pause countdown button
                // 更新自动暂停倒计时按钮的颜色
                (mBinding.titlebarHome.getMenuBoxList()[0].getChildAt(0) as ImageView).imageTintList =
                    ColorStateList.valueOf(skinThemeColor)
                DoraFund.setThemeColor(skinThemeColor)
            })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(RefreshStatEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                loadStatisticsData(binding)
            })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(PlayMusicEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                onPlayMusic(it.playState, it.pendingProgress)
                // Refresh stats after playback completes
                // 播放完成后刷新统计
                // after onCompletion it becomes MPS_INVALID / MPS_NO_FILE, meaning one song's stats have been stored
                // onCompletion 之后会变成 MPS_INVALID / MPS_NO_FILE，代表一首歌统计入库完毕
                if ((it.playState == AppConfig.MPS_INVALID || it.playState == AppConfig.MPS_NO_FILE) && !isRefreshingStat) {
                    refreshStatisticsAsync()
                }
            })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(HomeBannerEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                if (it.isHidden) {
                    binding.clBanner.visibility = View.GONE
                } else {
                    loadAdvertisements(binding)
                }
            })
        // Bind the service only after the pages exist, so an immediate connect callback can initialize the bottom bar
        // 页面全部创建后再绑定服务，确保立即回调时底部控制条已完成初始化
        MediaManager.connectToMediaService(requireContext())
        MediaManager.setPlaybackCompletionListener(this)
    }

    /**
     * Refresh the stats panel asynchronously with debounce.
     * 异步刷新统计面板，带防抖。
     *
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun refreshStatisticsAsync() {
        isRefreshingStat = true
        lifecycleScope.launch(Dispatchers.IO) {
            val today = PlayStatManager.getDailyStatistics()
            val month = PlayStatManager.getMonthlyStatistics()
            val year = PlayStatManager.getAnnualStatistics()
            withContext(Dispatchers.Main) {
                val ctx = requireContext()
                mBinding.tvDailyDuration.text = today.formatDuration(ctx)
                mBinding.tvDailyCount.text = ctx.resources.getQuantityString(R.plurals.stat_song, today.totalCount, today.totalCount)
                mBinding.tvMonthlyDuration.text = month.formatDuration(ctx)
                mBinding.tvMonthlyCount.text = ctx.resources.getQuantityString(R.plurals.stat_song, month.totalCount, month.totalCount)
                mBinding.tvAnnualDuration.text = year.formatDuration(ctx)
                mBinding.tvAnnualCount.text = ctx.resources.getQuantityString(R.plurals.stat_song, year.totalCount, year.totalCount)
            }
            isRefreshingStat = false
        }
    }

    /**
     * Screen rotation callback, switches the grid column count dynamically.
     * 屏幕旋转回调，动态切换网格列数。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param newConfig new config (Configuration)
     * @param newConfig new 配置（Configuration）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val spanCount = if (PadUtils.isPadLandscape(requireContext()))
            MUSIC_MENU_PAD_GRID_COLUMN_NUM else MUSIC_MENU_GRID_COLUMN_NUM
        mBinding.rvHomeModule.layoutManager = GridLayoutManager(context, spanCount)
        adapter.notifyDataSetChanged()
    }

    /**
     * Shows auto pause popup.
     * 显示自动暂停弹窗。
     * @param anchorView anchor view (View)
     * @param anchorView anchor 视图（View）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showAutoPauseSettingsPopup(anchorView: View) {
        val popup = DoraPopupWindow.create(anchorView.context)
            .contentView(R.layout.view_popup_auto_pause)
            .cornerRadius(12f)
            .strokeWidth(1)
            .strokeColor(ContextCompat.getColor(anchorView.context, R.color.divider_color))
            .backgroundColor(ContextCompat.getColor(anchorView.context, R.color.colorPanelFg))
            .onBind { view ->
                view.findViewById<TextView>(
                    R.id.tv_auto_pause_30
                ).setOnClickListener {
                    startAutoPause(30)
                    dismiss()
                }
                view.findViewById<TextView>(
                    R.id.tv_auto_pause_45
                ).setOnClickListener {
                    startAutoPause(45)
                    dismiss()
                }
                view.findViewById<TextView>(
                    R.id.tv_auto_pause_60
                ).setOnClickListener {
                    startAutoPause(60)
                    dismiss()
                }
            }
            .build()
        popup.show(anchorView, 0, DensityUtils.DP6)
    }

    /**
     * Starts auto pause.
     * 启动自动暂停。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param minutes minutes collection
     * @param minutes minutes集合
     * @return the resulting fun
     * @return 返回函数
     */
    private fun startAutoPause(minutes: Int) {
        if (IntentUtils.hasOverlayPermission(requireContext())) {
            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_START_SLEEP_TIMER,
                mapOf("minutes" to minutes)
            )
            val intent = Intent(
                context,
                FloatingAutoPause::class.java
            ).apply {
                action = FloatingAutoPause.ACTION_START
                putExtra(
                    FloatingAutoPause.EXTRA_DURATION,
                    minutes * 60 * 1000L
                )
            }
            requireContext().startService(intent)
            AchHelper.onSleepTimer(requireContext())
        } else {
            startActivity(IntentUtils.getRequestOverlayPermissionIntent(requireContext().packageName))
        }
    }

    /**
     * Loads stats data.
     * 加载统计数据。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @param binding binding (FragmentHomeBinding)
     * @param binding 绑定（FragmentHomeBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadStatisticsData(binding: FragmentHomeBinding) {
        lifecycleScope.launch(Dispatchers.IO) {
            val today = PlayStatManager.getDailyStatistics()
            val month = PlayStatManager.getMonthlyStatistics()
            val year = PlayStatManager.getAnnualStatistics()
            // Switches back to the main thread to update UI state
            // 切回主线程更新界面状态
            withContext(Dispatchers.Main) {
                val ctx = requireContext()
                binding.tvDailyDuration.text = today.formatDuration(ctx)
                binding.tvDailyCount.text = ctx.resources.getQuantityString(R.plurals.stat_song, today.totalCount, today.totalCount)
                binding.tvMonthlyDuration.text = month.formatDuration(ctx)
                binding.tvMonthlyCount.text = ctx.resources.getQuantityString(R.plurals.stat_song, month.totalCount, month.totalCount)
                binding.tvAnnualDuration.text = year.formatDuration(ctx)
                binding.tvAnnualCount.text = ctx.resources.getQuantityString(R.plurals.stat_song, year.totalCount, year.totalCount)
            }
        }
    }

    /**
     * Releases page-scoped resources when the view hierarchy is destroyed.
     * 视图层级销毁时释放页面级资源。
     * Notes:
     * 说明：
     * - Clears the playback completion listener so MediaManager does not retain the destroyed Fragment.
     * - 清空播放完成监听器，避免 MediaManager 继续持有已销毁的 Fragment。
     * - Stops the playback timer and releases the player page, bottom bar and page manager.
     * - 停止播放计时器，并释放播放页、底部控制条与页面管理器。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroyView() {
        // Detach from the service callback before the view is gone
        // 在视图销毁前解除服务回调绑定
        MediaManager.setPlaybackCompletionListener(null)
        // Stop timer ticks that would otherwise post to dead handlers
        // 停止计时器，避免继续向失效的 Handler 投递消息
        if (::musicTimer.isInitialized) {
            musicTimer.stopTimer()
        }
        // Release the player page, bottom bar and page manager in dependency order
        // 按依赖顺序释放播放页、底部控制条与页面管理器
        // Each field is checked first: the view may be destroyed before initData finishes
        // 先判断字段是否已初始化：视图可能在 initData 完成前就被销毁
        if (::musicPlay.isInitialized) {
            musicPlay.dispose()
        }
        if (::bottomBar.isInitialized) {
            bottomBar.dispose()
        }
        if (::uiManager.isInitialized) {
            uiManager.dispose()
        }
        // Dismiss a tips dialog that may still be attached to the window
        // 关闭可能仍附着在窗口上的提示弹窗
        if (::tipDialog.isInitialized) {
            runCatching {
                if (tipDialog.isShowing) {
                    tipDialog.dismiss()
                }
            }.onFailure {
                // The window may already be gone with the view; log it and keep tearing down the fragment
                // 窗口可能已随视图移除；记录日志并继续销毁 Fragment
                LogUtils.w("HomeFragment", "dismiss tip dialog failed", it)
            }
        }
        // Detach the adapter so the RecyclerView does not hold the Fragment
        // 解绑适配器，避免 RecyclerView 继续持有 Fragment
        mBinding.rvHomeModule.adapter = null
        super.onDestroyView()
    }

    /**
     * Checks whether auto dispose.
     * 判断是否自动 dispose。
     * @return true when auto dispose holds
     * @return 当自动 dispose成立时为 true
     */
    override fun isAutoDispose(): Boolean {
        return true
    }

    /**
     * Initializes guest.
     * 初始化游客。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting guest session, or null when unavailable
     * @return 返回游客会话，不可用时为 null
     */
    private suspend fun initializeGuestSession() : GuestSession? {
        val resp = try {
            api(GuessingService::class) {
                initializeGuestSession()
            }?.data
        } catch (e: Exception) {
            // Guest session is optional: show why it failed and continue without it
            // 游客会话属于可选功能：提示失败原因，并继续在无会话状态下运行
            LogUtils.e("HomeFragment", "initialize guest session failed", e)
            showShortToast(e.toString())
            null
        }
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeString(requireContext(), EXTRA_TOKEN, resp?.token)
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeString(requireContext(), EXTRA_USER_ID, resp?.userId)
        return resp
    }

    /**
     * Returns available guest session.
     * 返回可用游客会话。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting guest session, or null when unavailable
     * @return 返回游客会话，不可用时为 null
     */
    private suspend fun getAvailableGuestSession(): GuestSession? {
        val token = SPUtils.readString(requireContext(), EXTRA_TOKEN)
        val userId = SPUtils.readString(requireContext(), EXTRA_USER_ID)
        // No local cache
        // 本地没缓存
        if (TextUtils.isEmpty(token) || TextUtils.isEmpty(userId)) {
            return initializeGuestSession()
        }
        // Server-side token verification
        // 服务端验证 token
        val resp = result(GuessingService::class) {
            checkGuestSessionToken(token)
        }
        return if (resp?.data == true) {
            GuestSession(token, userId)
        } else {
            initializeGuestSession()
        }
    }

    /**
     * Loads quiz.
     * 加载竞猜。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param binding binding (FragmentHomeBinding)
     * @param binding 绑定（FragmentHomeBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadGuessingData(binding: FragmentHomeBinding) {
        net {
            val data = result(AdService::class) { isGuessingOpened(PRODUCT_NAME) }?.data
            val visible = data?.visible
            val guessingEnable = data?.configValue
            if (visible == 1 && guessingEnable == "true") {
                binding.rlGuessingContent.visibility = View.VISIBLE
                var token: String?
                var userId: String?
                if (UserManager.ins?.currentUser == null) {
                    val guestSession = getAvailableGuestSession()
                    token = guestSession?.token
                    userId = guestSession?.userId
                } else {
                    token = UserManager.ins?.currentUser?.accessToken
                    userId = UserManager.ins?.currentUser?.erc20
                }
                binding.rlGuessingContent.setOnClickListener {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_GUESSING)
                    open(ARoutePath.ACTIVITY_GUESSING) {
                        withString(EXTRA_TOKEN, token)
                        withString(EXTRA_USER_ID, userId)
                    }
                }
            }
            val topic = result(AdService::class) { getGuessingTopic(PRODUCT_NAME) }?.data?.configValue
            if (TextUtils.isNotEmpty(topic)) {
                binding.tvGuessingTopic.text = topic
            }
        }
    }

    /**
     * Loads ads.
     * 加载ads。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param binding binding (FragmentHomeBinding)
     * @param binding 绑定（FragmentHomeBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadAdvertisements(binding: FragmentHomeBinding) {
        net {
            val data =  result(AdService::class) { shouldShowBannerAds(PRODUCT_NAME) }?.data
            val visible = data?.visible
            val adEnable = data?.configValue
            if (visible == 1 && adEnable == "true") {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_AD_EXPOSURE)
                // Ad impression
                // 广告印象
                spmAdImpression("official")
                binding.clBanner.visibility = View.VISIBLE
                val banners = result(AdService::class) { getBannerAds(PRODUCT_NAME) }?.data
                val result = arrayListOf<String>()
                if (banners != null) {
                    if (banners.isNotEmpty()) {
                        for (banner in banners) {
                            banner.imgUrl?.let { result.add(it) }
                        }
                    }
                }
                // Shown only with at least 2 dots
                // 至少2个圆点才显示
                if (result.size > 1) {
                    binding.indicator.visibility = View.VISIBLE
                    binding.indicator.setIndicatorCount(result.size)
                }
                // Fixed 16:9 aspect ratio for displaying images
                // 宽高比固定16:9，便于展示图片
                binding.clBanner.layoutParams.height = (ScreenUtils.getScreenWidth() - DensityUtils.dp2px(48f)) * 9 / 16
                binding.banner.addOnPageChangeListener(object : DoraBannerView.OnPageChangeListener {
                    override fun onPageScrolled(
                        position: Int,
                        positionOffset: Float,
                        positionOffsetPixels: Int
                    ) {
                        binding.indicator.pageChangeCallback.onPageScrolled(position, positionOffset,
                            positionOffsetPixels)
                    }

                    override fun onPageSelected(position: Int) {
                        binding.indicator.pageChangeCallback.onPageSelected(position)
                    }

                    override fun onPageScrollStateChanged(state: Int) {
                        binding.indicator.pageChangeCallback.onPageScrollStateChanged(state)
                    }
                })
                binding.banner.setOnBannerClickListener(object : DoraBannerView.OnBannerClickListener {
                    override fun onBannerClick(view: DoraBannerView, position: Int) {
                        val url = banners?.get(position)?.detailUrl
                        TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CLICK_AD,
                            mapOf("detail_url" to url))
                        url?.let {
                            val ext = getFileExtension(url)
                            // Branches by state or type to handle each case
                            // 按状态或类型分支处理不同场景
                            when (ext) {
                                "mp3", "aac", "flac" -> {
                                    if (IntentUtils.hasOverlayPermission(requireContext())) {
                                        val intent = Intent(requireContext(), FloatingPlayer::class.java)
                                        intent.putExtra(EXTRA_URL, url)
                                        requireContext().startService(intent)
                                    } else {
                                        startActivity(IntentUtils.getRequestOverlayPermissionIntent(requireContext().packageName))
                                    }
                                }
                                "mp4", "mov", "m4v", "webm", "mkv" -> {
                                    val intent = Intent(activity, PlayVideoActivity::class.java)
                                    intent.putExtra(AppConfig.EXTRA_TITLE, APP_NAME)
                                    intent.putExtra(AppConfig.EXTRA_URL, url)
                                    startActivity(intent)
                                }
                                else -> {
                                    if (TextUtils.isNotEmpty(url)) {
                                        val intent = Intent(activity, BrowserActivity::class.java)
                                        intent.putExtra(EXTRA_TITLE, APP_NAME)
                                        intent.putExtra(EXTRA_URL, url)
                                        startActivity(intent)
                                    }
                                }
                            }
                        }
                    }
                })
                val imageAdapter = ImageAdapter(result)
                binding.banner.setAdapter(imageAdapter)
            }
        }
    }

    /**
     * Returns file extension.
     * 返回文件 extension。
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     * @return the resulting string
     * @return 返回string
     */
    fun getFileExtension(url: String): String {
        return url.substringAfterLast('.', "")
            .substringBefore('?')
            .lowercase()
    }

    /**
     * Returns home items.
     * 返回home items。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting list home item
     * @return 返回list<home item>
     */
    private fun getHomeItems(): List<HomeItem> {
        val musicCount = musicDao.count()
        val artistCount = artistDao.count()
        val albumCount = albumDao.count()
        val folderCount = folderDao.count()
        val favoriteMusicQuery = QueryBuilder.create().where(
            WhereBuilder.create()
                .addWhereEqualTo(Music.COLUMN_FAVORITE, Music.IS_FAVORITE)
        )
        val favoriteCount = musicDao.count(favoriteMusicQuery)
        val latestMusicQuery = QueryBuilder.create().where(
            WhereBuilder.create()
                .addWhereGreaterThan(Music.COLUMN_LAST_PLAY_TIME, 0)
        )
        val latestCount =
            ViewUtils.clamp(
                musicDao.count(latestMusicQuery).toFloat(),
                MAX_RECENT_MUSIC_NUM.toFloat(),
                0f
            ).toLong()
        val homeItems = ArrayList<HomeItem>()
        homeItems.add(HomeItem(R.drawable.ic_local_music, getString(R.string.my_music), musicCount))
        homeItems.add(HomeItem(R.drawable.ic_local_artist, getString(R.string.artist), artistCount))
        homeItems.add(HomeItem(R.drawable.ic_local_album, getString(R.string.album), albumCount))
        homeItems.add(HomeItem(R.drawable.ic_local_folder, getString(R.string.folder), folderCount))
        homeItems.add(
            HomeItem(
                R.drawable.ic_local_favorite,
                getString(R.string.my_favorite), favoriteCount
            )
        )
        homeItems.add(
            HomeItem(
                R.drawable.ic_local_latest,
                getString(R.string.latest_play), latestCount
            )
        )
        return homeItems
    }

    /**
     * Callback for refresh local music.
     * 刷新本地歌曲的回调。
     */
    fun onRefreshLocalMusic() {
        val homeItems = getHomeItems()
        adapter.setList(homeItems)
    }

    /**
     * Callback for play music.
     * 播放歌曲的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @param playState play state (Int)
     * @param playState 播放状态（Int）
     * @param pendingProgress pending progress (Int)
     * @param pendingProgress 待处理进度（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun onPlayMusic(playState: Int, pendingProgress: Int) {
        val music = MediaManager.curMusic ?: run {
            LogUtils.d("当前无歌曲")
            return
        }
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (playState) {
            AppConfig.MPS_INVALID, AppConfig.MPS_NO_FILE -> {
                musicTimer.stopTimer()
                refreshNowPlayingInfo(0, music, true, pendingProgress)
                updateNotification(music)
            }
            AppConfig.MPS_PREPARE -> {
                musicTimer.stopTimer()
                refreshNowPlayingInfo(0, music, true, pendingProgress)
                updateNotification(music)
                loadAlbumArtwork(music)
            }
            AppConfig.MPS_PAUSE -> {
                musicTimer.startTimer()
                refreshNowPlayingInfo(MediaManager.position(), music, true, pendingProgress)
                musicPlay.loadSongLyric(music)
                updateNotification(music)
                loadAlbumArtwork(music)
            }
            AppConfig.MPS_PLAYING -> {
                musicTimer.startTimer()
                refreshNowPlayingInfo(MediaManager.position(), music, false, pendingProgress)
                musicPlay.loadSongLyric(music)
                updateNotification(music)
                loadAlbumArtwork(music)
            }
        }
    }

    /**
     * Refreshes UI.
     * 刷新界面。
     * @param progress target progress value
     * @param progress 目标进度值
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @param showPlay show play (Boolean)
     * @param showPlay 显示播放（Boolean）
     * @param pendingProgress pending progress (Int)
     * @param pendingProgress 待处理进度（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun refreshNowPlayingInfo(progress: Int, music: Music, showPlay: Boolean, pendingProgress: Int) {
        musicPlay.refreshNowPlayingInfo(progress, music.duration, music)
        musicPlay.updatePlayPauseButton(showPlay)
        bottomBar.refreshNowPlayingInfo(progress, music.duration, music)
        bottomBar.setSecondaryProgressValue(pendingProgress)
        bottomBar.updatePlayPauseButton(showPlay)
    }

    /**
     * Updates notification.
     * 更新通知栏。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateNotification(music: Music) {
        try {
            val bitmap =
                MusicUtils.getCachedArtwork(context, music.albumId.toLong(), defaultArtwork)
            MediaManager.updateNotification(bitmap, music.musicName, music.artist)
        } catch (e: UnsupportedOperationException) {
            // Fall back to the default artwork when the albumart URI cannot be opened on this device
            // 当前设备无法打开 albumart URI 时回退使用默认封面
            MediaManager.updateNotification(defaultArtwork, music.musicName, music.artist)
            LogUtils.w("HomeFragment", "update notification artwork failed: albumId=${music.albumId}", e)
        }
    }

    /**
     * Loads artwork.
     * 加载封面图。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadAlbumArtwork(music: Music) {
        try {
            val bitmap =
                MusicUtils.getCachedArtwork(context, music.albumId.toLong(), defaultArtwork)
            if (music.albumId != -1) {
                musicPlay.loadRotatingCoverImage(bitmap ?: musicPlay.createDefaultAlbumArt())
            } else {
                musicPlay.loadRotatingCoverImage(defaultArtwork)
            }
        } catch (e: UnsupportedOperationException) {
            // Fall back to the default cover so the rotating disc keeps rendering
            // 回退使用默认封面，保证旋转唱片继续显示
            musicPlay.loadRotatingCoverImage(defaultArtwork)
            LogUtils.w("HomeFragment", "load rotating album artwork failed: albumId=${music.albumId}", e)
        }
    }

    /**
     * ImageAdapter — List adapter.
     * ImageAdapter — 列表适配器。
     * Home fragment: aggregates library counts, listening stats, system announcements, banner ads, the timed-pause entry and quiz/guest-session initialization, with debounced stat refreshes.
     * 首页 Fragment：聚合曲库数量、听歌统计、系统公告、横幅广告、定时暂停入口与竞猜/游客会话初始化，统计刷新带防抖。
     * Main members: banners, getItemCount, getItem, onCreateView, imageView, onBindView.
     * 主要成员：banners、getItemCount、getItem、onCreateView、imageView、onBindView。
     * Key behavior: Updates views or list rendering.
     * 关键行为：更新视图或列表渲染。
     */
    class ImageAdapter(val banners: List<String>) : BannerAdapter<String, ImageView>() {
        /**
         * Returns item count.
         * 返回条目数量。
         * @return the resulting int
         * @return 返回int
         */
        override fun getItemCount(): Int {
            return banners.size
        }

        /**
         * Returns item.
         * 返回条目。
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @return the resulting string
         * @return 返回string
         */
        override fun getItem(position: Int): String {
            return banners[position]
        }

        /**
         * Callback for create view.
         * 创建视图的回调。
         * @param context Android Context used to reach resources and services
         * @param context Android 上下文，用于访问资源与系统服务
         * @return the resulting image view
         * @return 返回image 视图
         */
        override fun onCreateView(context: Context): ImageView {
            val imageView = ImageView(context)
            imageView.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            return imageView
        }

        /**
         * Callback for bind view.
         * 绑定视图的回调。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param view the target View
         * @param view 目标视图
         * @param model model (String)
         * @param model 模型（String）
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @return the resulting fun
         * @return 返回函数
         */
        override fun onBindView(view: ImageView, model: String, position: Int) {
            Glide.with(view)
                .load(model)
                .apply(RequestOptions.bitmapTransform(RoundedCorners(30)))
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .into(view)
        }
    }

    /**
     * Get the frequencies supported by the equalizer.
     * 获取均衡器支持的频率。
     *
     * @return the resulting int array
     * @return 返回int array
     */
    private fun getEqualizerFreq(): IntArray {
        val equalizer = Equalizer(0, 0)
        val bands = equalizer.numberOfBands
        val freqs = IntArray(bands.toInt())
        for (i in 0 until bands) {
            val centerFreq = equalizer.getCenterFreq(i.toShort()) / 1000
            freqs[i] = centerFreq
        }
        return freqs
    }

    /**
     * Applies equalizer.
     * 应用均衡器。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun applyEqualizerSettings() {
        val prefsManager = PrefsManager(requireContext())
        val equalizerFreq = getEqualizerFreq()
        val size = equalizerFreq.size
        val decibels = IntArray(size)
        val equalizerDecibels = prefsManager.getEqualizerDecibels()
        if (equalizerDecibels.isNotEmpty()) {
            val values = equalizerDecibels.split(",".toRegex()).toTypedArray()
            for (i in values.indices) {
                decibels[i] = Integer.valueOf(values[i])
            }
            try {
                MediaManager.setEqualizer(decibels)
            } catch (e: RuntimeException) {
                // The audio service may not be bound yet: keep the saved values and retry on the next start
                // 音频服务可能尚未绑定：保留已保存的数值，下次启动时重试
                LogUtils.w("HomeFragment", "apply saved equalizer settings failed", e)
            }
        }
    }

    /**
     * Callback for connect completion.
     * 连接完成的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param service service (IMediaService)
     * @param service 服务（IMediaService）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onConnectCompletion(service: IMediaService) {
        applyEqualizerSettings()
        val curMusic = MediaManager.curMusic
        val playState = MediaManager.getPlayState()
        val autoPlay = PrefsManager(requireContext()).isColdLaunchAutoPlay()
        if (curMusic != null &&
            playState != AppConfig.MPS_NO_FILE &&
            playState != AppConfig.MPS_INVALID
        ) {
            // Restore the existing playback session and synchronize the UI
            // 恢复现有播放会话并同步界面
            onPlayMusic(playState, MediaManager.pendingProgress())
            // Resume or start playback only when auto-play is enabled
            // 仅在开启自动播放时恢复或启动播放
            if (autoPlay && playState != AppConfig.MPS_PLAYING) {
                if (playState == AppConfig.MPS_PAUSE) {
                    MediaManager.resume()
                } else {
                    MediaManager.playById(curMusic.songId)
                }
            }
            return
        }
        // No valid playback session: load the last played song
        // 没有有效播放会话：加载上次播放的歌曲
        bottomBar.initData()
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.fragment_home
    }

    /**
     * Shows drawer.
     * 显示抽屉。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun showDrawer() {
        if (!musicPlay.isOpened) {
            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_PLAYER)
            spmSelectContent("打开播放控制器界面")
            musicPlay.open()
        }
    }

    /**
     * Hides drawer.
     * 隐藏抽屉。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun hideDrawer() {
        if (musicPlay.isOpened) {
            spmSelectContent("关闭播放控制器界面")
            musicPlay.close()
        }
    }
}
