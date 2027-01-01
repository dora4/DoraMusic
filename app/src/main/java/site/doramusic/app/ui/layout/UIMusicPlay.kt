/**
 * File: UIMusicPlay.kt
 * 文件：UIMusicPlay.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Main playback and lyrics screen: hosts the ViewPager (cover/lyrics), background refresh, timer, progress bar linkage and drawer expansion.
 * 职责：播放控制与歌词滚动主界面：承载 ViewPager（封面/歌词）、背景刷新、定时器、进度条联动及抽屉展开。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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
import dora.util.LogUtils
import dora.util.RxBus
import dora.widget.DoraIndicatorView
import dora.widget.DoraRotateView
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
 * Music playback control and scrolling lyrics screen.
 * 音乐播放控制、歌词滚动界面。
 *
 * Main playback and lyrics screen: hosts the ViewPager (cover/lyrics), background refresh, timer, progress bar linkage and drawer expansion.
 * 播放控制与歌词滚动主界面：承载 ViewPager（封面/歌词）、背景刷新、定时器、进度条联动及抽屉展开。
 * Main members: handler, curVolume, maxVolume, audioManager, contentView, btnMusicPlayMode, llMusicPlayVolume, sbMusicPlayPlayback.
 * 主要成员：handler、curVolume、maxVolume、audioManager、contentView、btnMusicPlayMode、llMusicPlayVolume、sbMusicPlayPlayback。
 * Key behavior: Manages audio focus and audio output routing.
 * 关键行为：管理音频焦点与音频输出路由。
 */
class UIMusicPlay(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager),
    View.OnClickListener, AppConfig, SeekBar.OnSeekBarChangeListener,
    SlidingDrawer.OnDrawerCloseListener, SlidingDrawer.OnDrawerOpenListener {

    /**
     * Used externally, cannot be private.
     * 外部要用，不能private。
     */
    val handler: Handler

    /**
     * current volume: type Int.
     * 当前音量：类型为 Int。
     */
    private val curVolume: Int

    /**
     * max volume: type Int.
     * 最大音量：类型为 Int。
     */
    private val maxVolume: Int

    /**
     * audio manager: type AudioManager by lazy.
     * 音频管理器：类型为 AudioManager by lazy。
     */
    private val audioManager: AudioManager by lazy {
        manager.view.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    /**
     * content view: initialized to manager.view; type View.
     * 内容视图：初始值为 manager.view；类型为 View。
     */
    private val contentView: View = manager.view

    /**
     * button music play mode: type ImageButton.
     * 按钮歌曲播放模式：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayMode: ImageButton

    /**
     * ll music play volume: type LinearLayout.
     * ll 歌曲播放音量：类型为 LinearLayout。
     */
    private lateinit var llMusicPlayVolume: LinearLayout

    /**
     * sb music play playback: type SeekBar.
     * sb 歌曲播放 playback：类型为 SeekBar。
     */
    private lateinit var sbMusicPlayPlayback: SeekBar

    /**
     * sb music play volume: type SeekBar.
     * sb 歌曲播放音量：类型为 SeekBar。
     */
    private lateinit var sbMusicPlayVolume: SeekBar

    /**
     * tv sliding music name: type TextView.
     * tv sliding 歌曲名称：类型为 TextView。
     */
    private lateinit var tvSlidingMusicName: TextView

    /**
     * tv sliding artist: type TextView.
     * tv sliding 歌手：类型为 TextView。
     */
    private lateinit var tvSlidingArtist: TextView

    /**
     * ll bottom layout: type LinearLayout.
     * ll bottom 布局：类型为 LinearLayout。
     */
    private lateinit var llBottomLayout: LinearLayout

    /**
     * tv music play total time: type TextView.
     * tv 歌曲播放总计 time：类型为 TextView。
     */
    private lateinit var tvMusicPlayTotalTime: TextView

    /**
     * tv music play current time: type TextView.
     * tv 歌曲播放当前 time：类型为 TextView。
     */
    private lateinit var tvMusicPlayCurTime: TextView

    /**
     * button music play previous: type ImageButton.
     * 按钮歌曲播放上一首：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayPrev: ImageButton

    /**
     * button music play next: type ImageButton.
     * 按钮歌曲播放下一首：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayNext: ImageButton

    /**
     * button music play play: type ImageButton.
     * 按钮歌曲播放播放：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayPlay: ImageButton

    /**
     * button music play pause: type ImageButton.
     * 按钮歌曲播放暂停：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayPause: ImageButton

    /**
     * button music play volume: type ImageButton.
     * 按钮歌曲播放音量：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayVolume: ImageButton

    /**
     * button music play favorite: type ImageButton.
     * 按钮歌曲播放收藏：类型为 ImageButton。
     */
    private lateinit var btnMusicPlayFavorite: ImageButton

    /**
     * status bar lyric: type View.
     * 状态栏歌词：类型为 View。
     */
    private lateinit var statusBarLyric: View

    /**
     * sliding view: type SlidingView.
     * sliding 视图：类型为 SlidingView。
     */
    private lateinit var slidingView: SlidingView

    /**
     * current music: initialized to null; type Music?.
     * 当前歌曲：初始值为 null；类型为 Music?。
     */
    private var curMusic: Music? = null

    /**
     * view pager: type ViewPager.
     * 视图分页：类型为 ViewPager。
     */
    private lateinit var viewPager: ViewPager

    /**
     * indicator view: type DoraIndicatorView.
     * indicator 视图：类型为 DoraIndicatorView。
     */
    private lateinit var indicatorView: DoraIndicatorView

    /**
     * cover container: type FrameLayout.
     * 封面 container：类型为 FrameLayout。
     */
    private lateinit var coverContainer: FrameLayout

    /**
     * scene container: type FrameLayout.
     * scene container：类型为 FrameLayout。
     */
    private lateinit var sceneContainer: FrameLayout

    /**
     * lyric container: type FrameLayout.
     * 歌词 container：类型为 FrameLayout。
     */
    private lateinit var lrcContainer: FrameLayout

    /**
     * rotate cover view: type DoraRotateView.
     * rotate 封面视图：类型为 DoraRotateView。
     */
    private lateinit var rotateCoverView: DoraRotateView

    /**
     * lyric empty view: type TextView.
     * 歌词空视图：类型为 TextView。
     */
    private lateinit var lrcEmptyView: TextView

    /**
     * lyric list view: type ListView.
     * 歌词列表视图：类型为 ListView。
     */
    private lateinit var lrcListView: ListView

    /**
     * lyric adapter: type LyricAdapter by lazy.
     * 歌词适配器：类型为 LyricAdapter by lazy。
     */
    private val lyricAdapter: LyricAdapter by lazy {
        LyricAdapter(manager.view.context)
    }

    /**
     * music timer: initialized to null; type MusicTimer?.
     * 歌曲计时器：初始值为 null；类型为 MusicTimer?。
     */
    private var musicTimer: MusicTimer? = null

    /**
     * play auto: initialized to false; type Boolean.
     * 播放自动：初始值为 false；类型为 Boolean。
     */
    private var playAuto: Boolean = false

    /**
     * seek bar progress: initialized to 0; type Int.
     * 跳转进度栏进度：初始值为 0；类型为 Int。
     */
    private var seekBarProgress: Int = 0

    /** While dragging the seek bar: the player position is not written back, avoiding the progress snapping back on release. */
    /** 拖动进度条中：期间不回写播放器位置，避免松手后进度弹回起点。 */
    private var seeking: Boolean = false

    /**
     * music dao: type OrmDao<Music> by lazy.
     * 歌曲 DAO：类型为 OrmDao<Music> by lazy。
     */
    private val musicDao: OrmDao<Music> by lazy {
        DaoFactory.getDao(Music::class.java)
    }

    /**
     * lyric scroller: initialized to LyricScroller(); type LyricScroller.
     * 歌词滚动控制器：初始值为 LyricScroller()；类型为 LyricScroller。
     */
    private val lyricScroller: LyricScroller = LyricScroller()

    /**
     * volume handler: initialized to Handler(); type Handler.
     * 音量处理器：初始值为 Handler()；类型为 Handler。
     */
    private val volumeHandler: Handler = Handler()

    /**
     * lyric loader: type LyricLoader.
     * 歌词加载器：类型为 LyricLoader。
     */
    private val lyricLoader: LyricLoader

    /**
     * play mode control: type PlayModeControl by lazy.
     * 播放模式 control：类型为 PlayModeControl by lazy。
     */
    private val playModeControl: PlayModeControl by lazy {
        PlayModeControl(manager.view.context).also { playModeControlRef = it }
    }

    /**
     * play mode control ref: holds the lazy instance so dispose can release it only when created; initialized to null; type PlayModeControl?.
     * 播放模式控制器引用：保存懒加载实例，仅在已创建时释放；初始值为 null；类型为 PlayModeControl?。
     */
    private var playModeControlRef: PlayModeControl? = null

    /**
     * default artwork: type Bitmap.
     * 默认封面图：类型为 Bitmap。
     */
    private lateinit var defaultArtwork: Bitmap

    /**
     * Holds the current scope.
     * 保存当前的作用域。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    /**
     * is disposed: guards against releasing the page twice; initialized to false; type Boolean.
     * 判断已释放：防止页面被重复释放；初始值为 false；类型为 Boolean。
     */
    private var isDisposed: Boolean = false

    /**
     * is opened: initialized to slidingView.isOpened; type Boolean get().
     * 判断 opened：初始值为 slidingView.isOpened；类型为 Boolean get()。
     */
    val isOpened: Boolean
        get() = slidingView.isOpened

    /**
     * r: initialized to Runnable; type Runnable.
     * r：初始值为 Runnable；类型为 Runnable。
     */
    private var r: Runnable = Runnable {
        llMusicPlayVolume.visibility = View.INVISIBLE
        llMusicPlayVolume.startAnimation(
            AnimationUtils.loadAnimation(
                this.manager.view.context,
                R.anim.anim_fade_out
            )
        )
    }

    /**
     * disposable: initialized to null; type CompositeDisposable?.
     * disposable：初始值为 null；类型为 CompositeDisposable?。
     */
    private var disposable: CompositeDisposable? = null

    /**
     * Adds disposable.
     * 添加disposable。
     * @param d parameter of type Disposable
     * @param d 类型为 Disposable 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addDisposable(d: Disposable) {
        if (disposable == null) {
            disposable = CompositeDisposable()
        }
        disposable!!.add(d)
    }

    /**
     * Releases every resource held by the player page.
     * 释放播放页持有的全部资源。
     * Unsubscribes RxBus, removes handler callbacks, cancels the coroutine scope, detaches lyric callbacks and clears animations.
     * 取消 RxBus 订阅、移除 Handler 回调、取消协程作用域、解绑歌词回调并清理动画。
     * Idempotent: repeated calls are ignored.
     * 幂等：重复调用会被忽略。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun dispose() {
        // Guard against a second release from another lifecycle path
        // 防止来自另一条生命周期路径的重复释放
        if (isDisposed) {
            return
        }
        isDisposed = true
        // Release RxBus subscriptions registered in init
        // 释放 init 中注册的 RxBus 订阅
        disposable?.dispose()
        disposable = null
        // Remove pending progress refreshes and the volume panel auto-hide callback
        // 移除待执行的进度刷新与音量面板自动隐藏回调
        handler.removeCallbacksAndMessages(null)
        volumeHandler.removeCallbacksAndMessages(null)
        // Cancel in-flight tracking requests owned by this page
        // 取消该页面持有的在途埋点请求
        scope.cancel()
        // Detach lyrics callbacks so the detached views are no longer referenced
        // 解绑歌词回调，不再引用已分离的视图
        lyricScroller.release()
        // Clear the pager listener to break the reference to the indicator callback
        // 清理分页监听，断开对指示器回调的引用
        viewPager.clearOnPageChangeListeners()
        // Stop fade animations so animators do not keep touching detached views
        // 停止淡入淡出动画，避免动画器继续操作已分离的视图
        llMusicPlayVolume.clearAnimation()
        // Release the play mode helper only if it was actually created
        // 仅在播放模式辅助类已创建时才释放
        playModeControlRef?.dispose()
        playModeControlRef = null
    }

    /**
     * lyric listener: initialized to object : LyricScroller.LyricListener.
     * 歌词监听器：初始值为 object : LyricScroller.LyricListener。
     */
    private val lyricListener = object : LyricScroller.LyricListener {

        /**
         * Callback for lyric loaded.
         * 歌词 loaded的回调。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param lyricLines lyric lines collection
         * @param lyricLines 歌词 lines集合
         * @param index index of the item
         * @param index 条目在列表中的索引
         * @return the resulting fun
         * @return 返回函数
         */
        override fun onLyricLoaded(lyricLines: MutableList<LyricLine>, index: Int) {
            lyricAdapter.setLyricContent(lyricLines)
            lyricAdapter.setCurrentLyricSentenceIndex(index)
            lyricAdapter.notifyDataSetChanged()
        }

        /**
         * Callback for lyric sentence changed.
         * 歌词歌词句变化的回调。
         * Notes:
         * 说明：
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param indexOfCurSentence index of the currently playing sentence
         * @param indexOfCurSentence 当前播放歌词句的索引
         * @return the resulting fun
         * @return 返回函数
         */
        override fun onLyricSentenceChanged(indexOfCurSentence: Int) {
            lyricAdapter.setCurrentLyricSentenceIndex(indexOfCurSentence)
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
                updateSeekProgress(
                    MediaManager.position(),
                    MediaManager.duration()
                )
            }
        }
        lyricLoader = DoraLyricLoader(lyricScroller, lyricListener)
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(RefreshFavoriteEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    refreshFavoriteStatus(curMusic?.favorite ?: 0)
                })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(PlayerBackgroundChangedEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    refreshPlayerBackgroundTheme(it.backgroundRes)
                })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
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

    /**
     * Updates bottom bar color.
     * 更新bottom 栏颜色。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     */
    fun updateBottomBarColor() {
        val prefsManager = PrefsManager(contentView.context)
        if (prefsManager.getSkinType() == 0) {
            llBottomLayout.setBackgroundColor(prefsManager.getSkinColor())
        } else {
            llBottomLayout.setBackgroundColor(SkinManager.getLoader().getColor(COLOR_THEME))
        }
    }

    /**
     * Initializes views.
     * 初始化views。
     */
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
        // Cover
        // 封面
        coverContainer = FrameLayout(context)
        coverContainer.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        // Lyrics
        // 歌词
//        lrcContainer = FrameLayout(context)
//        lrcContainer.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
//            ViewGroup.LayoutParams.MATCH_PARENT)

        // Scene
        // 场景
        sceneContainer = FrameLayout(context)
        sceneContainer.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val margin = context.resources.getDimension(R.dimen.player_cover_horizontal_margin).toInt()
        // Uses the current Activity window's short side, avoiding the turntable doubling in size when the global Display swaps width/height after backgrounding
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
        // Set the player background (goes through the new PlayerBgManager, automatically compatible with legacy users)
        // 设置播放器背景（走新的PlayerBgManager，自动兼容老用户）
        val selectedBgId = PlayerBgManager.getSelectedBackgroundId(context)
        val selectedBg = PlayerBgManager.findBackgroundById(selectedBgId)
        selectedBg?.imageRes?.let { resId ->
            slidingView.setContentViewBackground(resId)
        } ?: run {
            // Selecting default clears the background
            // 选中是default，清空背景
            slidingView.clearContentViewBackground()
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
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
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

    /**
     * Refreshes player background.
     * 刷新播放器背景。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param backgroundRes background resource collection
     * @param backgroundRes 背景 res集合
     * @return the resulting fun
     * @return 返回函数
     */
    private fun refreshPlayerBackgroundTheme(backgroundRes: Int?) {
        if (backgroundRes == null) {
            // Restore defaults: remove the background Drawable.
            // 恢复默认：移除背景 Drawable。
            slidingView.clearContentViewBackground()
        } else {
            slidingView.setContentViewBackground(backgroundRes)
        }
    }

    /**
     * MusicPlayPagerAdapter — List adapter.
     * MusicPlayPagerAdapter — 列表适配器。
     * Main playback and lyrics screen: hosts the ViewPager (cover/lyrics), background refresh, timer, progress bar linkage and drawer expansion.
     * 播放控制与歌词滚动主界面：承载 ViewPager（封面/歌词）、背景刷新、定时器、进度条联动及抽屉展开。
     * Main members: pageViews, destroyItem, instantiateItem, getCount, isViewFromObject.
     * 主要成员：pageViews、destroyItem、instantiateItem、getCount、isViewFromObject。
     */
    class MusicPlayPagerAdapter(private val pageViews: List<View>) : PagerAdapter() {

        /**
         * Destroys item.
         * 销毁条目。
         * @param container container (ViewGroup)
         * @param container container 参数（类型 ViewGroup）
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @param object object (Any)
         * @param object object 参数（类型 Any）
         * @return the resulting fun
         * @return 返回函数
         */
        override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
            container.removeView(pageViews[position])
        }

        /**
         * Handles instantiate item.
         * 处理instantiate 条目。
         * @param container container (ViewGroup)
         * @param container container 参数（类型 ViewGroup）
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @return the resulting any
         * @return 返回any
         */
        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            container.addView(pageViews[position])
            return pageViews[position]
        }

        /**
         * Returns count.
         * 返回数量。
         * @return the resulting int
         * @return 返回int
         */
        override fun getCount(): Int {
            return pageViews.size
        }

        /**
         * Checks whether view from object.
         * 判断是否视图从 object。
         * @param view the target View
         * @param view 目标视图
         * @param obj obj (Any)
         * @param obj obj 参数（类型 Any）
         * @return true when view from object holds
         * @return 当视图从 object成立时为 true
         */
        override fun isViewFromObject(view: View, obj: Any): Boolean {
            return view === obj
        }
    }

    /**
     * Finds view by ID.
     * 查找视图按 ID。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @return the resulting view
     * @return 返回视图
     */
    private fun findViewById(id: Int): View {
        return contentView.findViewById(id)
    }

    /**
     * Sets music timer.
     * 设置歌曲计时器。
     * @param timer timer (MusicTimer)
     * @param timer 计时器（MusicTimer）
     */
    fun setMusicPlaybackTimer(timer: MusicTimer) {
        this.musicTimer = timer
    }

    /**
     * Opens the target.
     * 打开目标。
     */
    fun open() {
        slidingView.visibility = View.VISIBLE
        slidingView.animateOpen()
    }

    /**
     * Closes the current target.
     * 关闭当前目标。
     */
    fun close() {
        slidingView.animateClose()
    }

    /**
     * Shows play.
     * 显示播放。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun updatePlayPauseButton(flag: Boolean) {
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

    /**
     * Refreshes favorite.
     * 刷新收藏。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param favorite favorite (Int)
     * @param favorite 收藏（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun refreshFavoriteStatus(favorite: Int) {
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

    /**
     * Saves favorite.
     * 保存收藏。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @param favorite favorite (Int)
     * @param favorite 收藏（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun saveFavorite(music: Music, favorite: Int) {
        music.favorite = favorite
        musicDao.update(WhereBuilder.create().addWhereEqualTo(OrmTable.INDEX_ID, music.id), music)
    }

    /**
     * Callback for progress changed.
     * 进度变化的回调。
     * Notes:
     * 说明：
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param seekBar seek bar (SeekBar)
     * @param seekBar 跳转进度栏（SeekBar）
     * @param progress target progress value
     * @param progress 目标进度值
     * @param fromUser from user (Boolean)
     * @param fromUser 从用户（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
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

    /**
     * Callback for start tracking touch.
     * 启动 tracking 触摸的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param seekBar seek bar (SeekBar)
     * @param seekBar 跳转进度栏（SeekBar）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onStartTrackingTouch(seekBar: SeekBar) {
        if (seekBar === sbMusicPlayPlayback) {
            playAuto = false
            seeking = true
            MediaManager.setSeeking(true)
        }
    }
    /**
     * Callback for stop tracking touch.
     * 停止 tracking 触摸的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param seekBar seek bar (SeekBar)
     * @param seekBar 跳转进度栏（SeekBar）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onStopTrackingTouch(seekBar: SeekBar) {
        if (seekBar === sbMusicPlayPlayback) {
            playAuto = true
            MediaManager.seekTo(seekBarProgress)
            seeking = false
            MediaManager.isSeeking = false
            // Resume only if playing before the drag; if paused, stay at the target position without auto-playing
            // 拖动前在播放才续播；拖动前是暂停则停在目标位置，不自动起播
            if (!MediaManager.isPlaying) {
                MediaManager.resume()
            }
            updateSeekProgress(MediaManager.position(), MediaManager.duration())
            musicTimer?.startTimer()
            curMusic?.let { _ ->
                TrackAnalysis.report(scope,
                    EventType.EVENT_TYPE_SEEK_MUSIC_PROGRESS_BAR,
                    mapOf("source" to "player")
                )
            }
            // Progress drag achievement: releasing counts as one use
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
            // Volume drag achievement: releasing counts as one use
            // 拖拽音量成就：松手即算用过一次
            AchHelper.onVolume(manager.view.context)
        }
    }

    /**
     * Callback for drawer opened.
     * 抽屉 opened的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDrawerOpened() {
        lrcListView.visibility = View.INVISIBLE
        playModeControl.refreshButtonEnabledStatus(btnMusicPlayMode)
        lyricLoader.searchLrc(curMusic)
    }

    /**
     * Callback for drawer closed.
     * 抽屉 closed的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDrawerClosed() {
        lrcListView.visibility = View.VISIBLE
        slidingView.visibility = View.GONE
    }

    /**
     * Refresh playback progress.
     * 刷新播放进度。
     */
    @SuppressLint("DefaultLocale")
    fun updateSeekProgress(curTime: Int, totalTime: Int) {
        if (seeking) {
            // While dragging: the user's dragged position wins; the player position is not written back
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
     * Refresh the song player screen.
     * 刷新歌曲播放界面。
     */
    @SuppressLint("DefaultLocale")
    fun refreshNowPlayingInfo(curTime: Int, totalTime: Int, music: Music) {
        var time = totalTime
        curMusic = music
        refreshFavoriteStatus(music.favorite)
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
        updateSeekProgress(curTime, tempTotalTime)
    }

    /**
     * Callback for click.
     * 点击的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 7 conditional paths for the different states.
     * - 根据状态分为 7 个条件分支。
     * @param v parameter of type View
     * @param v 类型为 View 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    //    @SingleClick
    override fun onClick(v: View) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (v.id) {
            // Previous song
            // 上一首
            R.id.btn_music_play_prev -> {
                if (curMusic == null) {
                    return
                }
                MediaManager.prev()
            }
            // Play
            // 播放
            R.id.btn_music_play_play -> {
                if (curMusic == null) {
                    return
                }
                MediaManager.resume()
            }
            // Next song
            // 下一首
            R.id.btn_music_play_next -> {
                if (curMusic == null) {
                    return
                }
                MediaManager.next()
            }
            // Pause
            // 暂停
            R.id.btn_music_play_pause -> MediaManager.pause()
            // Volume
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
            // Play mode
            // 播放模式
            R.id.btn_music_play_mode -> playModeControl.cyclePlayMode(btnMusicPlayMode)
            // Favorite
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
                        refreshFavoriteStatus(1)
                    } else {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_UNSTAR_MUSIC,
                            mapOf("source" to "player")
                        )
                        refreshFavoriteStatus(0)
                    }
                    AchHelper.onFavoriteChanged(
                        manager.view.context, it.favorite)
                    RxBus.getInstance().post(RefreshFavoriteEvent())
                }
            }
        }
    }

    /**
     * Load lyrics.
     * 加载歌词。
     *
     * @param music the target Music entity
     * @param music 目标歌曲实体
     */
    fun loadSongLyric(music: Music) {
        lyricLoader.searchLrc(music)
    }

    /**
     * Load the turntable cover, auto-scale and crop it into a circular image.
     * 加载转盘封面，自动缩放并裁切为圆形图片。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param bitmap image content
     * @param bitmap 图片内容
     */
    fun loadRotatingCoverImage(bitmap: Bitmap) {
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
            // Fallback: ensure the scaled size is at least targetSize, avoiding out-of-range cropping
            // 兜底：保证缩放后至少不小于 targetSize，避免裁剪越界
            if (scaledW < targetSize) scaledW = targetSize
            if (scaledH < targetSize) scaledH = targetSize
            val scaledBmp = Bitmap.createScaledBitmap(bitmap, scaledW, scaledH, true)
            // Computes the crop origin, keeping it >= 0 and the crop within the original image
            // 计算裁剪起点，保证 >= 0，且裁剪范围不超出原图
            val cropX = ((scaledW - targetSize) / 2).coerceAtLeast(0)
            val cropY = ((scaledH - targetSize) / 2).coerceAtLeast(0)
            // Clamp again to prevent out-of-range values from floating point rounding
            // 再次限制，防止浮点+取整导致越界
            val actualCropW = targetSize.coerceAtMost(scaledW - cropX)
            val actualCropH = targetSize.coerceAtMost(scaledH - cropY)
            val squareBmp = try {
                Bitmap.createBitmap(scaledBmp, cropX, cropY, actualCropW, actualCropH)
            } catch (e: IllegalArgumentException) {
                // Crop rectangle out of bounds because of an unexpected bitmap size: recycle and keep the old cover
                // 因位图尺寸异常导致裁剪区域越界：回收位图并保留旧封面
                LogUtils.w("UIMusicPlay", "crop cover bitmap failed, width=${scaledBmp.width}, height=${scaledBmp.height}", e)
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
     * Set the border of the turntable cover.
     * 设置转盘封面的边框。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param canvas canvas collection
     * @param canvas canvas集合
     * @return the resulting fun
     * @return 返回函数
     */
    private fun setImageBitmapBorder(canvas: Canvas) {
        val rect = canvas.getClipBounds()
        val paint = Paint()
        // Set the border color
        // 设置边框颜色
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        // Set the border width
        // 设置边框宽度
        paint.strokeWidth = 100F
        canvas.drawRect(rect, paint)
    }

    /**
     * Creates the default turntable cover.
     * 创建默认的转盘封面。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting bitmap
     * @return 返回Bitmap
     */
    fun createDefaultAlbumArt(): Bitmap {
        val bmp = BitmapFactory.decodeResource(
            manager.view.context.resources,
            R.drawable.cover_rotating_bg
        )
        val width = bmp.width + DensityUtils.DP50
        val height = bmp.height + DensityUtils.DP100
        // Creates an empty Bitmap region whose width equals the first image's width and height equals the sum of both heights
        // 创建一个空的Bitmap(内存区域),宽度等于第一张图片的宽度，高度等于两张图片高度总和
        val bitmap = createBitmap(width, height)
        // Places the bitmap into the drawing area and draws the images to concatenate into the given memory region
        // 将bitmap放置到绘制区域,并将要拼接的图片绘制到指定内存区域
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.color = Color.WHITE
        canvas.drawRect(Rect(0, 0, width, height), paint)
        canvas.drawBitmap(bmp, DensityUtils.DP50.toFloat(), DensityUtils.DP50.toFloat(), null)
        // Passes the canvas in and draws its border
        // 将canvas传递进去并设置其边框
        setImageBitmapBorder(canvas)
        return bitmap
    }

    /**
     * After deleting the currently playing song, the player page (handle + content) resets to the default state.
     * 删除当前播放歌曲后，播放页（handle + content）恢复默认状态。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     */
    fun resetToDefault() {
        val context = contentView.context
        // ---- handle area: title / artist back to placeholder ----
        // ---- handle 区：歌名 / 歌手回占位文案 ----
        tvSlidingMusicName.text = context.getString(R.string.brand)
        tvSlidingArtist.text = context.getString(R.string.slogan)

        // ---- content area: reset progress to zero ----
        // ---- content 区：进度归零 ----
        tvMusicPlayCurTime.text = context.getString(R.string._00_00)
        tvMusicPlayTotalTime.text = context.getString(R.string._00_00)
        btnMusicPlayFavorite.setImageResource(R.drawable.ic_favorite_unchecked)
        sbMusicPlayPlayback.progress = 0
        sbMusicPlayPlayback.secondaryProgress = 0

        // ---- cover back to the default image ----
        // ---- 封面回默认图 ----
        defaultArtwork = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.cover_rotating_bg
        )
        loadRotatingCoverImage(defaultArtwork)

        // ---- button back to the "play" state ----
        // ---- 按钮回“播放”态 ----
        updatePlayPauseButton(true)

        // ---- clear lyrics ----
        // ---- 清空歌词 ----
//        try {
//            loadSongLyric(null)
//        } catch (ignored: Exception) {
//        }
    }
}