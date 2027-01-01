/**
 * File: UIBottomBar.kt
 * 文件：UIBottomBar.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Bottom playback bar: shows the current track, cover, play/pause and progress, refreshes bar colors and reacts to taps and queue count changes.
 * 职责：底部播放控制条：展示当前曲目、封面、播放/暂停与进度，刷新进度条颜色、处理点击与播放队列数量变化。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.layout

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import dora.db.builder.QueryBuilder
import dora.db.dao.DaoFactory
import dora.firebase.SpmUtils
import dora.skin.SkinManager
import dora.util.LogUtils
import dora.util.RxBus
import site.doramusic.app.util.PadUtils
import dora.util.TextUtils
import dora.widget.DoraMarqueeTextView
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
import site.doramusic.app.event.PlaylistChangedEvent
import site.doramusic.app.event.UnplayableSongsChangedEvent
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.PlayModeControl
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.ui.UIFactory
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.adapter.PlaylistItemAdapter
import site.doramusic.app.util.MusicUtils
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.util.ThemeSelector
import java.util.Locale

/**
 * Bottom control bar.
 * 底部控制条。
 *
 * Bottom playback bar: shows the current track, cover, play/pause and progress, refreshes bar colors and reacts to taps and queue count changes.
 * 底部播放控制条：展示当前曲目、封面、播放/暂停与进度，刷新进度条颜色、处理点击与播放队列数量变化。
 * Main members: handler, contentView, tvHomeBottomMusicName, tvHomeBottomArtist, tvHomeBottomPosition, tvHomeBottomDuration, btnHomeBottomPlay, btnHomeBottomPause.
 * 主要成员：handler、contentView、tvHomeBottomMusicName、tvHomeBottomArtist、tvHomeBottomPosition、tvHomeBottomDuration、btnHomeBottomPlay、btnHomeBottomPause。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Guards shared state for multi-threaded access; Updates views or list rendering.
 * 关键行为：通过协程/调度器执行，避免占用主线程；保护多线程访问下的共享状态；更新视图或列表渲染。
 */
class UIBottomBar(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager),
    View.OnClickListener, AppConfig {

    /** Used externally, cannot be private. */
    /** 外部要用，不能 private。 */
    var handler: Handler

    /**
     * content view: initialized to manager.view; type View.
     * 内容视图：初始值为 manager.view；类型为 View。
     */
    private val contentView: View = manager.view

    /**
     * tv home bottom music name: type DoraMarqueeTextView.
     * tv home bottom 歌曲名称：类型为 DoraMarqueeTextView。
     */
    private lateinit var tvHomeBottomMusicName: DoraMarqueeTextView

    /**
     * tv home bottom artist: type DoraMarqueeTextView.
     * tv home bottom 歌手：类型为 DoraMarqueeTextView。
     */
    private lateinit var tvHomeBottomArtist: DoraMarqueeTextView

    /**
     * tv home bottom position: type TextView.
     * tv home bottom 位置：类型为 TextView。
     */
    private lateinit var tvHomeBottomPosition: TextView

    /**
     * tv home bottom duration: type TextView.
     * tv home bottom 时长：类型为 TextView。
     */
    private lateinit var tvHomeBottomDuration: TextView

    /**
     * button home bottom play: type ImageButton.
     * 按钮 home bottom 播放：类型为 ImageButton。
     */
    private lateinit var btnHomeBottomPlay: ImageButton

    /**
     * button home bottom pause: type ImageButton.
     * 按钮 home bottom 暂停：类型为 ImageButton。
     */
    private lateinit var btnHomeBottomPause: ImageButton

    /**
     * button home bottom next: type ImageButton.
     * 按钮 home bottom 下一首：类型为 ImageButton。
     */
    private lateinit var btnHomeBottomNext: ImageButton

    /**
     * button home bottom menu: type ImageButton.
     * 按钮 home bottom menu：类型为 ImageButton。
     */
    private lateinit var btnHomeBottomMenu: ImageButton

    /**
     * iv home bottom album: type ImageView.
     * iv home bottom 专辑：类型为 ImageView。
     */
    private lateinit var ivHomeBottomAlbum: ImageView

    /**
     * playback progress: type ProgressBar.
     * playback 进度：类型为 ProgressBar。
     */
    private lateinit var playbackProgress: ProgressBar

    /**
     * default album icon: type Bitmap.
     * 默认专辑 icon：类型为 Bitmap。
     */
    private lateinit var defaultAlbumIcon: Bitmap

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
     * bottom sheet dialog: volatile flag visible across threads; initialized to null; type BottomSheetDialog?.
     * bottom sheet 对话框：跨线程可见的 volatile 标志；初始值为 null；类型为 BottomSheetDialog?。
     */
    // No global adapter any more; the dialog is created fresh each time
    // 不再使用全局adapter，弹窗每次新建
    @Volatile
    private var bottomSheetDialog: BottomSheetDialog? = null

    /**
     * disposable: used by add, dispose; initialized to null; type CompositeDisposable?.
     * disposable：被 add、dispose 使用；初始值为 null；类型为 CompositeDisposable?。
     */
    private var disposable: CompositeDisposable? = null

    /**
     * Holds the current scope.
     * 保存当前的作用域。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    /**
     * is disposed: guards against releasing the bar twice; initialized to false; type Boolean.
     * 判断已释放：防止控制条被重复释放；初始值为 false；类型为 Boolean。
     */
    private var isDisposed: Boolean = false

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
     * Releases every resource held by the bottom control bar.
     * 释放底部控制条持有的全部资源。
     * Unsubscribes RxBus, removes progress messages, cancels the coroutine scope and closes the playlist sheet.
     * 取消 RxBus 订阅、移除进度消息、取消协程作用域并关闭播放列表弹窗。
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
        // Drop pending progress messages so no update touches detached views
        // 清空待处理的进度消息，避免更新已分离的视图
        handler.removeCallbacksAndMessages(null)
        // Cancel in-flight tracking requests owned by this bar
        // 取消该控制条持有的在途埋点请求
        scope.cancel()
        // Dismiss and detach the playlist sheet so its window and adapter are released
        // 关闭并解绑播放列表弹窗，释放其窗口与适配器
        runCatching { bottomSheetDialog?.dismiss() }.onFailure {
            // Dismissing an already detached dialog throws; the references are cleared right after
            // 弹窗已分离时 dismiss 会抛异常，随后马上清空引用
            LogUtils.w("UIBottomBar", "dismiss play list sheet failed", it)
        }
        bottomSheetDialog = null
        sheetAdapter = null
        // Release the play mode helper only if it was actually created
        // 仅在播放模式辅助类已创建时才释放
        playModeControlRef?.dispose()
        playModeControlRef = null
    }

    init {
        initViews()
        handler = Handler(Looper.getMainLooper()) { msg ->
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (msg.what) {
                0x100 -> {
                    try {
                        updateSeekProgress(
                            MediaManager.position(),
                            MediaManager.duration(), MediaManager.pendingProgress())
                    } catch (e: IllegalStateException) {
                        // The page can be detached while a queued tick is delivered; skip this tick and wait for the next one
                        // 页面可能在排队消息到达时已分离；跳过本次刷新，等待下一次刷新
                        LogUtils.w("UIBottomBar", "update seek progress failed, view state changed", e)
                    }
                }
            }
            false
        }
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(PlaylistChangedEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    refreshBottomSheetPlaylistContent()
                    if (MediaManager.playlist.isEmpty() || MediaManager.curMusic == null) {
                        resetToDefault()
                    }
                })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(UnplayableSongsChangedEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    sheetAdapter?.notifyDataSetChanged()
                })
    }

    /**
     * Sets secondary progress.
     * 设置secondary 进度。
     * @param progress target progress value
     * @param progress 目标进度值
     */
    fun setSecondaryProgressValue(progress: Int) {
        playbackProgress.secondaryProgress = progress
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     */
    fun initData() {
        val spManager = PrefsManager(manager.view.context)
        val coldLaunchAutoPlay = spManager.isColdLaunchAutoPlay()
        loadCurMusic(coldLaunchAutoPlay)
    }

    /**
     * Loads current music.
     * 加载当前歌曲。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param autoPlay auto play (Boolean)
     * @param autoPlay 自动播放（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadCurMusic(autoPlay: Boolean) {
        val music = DaoFactory.getDao(Music::class.java).selectOne(
            QueryBuilder.create()
                .orderBy("-${Music.COLUMN_LAST_PLAY_TIME}"))
        if (music != null) {
            MediaManager.refreshPlaylist(arrayListOf(music))
            tvHomeBottomMusicName.text = music.musicName
            tvHomeBottomArtist.text = music.artist
            MediaManager.loadCurMusic(music)
            try {
                val bitmap = MusicUtils.getCachedArtwork(contentView.context, music.albumId.toLong(),
                    defaultAlbumIcon)
                ivHomeBottomAlbum.background = bitmap.toDrawable(
                    contentView.context
                        .resources
                )
            } catch (e: UnsupportedOperationException) {
                // Some devices reject albumart content URIs; keep the default cover and log the cause
                // 部分设备不支持 albumart content URI：继续使用默认封面并记录原因
                ivHomeBottomAlbum.background = defaultAlbumIcon.toDrawable(
                    contentView.context
                        .resources
                )
                LogUtils.w("UIBottomBar", "load album artwork failed: albumId=${music.albumId}", e)
            }
            refreshNowPlayingInfo(0, music.duration, music)
            if (autoPlay) {
                MediaManager.playById(music.songId)
            }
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
     * Updates progress color.
     * 更新进度颜色。
     */
    fun updateProgressColor() {
        playbackProgress.progressTintList =
            ColorStateList.valueOf(ThemeSelector.getThemeColor(contentView.context))
    }

    /**
     * Initializes views.
     * 初始化views。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initViews() {
        tvHomeBottomMusicName = findViewById(R.id.tv_home_bottom_music_name) as DoraMarqueeTextView
        tvHomeBottomArtist = findViewById(R.id.tv_home_bottom_artist) as DoraMarqueeTextView
        tvHomeBottomPosition = findViewById(R.id.tv_home_bottom_position) as TextView
        tvHomeBottomDuration = findViewById(R.id.tv_home_bottom_duration) as TextView
        btnHomeBottomPlay = findViewById(R.id.btn_home_bottom_play) as ImageButton
        btnHomeBottomPause = findViewById(R.id.btn_home_bottom_pause) as ImageButton
        btnHomeBottomNext = findViewById(R.id.btn_home_bottom_next) as ImageButton
        btnHomeBottomMenu = findViewById(R.id.btn_home_bottom_menu) as ImageButton

        btnHomeBottomPlay.setOnClickListener(this)
        btnHomeBottomPause.setOnClickListener(this)
        btnHomeBottomNext.setOnClickListener(this)
        btnHomeBottomMenu.setOnClickListener(this)

        playbackProgress = findViewById(R.id.sb_home_bottom_playback) as ProgressBar
        updateProgressColor()
        defaultAlbumIcon = BitmapFactory.decodeResource(
            manager.view.context.resources, R.drawable.bottom_bar_cover_bg)

        ivHomeBottomAlbum = findViewById(R.id.iv_home_bottom_album) as ImageView
        ivHomeBottomAlbum.setOnClickListener {
            drawer.showDrawer()
        }
    }

    /**
     * Refreshes seek progress.
     * 刷新跳转进度进度。
     * @param curTime current time (Int)
     * @param curTime 当前 time（Int）
     * @param totalTime total time (Int)
     * @param totalTime 总计 time（Int）
     * @param pendingProgress pending progress (Int)
     * @param pendingProgress 待处理进度（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateSeekProgress(curTime: Int, totalTime: Int, pendingProgress: Int) {
        var curTime = curTime
        var totalTime = totalTime

        curTime /= 1000
        totalTime /= 1000
        val curMinute = curTime / 60
        val curSecond = curTime % 60

        val curTimeString = String.format("%02d:%02d", curMinute, curSecond)
        tvHomeBottomPosition.text = curTimeString

        var rate = 0
        if (totalTime != 0) {
            rate = (curTime.toFloat() / totalTime * 100).toInt()
        }
        playbackProgress.progress = rate
        playbackProgress.secondaryProgress = pendingProgress
    }

    /**
     * Refreshes UI.
     * 刷新界面。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param curTime current time (Int)
     * @param curTime 当前 time（Int）
     * @param totalTime total time (Int)
     * @param totalTime 总计 time（Int）
     * @param music the target Music entity
     * @param music 目标歌曲实体
     */
    fun refreshNowPlayingInfo(curTime: Int, totalTime: Int, music: Music?) {
        if (music == null) return
        var tempTotalTime = totalTime
        tempTotalTime /= 1000
        val totalMinute = tempTotalTime / 60
        val totalSecond = tempTotalTime % 60
        val totalTimeString = String.format(
            Locale.getDefault(), "%02d:%02d", totalMinute,
            totalSecond)
        tvHomeBottomDuration.text = totalTimeString
        if (TextUtils.isNotEqualTo(tvHomeBottomMusicName.text.toString(), music.musicName)) {
            tvHomeBottomMusicName.text = music.musicName
        }
        if (TextUtils.isNotEqualTo(tvHomeBottomArtist.text.toString(), music.artist)) {
            tvHomeBottomArtist.text = music.artist
        }
        if (music.albumId != -1) {
            try {
                val bitmap = MusicUtils.getCachedArtwork(manager.view.context, music.albumId.toLong(),
                    defaultAlbumIcon)
                if (bitmap != null) {
                    ivHomeBottomAlbum.setBackgroundDrawable(
                        bitmap.toDrawable(
                            manager.view.context
                                .resources
                        ))
                }
                MediaManager.updateNotification(bitmap, music.musicName, music.artist)
            } catch (e: UnsupportedOperationException) {
                // Fall back to the default artwork in the notification and keep the playback flow running
                // 通知栏回退使用默认封面，播放流程继续运行
                MediaManager.updateNotification(defaultAlbumIcon, music.musicName, music.artist)
                LogUtils.w("UIBottomBar", "update notification artwork failed: albumId=${music.albumId}", e)
            }
        } else {
            defaultAlbumIcon.let {
                MediaManager.updateNotification(it, music.musicName, music.artist)
            }
        }
        updateSeekProgress(curTime, tempTotalTime, MediaManager.pendingProgress())
    }

    /**
     * After deleting the current song, the bottom control bar resets to the default (nothing playing) state.
     * 删除当前歌曲后，底部控制条恢复默认（无播放）状态。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun resetToDefault() {
        tvHomeBottomMusicName.text = contentView.context.getString(R.string.brand)
        tvHomeBottomArtist.text = contentView.context.getString(R.string.slogan)
        tvHomeBottomPosition.text = contentView.context.getString(R.string._00_00)
        tvHomeBottomDuration.text = contentView.context.getString(R.string._00_00)
        playbackProgress.progress = 0
        playbackProgress.secondaryProgress = 0
        ivHomeBottomAlbum.background = defaultAlbumIcon.toDrawable(
            contentView.context.resources
        )
        updatePlayPauseButton(true)
        try {
            MediaManager.cancelNotification()
        } catch (e: Exception) {
            // Reset still succeeds without the notification service; log why cancellation failed
            // 通知取消失败不影响重置界面，仅记录原因
            LogUtils.w("UIBottomBar", "cancel notification while resetting failed", e)
        }
    }

    /**
     * Shows play.
     * 显示播放。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun updatePlayPauseButton(flag: Boolean) {
//        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        if (flag) {
            // Very high frequency features are no longer counted
            // 极高频功能不再纳入统计
//            TrackAnalysis.report(scope, EventType.EVENT_TYPE_PLAY_MUSIC)
            // SpmUtils.selectContent(manager.view.context, "Pause music")
            // SpmUtils.selectContent(manager.view.context, "暂停音乐")
            btnHomeBottomPlay.visibility = View.VISIBLE
            btnHomeBottomPause.visibility = View.GONE
        } else {
            // Very high frequency features are no longer counted
            // 极高频功能不再纳入统计
//            TrackAnalysis.report(scope, EventType.EVENT_TYPE_PAUSE_MUSIC)
            // SpmUtils.selectContent(manager.view.context, "Play music")
            // SpmUtils.selectContent(manager.view.context, "播放音乐")
            btnHomeBottomPlay.visibility = View.GONE
            btnHomeBottomPause.visibility = View.VISIBLE
        }
    }

    /**
     * Callback for click.
     * 点击的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param v parameter of type View
     * @param v 类型为 View 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onClick(v: View) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (v.id) {
            R.id.btn_home_bottom_play -> MediaManager.resume()
            R.id.btn_home_bottom_pause -> MediaManager.pause()
            R.id.btn_home_bottom_next -> MediaManager.next()
            R.id.btn_home_bottom_menu -> showBottomSheetDialogView(manager.view.context)
        }
    }

    /**
     * Refresh the song count in the quick playlist header.
     * 刷新快捷播放列表头部的歌曲数量。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param tvPlaylistCount tv playlist count (TextView)
     * @param tvPlaylistCount tv 播放队列数量（TextView）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updatePlaylistCount(tvPlaylistCount: TextView) {
        tvPlaylistCount.text =
            "(${String.format(
                ContextCompat.getString(manager.view.context, R.string.items),
                MediaManager.playlist.size
            )})"
    }

    /**
     * sheet adapter: initialized to null; type PlaylistItemAdapter?.
     * sheet 适配器：初始值为 null；类型为 PlaylistItemAdapter?。
     */
    private var sheetAdapter: PlaylistItemAdapter? = null
    /**
     * sheet rv: initialized to null; type RecyclerView?.
     * sheet rv：初始值为 null；类型为 RecyclerView?。
     */
    private var sheetRv: RecyclerView? = null
    /**
     * sheet count tv: initialized to null; type TextView?.
     * sheet 数量 tv：初始值为 null；类型为 TextView?。
     */
    private var sheetCountTv: TextView? = null

    /**
     * Refresh the dialog after the play queue changes.
     * 播放队列变化后，弹窗刷新.
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun refreshBottomSheetPlaylistContent() {
        sheetAdapter?.setList(ArrayList(MediaManager.playlist))
        sheetAdapter?.notifyDataSetChanged()
        sheetCountTv?.let { updatePlaylistCount(it) }
    }



    /**
     * Locate the current playback item: move it to the first row (top) of the list.
     * 定位到当前播放条目：把当前播放项移到列表第一条（顶部）。
     * smooth = true  uses a smooth scroll animation (locate button tapped)
     * smooth = true  带平滑滚动动画（点击定位按钮）
     * smooth = false jumps straight to the top without animation (dialog opening / queue changes)
     * smooth = false 瞬移置顶，无动画（打开弹窗 / 队列变化）
     * If fewer than one screen of items remain below, RecyclerView stops at the maximum scroll position (the list bottom).
     * 若其后剩余条目不足一屏，RecyclerView 会停在最大滚动位置（即列表底部）。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun scrollToCurrentPlaying(smooth: Boolean = false) {
        val rv = sheetRv ?: return
        val adapter = sheetAdapter ?: return
        val cur = MediaManager.curMusic ?: return
        val position = MediaManager.playlist.indexOfFirst { it.songId == cur.songId }
        if (position < 0) return
        adapter.notifyDataSetChanged()
        rv.post {
            val lm = rv.layoutManager as? LinearLayoutManager ?: return@post
            if (!smooth) {
                // No animation: pin the target item straight to the top
                // 无动画：直接把目标项贴到顶部
                lm.scrollToPositionWithOffset(position, 0)
                return@post
            }
            val scroller = object : LinearSmoothScroller(rv.context) {
                override fun getVerticalSnapPreference(): Int = SNAP_TO_START

                override fun calculateDtToFit(
                    viewStart: Int, viewEnd: Int,
                    boxStart: Int, boxEnd: Int,
                    snapPreference: Int
                ): Int = boxStart - viewStart

                // Slow down a bit so the scroll animation is more visible
                // 放慢一点，滚动动画更明显
                override fun calculateSpeedPerPixel(dm: DisplayMetrics?): Float {
                    return super.calculateSpeedPerPixel(dm) * 1.5f
                }
            }
            scroller.targetPosition = position
            lm.startSmoothScroll(scroller)
        }
    }

    /**
     * Shows bottom sheet dialog.
     * 显示bottom sheet 对话框。
     * Notes:
     * 说明：
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showBottomSheetDialogView(context: Context) {
        synchronized(this) {
            if (bottomSheetDialog?.isShowing == true) {
                return
            }
            TrackAnalysis.report(scope, EventType.EVENT_TYPE_QUICK_PLAYLIST)
            SpmUtils.selectContent(context, "打开快捷播放列表")
            bottomSheetDialog = BottomSheetDialog(context)
            val contentView = LayoutInflater.from(context).inflate(R.layout.dialog_playlist, null)
            // Uses the current Activity window height, avoiding the list height halving when the global Display swaps width/height after backgrounding
            // 用当前 Activity 窗口高度，避免后台回前台后全局 Display 宽高互换导致列表高度减半
            val height = PadUtils.windowSize(context)[1] * 2 / 5
            contentView.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
            val llPlaylist: LinearLayout = contentView.findViewById(R.id.ll_playlist)
            val prefsManager = PrefsManager(contentView.context)
            if (prefsManager.getSkinType() == 0) {
                llPlaylist.setBackgroundColor(prefsManager.getSkinColor())
            } else {
                llPlaylist.setBackgroundColor(SkinManager.getLoader().getColor(COLOR_THEME))
            }
            val tvPlaylistPlayMode: TextView = contentView.findViewById(R.id.tv_playlist_playmode)
            val tvPlaylistCount: TextView = contentView.findViewById(R.id.tv_playlist_count)
            val ivPlaylistPlayMode: ImageView = contentView.findViewById(R.id.iv_playlist_playmode)
            val recyclerView: RecyclerView = contentView.findViewById(R.id.rv_playlist)
            val ivPlaylistLocate: ImageView = contentView.findViewById(R.id.iv_playlist_locate)
            sheetRv = recyclerView
            sheetCountTv = tvPlaylistCount
            val adapter = PlaylistItemAdapter()
            sheetAdapter = adapter
            val playModeText = playModeControl.printPlayMode(MediaManager.playMode)
            if (playModeText.isNotEmpty()) {
                tvPlaylistPlayMode.visibility = View.VISIBLE
                ivPlaylistPlayMode.visibility = View.VISIBLE
                tvPlaylistCount.visibility = View.VISIBLE
                tvPlaylistPlayMode.text = playModeText
                ivPlaylistPlayMode.setImageResource(
                    playModeControl.getPlayModeImage(MediaManager.playMode)
                )
                updatePlaylistCount(tvPlaylistCount)
            } else {
                tvPlaylistPlayMode.visibility = View.INVISIBLE
                ivPlaylistPlayMode.visibility = View.INVISIBLE
                tvPlaylistCount.visibility = View.INVISIBLE
            }
            ivPlaylistLocate.setOnClickListener {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_LOCATE_CURRENT,
                    mapOf("source" to "quick")
                )
                SpmUtils.selectContent(context, "快捷播放列表定位当前")
                AchHelper.onLocate(context)
                scrollToCurrentPlaying(true)
            }
            // Important! The given list is already sorted and must not be sorted again; sorting again would scramble recently played order
            // 重要！给到的列表就是排序好的，不需要排序。再次排序会把最近播放按时间顺序排序打乱
            adapter.setSortingRequired(false)
            adapter.setList(MediaManager.playlist)
            adapter.setOnItemClickListener { _, _, position ->
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CLICK_MUSIC_ITEM,
                    mapOf("source" to "quick")
                )
                adapter.notifyDataSetChanged()
                val targetMusic = MediaManager.playlist[position]
                MediaManager.playById(targetMusic.songId)
            }
            recyclerView.layoutManager = LinearLayoutManager(recyclerView.context)
            recyclerView.setHasFixedSize(true)
            recyclerView.itemAnimator = DefaultItemAnimator()
            recyclerView.adapter = adapter
            tvPlaylistPlayMode.setOnClickListener {
                playModeControl.cyclePlayMode(tvPlaylistPlayMode, ivPlaylistPlayMode)
            }
            ivPlaylistPlayMode.setOnClickListener {
                playModeControl.cyclePlayMode(tvPlaylistPlayMode, ivPlaylistPlayMode)
            }
            bottomSheetDialog?.behavior?.peekHeight = height
            bottomSheetDialog?.setContentView(contentView)
            bottomSheetDialog?.setOnDismissListener {
                // Critical section: shared state is read and written here to avoid races
                // 临界区：此处读写共享状态，避免多线程竞争
                synchronized(this) {
                    bottomSheetDialog = null
                    sheetAdapter = null
                    sheetRv = null
                    sheetCountTv = null
                }
            }
            bottomSheetDialog?.show()
            scrollToCurrentPlaying()
        }
    }
}
