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
import site.doramusic.app.conf.AppConfig.Companion.CHANNEL_CN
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

class HomeFragment : BaseFragment<FragmentHomeBinding>(), AppConfig,
    MusicControl.OnConnectCompletionListener, IPlayerLyricDrawer {

    private lateinit var prefsManager: PrefsManager
    private lateinit var uiManager: UIManager
    private lateinit var bottomBar: UIBottomBar
    private lateinit var musicPlay: UIMusicPlay
    private lateinit var musicTimer: MusicTimer
    private lateinit var defaultArtwork: Bitmap
    private lateinit var musicDao: OrmDao<Music>
    private lateinit var artistDao: OrmDao<Artist>
    private lateinit var albumDao: OrmDao<Album>
    private lateinit var folderDao: OrmDao<Folder>
    private val adapter = HomeAdapter()
    private val sysMsgList = mutableListOf<DoraSysMsg>()
    private lateinit var tipDialog: DoraSingleButtonDialog

    // 防抖标记，防止短时间多次刷新统计
    private var isRefreshingStat = false

    val isHome: Boolean
        get() = uiManager.isLocal && !musicPlay.isOpened

    val isSlidingDrawerOpened: Boolean
        get() = musicPlay.isOpened

    companion object {
        const val EVENT_TYPE_SHOW_SYS_MSG_CONTENT = "show_sys_msg_content"
    }

    data class HomeItem @JvmOverloads constructor(
        @DrawableRes val iconRes: Int, val name: String,
        val musicNum: Long = 0
    ) {

        fun getMusicNum(): String {
            return musicNum.toString()
        }
    }

    private fun loadSysMsg(binding: FragmentHomeBinding) {
        if (!NetUtils.checkNetworkAvailable(requireContext())) {
            binding.fpHome.visibility = View.GONE
            return
        }
        net {
            val list = result(SysMsgService::class) { getSysMsgList(PRODUCT_NAME) }?.data
            val visibleList = list?.filter { it.visible == 1 }
            if (visibleList.isNullOrEmpty()) {
                binding.fpHome.visibility = View.GONE
                return@net
            }
            showSysMsg(visibleList)
        }
    }

    private fun showSysMsg(list: List<DoraSysMsg>) {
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

    override fun onResume() {
        super.onResume()
        // 后台恢复立即刷新听歌统计
        if (!isRefreshingStat) {
            loadStatData(mBinding)
        }
    }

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
        MediaManager.connectService(requireContext())
        MediaManager.setOnCompletionListener(this)
        defaultArtwork = BitmapFactory.decodeResource(
            resources,
            R.drawable.bottom_bar_cover_bg
        )
        prefsManager = PrefsManager(requireContext())
        uiManager = UIManager(this, binding.root)
        bottomBar = UIBottomBar(this, uiManager)
        musicPlay = UIMusicPlay(this, uiManager)
        musicTimer = MusicTimer(bottomBar.handler, musicPlay.handler)
        musicPlay.setMusicTimer(musicTimer)
        if (!prefsManager.isBannerClosed()) {
            loadAds(binding)
        }
//        loadGuessing(binding)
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
                    showAutoPausePopup(icon)
                }
            }
        })
        loadSysMsg(binding)
        loadStatData(binding)
        binding.rvHomeModule.adapter = adapter
        binding.rvHomeModule.setBackgroundResource(R.drawable.shape_home_module)
        binding.rvHomeModule.itemAnimator = DefaultItemAnimator()
        val spanCount = if (PadUtils.isPadLandscape(requireContext()))
            MUSIC_MENU_PAD_GRID_COLUMN_NUM else MUSIC_MENU_GRID_COLUMN_NUM
        binding.rvHomeModule.layoutManager = GridLayoutManager(context, spanCount)
        adapter.setOnItemClickListener { _, _, position ->
            var from = -1
            when (position) {
                0 // 我的音乐
                    -> from = AppConfig.ROUTE_START_FROM_LOCAL
                1 // 歌手
                    -> from = AppConfig.ROUTE_START_FROM_ARTIST
                2 // 专辑
                    -> from = AppConfig.ROUTE_START_FROM_ALBUM
                3 // 文件夹
                    -> from = AppConfig.ROUTE_START_FROM_FOLDER
                4 // 我的最爱
                    -> from = AppConfig.ROUTE_START_FROM_FAVORITE
                5 // 最近播放
                    -> from = AppConfig.ROUTE_START_FROM_LATEST
            }
            uiManager.setContentType(from)
        }
        adapter.setList(getHomeItems())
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
        addDisposable(RxBus.getInstance()
            .toObservable(RefreshHomeItemEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                onRefreshLocalMusic()
            })
        addDisposable(RxBus.getInstance()
            .toObservable(RefreshFavoriteEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                onRefreshLocalMusic()
            })
        addDisposable(RxBus.getInstance()
            .toObservable(ChangeSkinEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                bottomBar.updateProgressColor()
                musicPlay.updateBottomBarColor()
                val skinThemeColor = ThemeSelector.getThemeColor(requireContext())
                // 更新自动暂停倒计时按钮的颜色
                (mBinding.titlebarHome.getMenuBoxList()[0].getChildAt(0) as ImageView).imageTintList =
                    ColorStateList.valueOf(skinThemeColor)
            })
        addDisposable(RxBus.getInstance()
            .toObservable(RefreshStatEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                loadStatData(binding)
            })
        addDisposable(RxBus.getInstance()
            .toObservable(PlayMusicEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                onPlayMusic(it.playState, it.pendingProgress)
                // 播放完成后刷新统计
                // onCompletion 之后会变成 MPS_INVALID / MPS_NO_FILE，代表一首歌统计入库完毕
                if ((it.playState == AppConfig.MPS_INVALID || it.playState == AppConfig.MPS_NO_FILE) && !isRefreshingStat) {
                    refreshStatAsync()
                }
            })
        addDisposable(RxBus.getInstance()
            .toObservable(HomeBannerEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                if (it.isHidden) {
                    binding.clBanner.visibility = View.GONE
                } else {
                    loadAds(binding)
                }
            })
    }

    /**
     * 异步刷新统计面板，带防抖。
     */
    private fun refreshStatAsync() {
        isRefreshingStat = true
        lifecycleScope.launch(Dispatchers.IO) {
            val today = PlayStatManager.getDailyStat()
            val month = PlayStatManager.getMonthlyStat()
            val year = PlayStatManager.getAnnualStat()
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
     * 屏幕旋转回调，动态切换网格列数。
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val spanCount = if (PadUtils.isPadLandscape(requireContext()))
            MUSIC_MENU_PAD_GRID_COLUMN_NUM else MUSIC_MENU_GRID_COLUMN_NUM
        mBinding.rvHomeModule.layoutManager = GridLayoutManager(context, spanCount)
        adapter.notifyDataSetChanged()
    }

    private fun showAutoPausePopup(anchorView: View) {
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
            AchHelper.onSleepAchievement(requireContext())
        } else {
            startActivity(IntentUtils.getRequestOverlayPermissionIntent(requireContext().packageName))
        }
    }

    private fun loadStatData(binding: FragmentHomeBinding) {
        lifecycleScope.launch(Dispatchers.IO) {
            val today = PlayStatManager.getDailyStat()
            val month = PlayStatManager.getMonthlyStat()
            val year = PlayStatManager.getAnnualStat()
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

    override fun isAutoDispose(): Boolean {
        return true
    }

    private suspend fun initGuest() : GuestSession? {
        val resp = try {
            api(GuessingService::class) {
                initGuest()
            }?.data
        } catch (e: Exception) {
            showShortToast(e.toString())
            null
        }
        SPUtils.writeString(requireContext(), EXTRA_TOKEN, resp?.token)
        SPUtils.writeString(requireContext(), EXTRA_USER_ID, resp?.userId)
        return resp
    }

    private suspend fun getAvailableGuestSession(): GuestSession? {
        val token = SPUtils.readString(requireContext(), EXTRA_TOKEN)
        val userId = SPUtils.readString(requireContext(), EXTRA_USER_ID)
        // 本地没缓存
        if (TextUtils.isEmpty(token) || TextUtils.isEmpty(userId)) {
            return initGuest()
        }
        // 服务端验证 token
        val resp = result(GuessingService::class) {
            checkGuestToken(token)
        }
        return if (resp?.data == true) {
            GuestSession(token, userId)
        } else {
            initGuest()
        }
    }

    private fun loadGuessing(binding: FragmentHomeBinding) {
        net {
            val data = result(AdService::class) { isGuessingOpened(PRODUCT_NAME) }?.data
            val visible = data?.visible
            val guessingEnable = data?.configValue
            if (visible == 1 && guessingEnable == "true") {
                binding.rlGuessingContent.visibility = View.VISIBLE
                var token: String?
                var userId: String?
//                if (UserManager.ins?.currentUser == null) {
//                    val guestSession = getAvailableGuestSession()
//                    token = guestSession?.token
//                    userId = guestSession?.userId
//                } else {
//                    token = UserManager.ins?.currentUser?.accessToken
//                    userId = UserManager.ins?.currentUser?.erc20
//                }
//                binding.rlGuessingContent.setOnClickListener {
//                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_GUESSING)
//                    open(ARoutePath.ACTIVITY_GUESSING) {
//                        withString(EXTRA_TOKEN, token)
//                        withString(EXTRA_USER_ID, userId)
//                    }
//                }
            }
            val topic = result(AdService::class) { getGuessingTopic(PRODUCT_NAME) }?.data?.configValue
            if (TextUtils.isNotEmpty(topic)) {
                binding.tvGuessingTopic.text = topic
            }
        }
    }

    private fun loadAds(binding: FragmentHomeBinding) {
        net {
            val data =  result(AdService::class) { isShowBannerAds(PRODUCT_NAME) }?.data
            val visible = data?.visible
            val adEnable = data?.configValue
            if (visible == 1 && adEnable == "true") {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_AD_EXPOSURE)
                // 广告印象
                spmAdImpression("official")
                binding.clBanner.visibility = View.VISIBLE
                val banners = result(AdService::class) {
                    getBannerAds(PRODUCT_NAME, CHANNEL_CN)
                }?.data
                val result = arrayListOf<String>()
                if (banners != null) {
                    if (banners.isNotEmpty()) {
                        for (banner in banners) {
                            banner.imgUrl?.let { result.add(it) }
                        }
                    }
                }
                // 至少2个圆点才显示
                if (result.size > 1) {
                    binding.indicator.visibility = View.VISIBLE
                    binding.indicator.setIndicatorCount(result.size)
                }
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

    fun getFileExtension(url: String): String {
        return url.substringAfterLast('.', "")
            .substringBefore('?')
            .lowercase()
    }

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

    fun onRefreshLocalMusic() {
        val homeItems = getHomeItems()
        adapter.setList(homeItems)
    }

    private fun onPlayMusic(playState: Int, pendingProgress: Int) {
        val music = MediaManager.curMusic ?: run {
            LogUtils.d("当前无歌曲")
            return
        }
        when (playState) {
            AppConfig.MPS_INVALID, AppConfig.MPS_NO_FILE -> {
                musicTimer.stopTimer()
                refreshUI(0, music, true, pendingProgress)
                updateNotification(music)
            }
            AppConfig.MPS_PREPARE -> {
                musicTimer.stopTimer()
                refreshUI(0, music, true, pendingProgress)
                updateNotification(music)
                loadArtwork(music)
            }
            AppConfig.MPS_PAUSE -> {
                musicTimer.startTimer()
                refreshUI(MediaManager.position(), music, true, pendingProgress)
                musicPlay.loadLyric(music)
                updateNotification(music)
                loadArtwork(music)
            }
            AppConfig.MPS_PLAYING -> {
                musicTimer.startTimer()
                refreshUI(MediaManager.position(), music, false, pendingProgress)
                musicPlay.loadLyric(music)
                updateNotification(music)
                loadArtwork(music)
            }
        }
    }

    private fun refreshUI(progress: Int, music: Music, showPlay: Boolean, pendingProgress: Int) {
        musicPlay.refreshUI(progress, music.duration, music)
        musicPlay.showPlay(showPlay)
        bottomBar.refreshUI(progress, music.duration, music)
        bottomBar.setSecondaryProgress(pendingProgress)
        bottomBar.showPlay(showPlay)
    }

    private fun updateNotification(music: Music) {
        try {
            val bitmap =
                MusicUtils.getCachedArtwork(context, music.albumId.toLong(), defaultArtwork)
            MediaManager.updateNotification(bitmap, music.musicName, music.artist)
        } catch (e: UnsupportedOperationException) {
            MediaManager.updateNotification(defaultArtwork, music.musicName, music.artist)
            LogUtils.e(e.toString())
            // java.lang.UnsupportedOperationException: Unknown or unsupported URL: content://media/external/audio/albumart/-840129354
        }
    }

    private fun loadArtwork(music: Music) {
        try {
            val bitmap =
                MusicUtils.getCachedArtwork(context, music.albumId.toLong(), defaultArtwork)
            if (music.albumId != -1) {
                musicPlay.loadRotateCover(bitmap ?: musicPlay.createDefaultCover())
            } else {
                musicPlay.loadRotateCover(defaultArtwork)
            }
        } catch (e: UnsupportedOperationException) {
            musicPlay.loadRotateCover(defaultArtwork)
            LogUtils.e(e.toString())
            // java.lang.UnsupportedOperationException: Unknown or unsupported URL: content://media/external/audio/albumart/-840129354
        }
    }

    class ImageAdapter(val banners: List<String>) : BannerAdapter<String, ImageView>() {
        override fun getItemCount(): Int {
            return banners.size
        }

        override fun getItem(position: Int): String {
            return banners[position]
        }

        override fun onCreateView(context: Context): ImageView {
            val imageView = ImageView(context)
            imageView.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            return imageView
        }

        override fun onBindView(view: ImageView, model: String, position: Int) {
            Glide.with(view)
                .load(model)
                .apply(RequestOptions.bitmapTransform(RoundedCorners(30)))
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .into(view)
        }
    }

    /**
     * 获取均衡器支持的频率。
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

    private fun applyEqualizer() {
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
            } catch (ignore : RuntimeException) {
            }
        }
    }

    override fun onConnectCompletion(service: IMediaService) {
        applyEqualizer()
        bottomBar.initData()
    }

    override fun getLayoutId(): Int {
        return R.layout.fragment_home
    }

    override fun showDrawer() {
        if (!musicPlay.isOpened) {
            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_PLAYER)
            spmSelectContent("打开播放控制器界面")
            musicPlay.open()
        }
    }

    override fun hideDrawer() {
        if (musicPlay.isOpened) {
            spmSelectContent("关闭播放控制器界面")
            musicPlay.close()
        }
    }
}
