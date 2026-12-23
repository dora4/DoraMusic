package site.doramusic.app.ui.layout

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.AbsListView
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.SeekBar
import android.widget.SlidingDrawer
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.db.table.OrmTable
import dora.skin.SkinManager
import dora.util.DensityUtils
import dora.util.RxBus
import dora.widget.DoraIndicatorView
import dora.widget.DoraRotateView
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.COLOR_THEME
import site.doramusic.app.db.Music
import site.doramusic.app.event.PlayerBackgroundChangedEvent
import site.doramusic.app.event.PlaylistChangedEvent
import site.doramusic.app.event.RefreshFavoriteEvent
import site.doramusic.app.lrc.LyricLine
import site.doramusic.app.lrc.LyricScroller
import site.doramusic.app.lrc.loader.DoraLyricLoader
import site.doramusic.app.lrc.loader.LyricLoader
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.PlayModeControl
import site.doramusic.app.score.PlayerBgManager
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.ui.UIFactory
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.adapter.LyricAdapter
import site.doramusic.app.util.MusicTimer
import site.doramusic.app.util.PadUtils
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.widget.SlidingView

/**
 * 音乐播放控制、歌词滚动界面。
 */
class UIMusicPlay(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager),
    View.OnClickListener, AppConfig, SeekBar.OnSeekBarChangeListener,
    SlidingDrawer.OnDrawerCloseListener, SlidingDrawer.OnDrawerOpenListener {

    /**
     * 外部要用，不能private。
     */
    val handler: Handler
    private val curVolume: Int
    private val maxVolume: Int
    private val audioManager: AudioManager by lazy {
        manager.view.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    private val contentView: View = manager.view
    private lateinit var btnMusicPlayMode: ImageButton
    private lateinit var llMusicPlayVolume: LinearLayout
    private lateinit var sbMusicPlayPlayback: SeekBar
    private lateinit var sbMusicPlayVolume: SeekBar
    private lateinit var tvSlidingMusicName: TextView
    private lateinit var tvSlidingArtist: TextView
    private lateinit var llBottomLayout: LinearLayout
    private lateinit var tvMusicPlayTotalTime: TextView
    private lateinit var tvMusicPlayCurTime: TextView
    private lateinit var btnMusicPlayPrev: ImageButton
    private lateinit var btnMusicPlayNext: ImageButton
    private lateinit var btnMusicPlayPlay: ImageButton
    private lateinit var btnMusicPlayPause: ImageButton
    private lateinit var btnMusicPlayVolume: ImageButton
    private lateinit var btnMusicPlayFavorite: ImageButton
    private lateinit var statusBarLyric: View
    private lateinit var slidingView: SlidingView
    private var curMusic: Music? = null
    private lateinit var viewPager: ViewPager
    private lateinit var indicatorView: DoraIndicatorView
    private lateinit var coverContainer: FrameLayout
    private lateinit var sceneContainer: FrameLayout
    private lateinit var lrcContainer: FrameLayout
    private lateinit var rotateCoverView: DoraRotateView
    private lateinit var lrcEmptyView: TextView
    private lateinit var lrcListView: ListView
    private val lyricAdapter: LyricAdapter by lazy {
        LyricAdapter(manager.view.context)
    }
    private var musicTimer: MusicTimer? = null
    private var playAuto: Boolean = false
    private var seekBarProgress: Int = 0
    /** 拖动进度条中：期间不回写播放器位置，避免松手后进度弹回起点。 */
    private var seeking: Boolean = false
    private val musicDao: OrmDao<Music> by lazy {
        DaoFactory.getDao(Music::class.java)
    }
    private val lyricScroller: LyricScroller = LyricScroller()
    private val volumeHandler: Handler = Handler()
    private val lyricLoader: LyricLoader
    private val playModeControl: PlayModeControl by lazy {
        PlayModeControl(manager.view.context)
    }
    private lateinit var defaultArtwork: Bitmap
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val isOpened: Boolean
        get() = slidingView.isOpened

    private var r: Runnable = Runnable {
        llMusicPlayVolume.visibility = View.INVISIBLE
        llMusicPlayVolume.startAnimation(
            AnimationUtils.loadAnimation(
                this.manager.view.context,
                R.anim.anim_fade_out
            )
        )
    }

    private var disposable: CompositeDisposable? = null

    private fun addDisposable(d: Disposable) {
        if (disposable == null) {
            disposable = CompositeDisposable()
        }
        disposable!!.add(d)
    }

    private fun dispose() {
        disposable?.dispose()
    }

    private val lyricListener = object : LyricScroller.LyricListener {

        override fun onLyricLoaded(lyricLines: MutableList<LyricLine>, index: Int) {
            lyricAdapter.setLyric(lyricLines)
            lyricAdapter.setCurrentSentenceIndex(index)
            lyricAdapter.notifyDataSetChanged()
        }

        override fun onLyricSentenceChanged(indexOfCurSentence: Int) {
            lyricAdapter.setCurrentSentenceIndex(indexOfCurSentence)
            lyricAdapter.notifyDataSetChanged()
            lrcListView.smoothScrollToPositionFromTop(
                indexOfCurSentence,
                lrcListView.height / 2, 500
            )
        }
    }

    init {
        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        curVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        initViews(manager.view.context)
        handler = object : Handler(Looper.getMainLooper()) {
            override fun handleMessage(msg: Message) {
                super.handleMessage(msg)
                refreshSeekProgress(
                    MediaManager.position(),
                    MediaManager.duration()
                )
            }
        }
        lyricLoader = DoraLyricLoader(lyricScroller, lyricListener)
        addDisposable(
            RxBus.getInstance()
                .toObservable(RefreshFavoriteEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    refreshFavorite(curMusic?.favorite ?: 0)
                })
        addDisposable(
            RxBus.getInstance()
                .toObservable(PlayerBackgroundChangedEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    refreshPlayerBackground(it.backgroundRes)
                })
        addDisposable(
            RxBus.getInstance()
                .toObservable(PlaylistChangedEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    if (MediaManager.playlist.isEmpty() || MediaManager.curMusic == null) {
                        resetToDefault()
                    }
                }
        )
    }

    fun updateBottomBarColor() {
        val prefsManager = PrefsManager(contentView.context)
        if (prefsManager.getSkinType() == 0) {
            llBottomLayout.setBackgroundColor(prefsManager.getSkinColor())
        } else {
            llBottomLayout.setBackgroundColor(SkinManager.getLoader().getColor(COLOR_THEME))
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun initViews(context: Context) {
        slidingView = findViewById(R.id.sv_home_drawer) as SlidingView
        statusBarLyric = findViewById(R.id.statusbar_lyric)
        tvSlidingMusicName = findViewById(R.id.tv_sliding_music_name) as TextView
        tvSlidingArtist = findViewById(R.id.tv_sliding_artist) as TextView
        llBottomLayout = findViewById(R.id.ll_player_bottom_layout) as LinearLayout
        btnMusicPlayPrev = findViewById(R.id.btn_music_play_prev) as ImageButton
        btnMusicPlayNext = findViewById(R.id.btn_music_play_next) as ImageButton
        btnMusicPlayPlay = findViewById(R.id.btn_music_play_play) as ImageButton
        btnMusicPlayPause = findViewById(R.id.btn_music_play_pause) as ImageButton
        btnMusicPlayVolume = findViewById(R.id.btn_music_play_volume) as ImageButton
        btnMusicPlayMode = findViewById(R.id.btn_music_play_mode) as ImageButton
        btnMusicPlayFavorite = findViewById(R.id.btn_music_play_favorite) as ImageButton
        updateBottomBarColor()
        statusBarLyric.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            getStatusBarHeight()
        )
        rotateCoverView = DoraRotateView(context)
        viewPager = findViewById(R.id.vp_music_play_cover_lyric) as ViewPager
        indicatorView = findViewById(R.id.indicator) as DoraIndicatorView
        lrcEmptyView = TextView(context)
        lrcEmptyView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        lrcEmptyView.gravity = Gravity.CENTER
        lrcEmptyView.text = ContextCompat.getString(context, R.string.no_lyrics)
        lrcEmptyView.setTextColor(ContextCompat.getColor(context, R.color.colorTextSecondary))
        lrcListView = ListView(context)
        lrcListView.isVerticalScrollBarEnabled = false
        lrcListView.adapter = lyricAdapter
        lrcListView.emptyView = lrcEmptyView
        lrcListView.overScrollMode = AbsListView.OVER_SCROLL_NEVER
        lrcListView.startAnimation(
            AnimationUtils.loadAnimation(
                context,
                android.R.anim.fade_in
            )
        )
        // 封面
        coverContainer = FrameLayout(context)
        coverContainer.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        // 歌词
//        lrcContainer = FrameLayout(context)
//        lrcContainer.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
//            ViewGroup.LayoutParams.MATCH_PARENT)

        // 场景
        sceneContainer = FrameLayout(context)
        sceneContainer.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val margin = context.resources.getDimension(R.dimen.player_cover_horizontal_margin).toInt()
        // 用当前 Activity 窗口的短边，避免后台回前台后全局 Display 宽高互换导致转盘翻倍
        val window = PadUtils.windowSize(context)
        val shortestSide = minOf(window[0], window[1])
        val coverSize = if (PadUtils.isPadLandscape(context)) DensityUtils.dp2px(400f) else shortestSide - margin
        val lp = FrameLayout.LayoutParams(coverSize, coverSize)
        lp.gravity = Gravity.CENTER
        rotateCoverView.setTextColor(
            ContextCompat.getColor(
                context,
                R.color.rotate_view_text_color
            )
        )
        rotateCoverView.setOuterTextSize(context.resources.getDimension(R.dimen.player_cover_album_text_size).toInt())
        rotateCoverView.setInnerTextSize(context.resources.getDimension(R.dimen.player_cover_text_size).toInt())
        rotateCoverView.setOuterCircleRadius(context.resources.getDimension(R.dimen.player_cover_outer_circle_radius).toInt())
        rotateCoverView.setAlbumTextCircleRadius(context.resources.getDimension(R.dimen.player_cover_album_text_circle_radius).toInt())
        rotateCoverView.setInnerCircleRadius(context.resources.getDimension(R.dimen.player_cover_inner_circle_radius).toInt())
        rotateCoverView.setAppName(AppConfig.APP_NAME)
        rotateCoverView.setAppNameTextYOffset(context.resources.getDimension(R.dimen.player_cover_app_name_y_offset).toInt())
        rotateCoverView.setAlbumText(AppConfig.ALBUM_TEXT)
        rotateCoverView.setAppSlogan(AppConfig.APP_SLOGAN)
        rotateCoverView.setAppSloganTextYOffset(context.resources.getDimension(R.dimen.player_cover_app_slogan_y_offset).toInt())
        rotateCoverView.setCopyright(AppConfig.COPY_RIGHT)
        rotateCoverView.setCopyrightTextYOffset(context.resources.getDimension(R.dimen.player_cover_copyright_y_offset).toInt())
        coverContainer.addView(rotateCoverView, lp)
//        lrcContainer.addView(lrcListView)
//        lrcContainer.addView(lrcEmptyView)
        val pageViews: MutableList<View> = ArrayList()
        pageViews.add(coverContainer)
//        pageViews.add(lrcContainer)
        pageViews.add(sceneContainer)
        // 设置播放器背景（走新的PlayerBgManager，自动兼容老用户）
        val selectedBgId = PlayerBgManager.getSelectedBgId(context)
        val selectedBg = PlayerBgManager.findBgById(selectedBgId)
        selectedBg?.imageRes?.let { resId ->
            slidingView.setHandleContentBackground(resId)
        } ?: run {
            // 选中是default，清空背景
            slidingView.clearHandleContentBackground()
        }
        viewPager.adapter = MusicPlayPagerAdapter(pageViews)

        viewPager.addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
            override fun onPageScrolled(
                position: Int,
                positionOffset: Float,
                positionOffsetPixels: Int
            ) {
                indicatorView.pageChangeCallback.onPageScrolled(
                    position,
                    positionOffset,
                    positionOffsetPixels
                )
            }

            override fun onPageSelected(position: Int) {
                indicatorView.pageChangeCallback.onPageSelected(position)
            }

            override fun onPageScrollStateChanged(state: Int) {
                indicatorView.pageChangeCallback.onPageScrollStateChanged(state)
            }
        })
        slidingView.setOnDrawerCloseListener(this)
        slidingView.setOnDrawerOpenListener(this)
        slidingView.setOnTouchListener { v, event ->
            event.action == MotionEvent.ACTION_DOWN
        }
        btnMusicPlayPrev.setOnClickListener(this)
        btnMusicPlayNext.setOnClickListener(this)
        btnMusicPlayPlay.setOnClickListener(this)
        btnMusicPlayPause.setOnClickListener(this)
        btnMusicPlayVolume.setOnClickListener(this)
        btnMusicPlayMode.setOnClickListener(this)
        btnMusicPlayFavorite.setOnClickListener(this)
        sbMusicPlayPlayback = findViewById(R.id.sb_music_play_playback) as SeekBar
        sbMusicPlayVolume = findViewById(R.id.sb_music_play_volume) as SeekBar
        sbMusicPlayVolume.max = maxVolume
        sbMusicPlayVolume.progress = curVolume
        sbMusicPlayPlayback.setOnSeekBarChangeListener(this)
        sbMusicPlayVolume.setOnSeekBarChangeListener(this)
        tvMusicPlayCurTime = findViewById(R.id.tv_music_play_cur_time) as TextView
        tvMusicPlayTotalTime = findViewById(R.id.tv_music_play_total_time) as TextView
        llMusicPlayVolume = findViewById(R.id.ll_music_play_volume) as LinearLayout
        sbMusicPlayVolume.setOnTouchListener { _, motionEvent ->
            when (motionEvent.action) {
                MotionEvent.ACTION_DOWN -> volumeHandler.removeCallbacks(r)
                MotionEvent.ACTION_UP -> {
                    llMusicPlayVolume.visibility = View.INVISIBLE
                    llMusicPlayVolume.startAnimation(
                        AnimationUtils.loadAnimation(
                            manager.view.context,
                            R.anim.anim_fade_out
                        )
                    )
                }
            }
            false
        }
    }

    private fun refreshPlayerBackground(backgroundRes: Int?) {
        if (backgroundRes == null) {
            // 恢复默认：移除背景 Drawable。
            slidingView.clearHandleContentBackground()
        } else {
            slidingView.setHandleContentBackground(backgroundRes)
        }
    }

    class MusicPlayPagerAdapter(private val pageViews: List<View>) : PagerAdapter() {

        override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
            container.removeView(pageViews[position])
        }

        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            container.addView(pageViews[position])
            return pageViews[position]
        }

        override fun getCount(): Int {
            return pageViews.size
        }

        override fun isViewFromObject(view: View, obj: Any): Boolean {
            return view === obj
        }
    }

    private fun findViewById(id: Int): View {
        return contentView.findViewById(id)
    }

    fun setMusicTimer(timer: MusicTimer) {
        this.musicTimer = timer
    }

    fun open() {
        slidingView.visibility = View.VISIBLE
        slidingView.animateOpen()
    }

    fun close() {
        slidingView.animateClose()
    }

    fun showPlay(flag: Boolean) {
        if (flag) {
            btnMusicPlayPlay.visibility = View.VISIBLE
            btnMusicPlayPause.visibility = View.GONE
            rotateCoverView.pauseRotateAnimation()
        } else {
            btnMusicPlayPlay.visibility = View.GONE
            btnMusicPlayPause.visibility = View.VISIBLE
            rotateCoverView.startRotateAnimation()
        }
    }

    private fun refreshFavorite(favorite: Int) {
        if (favorite == 1) {
            btnMusicPlayFavorite.setImageResource(R.drawable.ic_favorite_checked)
        } else {
            btnMusicPlayFavorite.setImageResource(R.drawable.ic_favorite_unchecked)
        }
        curMusic?.let {
            it.favorite = favorite
            MediaManager.setCurMusic(it)
            saveFavorite(it, favorite)
        }
        MediaManager.updateFavorite(favorite)
    }

    private fun saveFavorite(music: Music, favorite: Int) {
        music.favorite = favorite
        musicDao.update(WhereBuilder.create().addWhereEqualTo(OrmTable.INDEX_ID, music.id), music)
    }

    override fun onProgressChanged(
        seekBar: SeekBar, progress: Int,
        fromUser: Boolean
    ) {
        if (seekBar === sbMusicPlayPlayback) {
            if (!playAuto) {
                seekBarProgress = progress
            }
        } else if (seekBar === sbMusicPlayVolume) {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0)
        }
    }

    override fun onStartTrackingTouch(seekBar: SeekBar) {
        if (seekBar === sbMusicPlayPlayback) {
            playAuto = false
            seeking = true
            MediaManager.setSeeking(true)
        }
    }
    override fun onStopTrackingTouch(seekBar: SeekBar) {
        if (seekBar === sbMusicPlayPlayback) {
            playAuto = true
            MediaManager.seekTo(seekBarProgress)
            seeking = false
            MediaManager.isSeeking = false
            // 拖动前在播放才续播；拖动前是暂停则停在目标位置，不自动起播
            if (!MediaManager.isPlaying) {
                MediaManager.resume()
            }
            refreshSeekProgress(MediaManager.position(), MediaManager.duration())
            musicTimer?.startTimer()
            curMusic?.let { _ ->
                TrackAnalysis.report(scope,
                    EventType.EVENT_TYPE_SEEK_MUSIC_PROGRESS_BAR,
                    mapOf("source" to "player")
                )
            }
            // 拖拽进度成就：松手即算用过一次
            AchHelper.onSeek(manager.view.context)
        } else if (seekBar === sbMusicPlayVolume) {
            val volumeProgress = seekBar.progress
            TrackAnalysis.report(
                scope,
                EventType.EVENT_TYPE_SEEK_VOLUME_PROGRESS_BAR,
                mapOf(
                    "source" to "player",
                    "volume" to volumeProgress,
                    "max_volume" to maxVolume
                )
            )
            // 拖拽音量成就：松手即算用过一次
            AchHelper.onVolume(manager.view.context)
        }
    }

    override fun onDrawerOpened() {
        lrcListView.visibility = View.INVISIBLE
        playModeControl.refreshButtonStatus(btnMusicPlayMode)
        lyricLoader.searchLrc(curMusic)
    }

    override fun onDrawerClosed() {
        lrcListView.visibility = View.VISIBLE
        slidingView.visibility = View.GONE
    }

    /**
     * 刷新播放进度。
     */
    @SuppressLint("DefaultLocale")
    fun refreshSeekProgress(curTime: Int, totalTime: Int) {
        if (seeking) {
            // 拖动中：以用户拖到的位置为准，不回写播放器位置
            sbMusicPlayPlayback.progress = seekBarProgress
            return
        }
        var localCurTime = curTime
        var localTotalTime = totalTime
        localCurTime /= 1000
        localTotalTime /= 1000
        val curMinute = localCurTime / 60
        val curSecond = localCurTime % 60

        val curTimeString = String.format("%02d:%02d", curMinute, curSecond)
        tvMusicPlayCurTime.text = curTimeString

        var rate = 0
        if (localTotalTime != 0) {
            rate = (localCurTime.toFloat() / localTotalTime * 100).toInt()
        }
        sbMusicPlayPlayback.progress = rate

        lyricScroller.notifyTime(curTime.toLong())
    }

    /**
     * 刷新歌曲播放界面。
     */
    @SuppressLint("DefaultLocale")
    fun refreshUI(curTime: Int, totalTime: Int, music: Music) {
        var time = totalTime
        curMusic = music
        refreshFavorite(music.favorite)
        val tempTotalTime = time
        time /= 1000
        val totalMinute = time / 60
        val totalSecond = time % 60
        val totalTimeString = String.format(
            "%02d:%02d", totalMinute,
            totalSecond
        )
        tvMusicPlayTotalTime.text = totalTimeString
        tvSlidingMusicName.text = music.musicName
        tvSlidingArtist.text = music.artist
        refreshSeekProgress(curTime, tempTotalTime)
    }

    //    @SingleClick
    override fun onClick(v: View) {
        when (v.id) {
            // 上一首
            R.id.btn_music_play_prev -> {
                if (curMusic == null) {
                    return
                }
                MediaManager.prev()
            }
            // 播放
            R.id.btn_music_play_play -> {
                if (curMusic == null) {
                    return
                }
                MediaManager.resume()
            }
            // 下一首
            R.id.btn_music_play_next -> {
                if (curMusic == null) {
                    return
                }
                MediaManager.next()
            }
            // 暂停
            R.id.btn_music_play_pause -> MediaManager.pause()
            // 音量
            R.id.btn_music_play_volume -> if (llMusicPlayVolume.isShown) {
                volumeHandler.removeCallbacks(r)
                llMusicPlayVolume.visibility = View.INVISIBLE
                llMusicPlayVolume.startAnimation(
                    AnimationUtils.loadAnimation(
                        manager.view.context,
                        R.anim.anim_fade_out
                    )
                )
            } else {
                TrackAnalysis.report(scope,
                    EventType.EVENT_TYPE_VOLUME_PROGRESS_BAR,
                    mapOf("source" to "player")
                )
                llMusicPlayVolume.visibility = View.VISIBLE
                llMusicPlayVolume.startAnimation(
                    AnimationUtils.loadAnimation(
                        manager.view.context,
                        R.anim.anim_fade_in
                    )
                )
                volumeHandler.postDelayed(r, 3000)
            }
            // 播放模式
            R.id.btn_music_play_mode -> playModeControl.changePlayMode(btnMusicPlayMode)
            // 喜爱
            R.id.btn_music_play_favorite -> {
                if (curMusic == null) {
                    return
                }
                curMusic?.let {
                    if (it.favorite == 0) {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_STAR_MUSIC,
                            mapOf("source" to "player")
                        )
                        refreshFavorite(1)
                    } else {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_UNSTAR_MUSIC,
                            mapOf("source" to "player")
                        )
                        refreshFavorite(0)
                    }
                    AchHelper.onFavoriteChanged(
                        manager.view.context, it.favorite)
                    RxBus.getInstance().post(RefreshFavoriteEvent())
                }
            }
        }
    }



    /**
     * 加载歌词。
     */
    fun loadLyric(music: Music) {
        lyricLoader.searchLrc(music)
    }

    /**
     * 加载转盘封面，自动缩放并裁切为圆形图片。
     */
    fun loadRotateCover(bitmap: Bitmap) {
        rotateCoverView.post {
            val viewW = rotateCoverView.width
            val viewH = rotateCoverView.height
            val targetSize = minOf(viewW, viewH)
            if (targetSize <= 0 || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return@post
            }
            val srcW = bitmap.width.toFloat()
            val srcH = bitmap.height.toFloat()
            val scale = if (srcW > srcH) {
                targetSize / srcH
            } else {
                targetSize / srcW
            }
            var scaledW = (srcW * scale).toInt()
            var scaledH = (srcH * scale).toInt()
            // 兜底：保证缩放后至少不小于 targetSize，避免裁剪越界
            if (scaledW < targetSize) scaledW = targetSize
            if (scaledH < targetSize) scaledH = targetSize
            val scaledBmp = Bitmap.createScaledBitmap(bitmap, scaledW, scaledH, true)
            // 计算裁剪起点，保证 >= 0，且裁剪范围不超出原图
            val cropX = ((scaledW - targetSize) / 2).coerceAtLeast(0)
            val cropY = ((scaledH - targetSize) / 2).coerceAtLeast(0)
            // 再次限制，防止浮点+取整导致越界
            val actualCropW = targetSize.coerceAtMost(scaledW - cropX)
            val actualCropH = targetSize.coerceAtMost(scaledH - cropY)
            val squareBmp = try {
                Bitmap.createBitmap(scaledBmp, cropX, cropY, actualCropW, actualCropH)
            } catch (e: IllegalArgumentException) {
                scaledBmp.recycle()
                return@post
            }
            val circleBitmap = createBitmap(squareBmp.width, squareBmp.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(circleBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.isAntiAlias = true
            val radius = squareBmp.width / 2f
            canvas.drawCircle(radius, radius, radius, paint)
            paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(squareBmp, 0f, 0f, paint)
            if (!squareBmp.isRecycled && squareBmp != bitmap) {
                squareBmp.recycle()
            }
            if (!scaledBmp.isRecycled && scaledBmp != bitmap) {
                scaledBmp.recycle()
            }
            rotateCoverView.setImageBitmap(circleBitmap)
        }
    }

    /**
     * 设置转盘封面的边框。
     */
    private fun setBitmapBorder(canvas: Canvas) {
        val rect = canvas.getClipBounds()
        val paint = Paint()
        // 设置边框颜色
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        // 设置边框宽度
        paint.strokeWidth = 100F
        canvas.drawRect(rect, paint)
    }

    /**
     * 创建默认的转盘封面。
     */
    fun createDefaultCover(): Bitmap {
        val bmp = BitmapFactory.decodeResource(
            manager.view.context.resources,
            R.drawable.cover_rotating_bg
        )
        val width = bmp.width + DensityUtils.DP50
        val height = bmp.height + DensityUtils.DP100
        // 创建一个空的Bitmap(内存区域),宽度等于第一张图片的宽度，高度等于两张图片高度总和
        val bitmap = createBitmap(width, height)
        // 将bitmap放置到绘制区域,并将要拼接的图片绘制到指定内存区域
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.color = Color.WHITE
        canvas.drawRect(Rect(0, 0, width, height), paint)
        canvas.drawBitmap(bmp, DensityUtils.DP50.toFloat(), DensityUtils.DP50.toFloat(), null)
        // 将canvas传递进去并设置其边框
        setBitmapBorder(canvas)
        return bitmap
    }

    /**
     * 删除当前播放歌曲后，播放页（handle + content）恢复默认状态。
     */
    fun resetToDefault() {
        val context = contentView.context
        // ---- handle 区：歌名 / 歌手回占位文案 ----
        tvSlidingMusicName.text = context.getString(R.string.brand)
        tvSlidingArtist.text = context.getString(R.string.slogan)

        // ---- content 区：进度归零 ----
        tvMusicPlayCurTime.text = context.getString(R.string._00_00)
        tvMusicPlayTotalTime.text = context.getString(R.string._00_00)
        btnMusicPlayFavorite.setImageResource(R.drawable.ic_favorite_unchecked)
        sbMusicPlayPlayback.progress = 0
        sbMusicPlayPlayback.secondaryProgress = 0

        // ---- 封面回默认图 ----
        defaultArtwork = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.cover_rotating_bg
        )
        loadRotateCover(defaultArtwork)

        // ---- 按钮回“播放”态 ----
        showPlay(true)

        // ---- 清空歌词 ----
//        try {
//            loadLyric(null)
//        } catch (ignored: Exception) {
//        }
    }
}