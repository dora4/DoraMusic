/**
 * File: FloatingPlayer.kt
 * 文件：FloatingPlayer.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Floating player service: draws a draggable playback widget in a foreground service, handles play/pause, URL and Uri playback, theme refreshes and cleanup on destroy.
 * 职责：悬浮播放器服务：在前台服务中绘制可拖动悬浮播放控件，处理播放/暂停、网络 URL 与 Uri 播放、主题刷新与生命周期销毁。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import dora.BaseFloatingWindowService
import dora.util.DensityUtils
import dora.util.RxBus
import dora.util.ScreenUtils
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_URI
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_URL
import site.doramusic.app.event.RefreshDarkModeEvent
import site.doramusic.app.util.PrefsManager

/**
 * FloatingPlayer — Media playback.
 * FloatingPlayer — 媒体播放。
 * Floating player service: draws a draggable playback widget in a foreground service, handles play/pause, URL and Uri playback, theme refreshes and cleanup on destroy.
 * 悬浮播放器服务：在前台服务中绘制可拖动悬浮播放控件，处理播放/暂停、网络 URL 与 Uri 播放、主题刷新与生命周期销毁。
 * Main members: audioPlayer, currentUrl, isInitialized, ivPauseResume, ivStop, disposable, updatePlayerIcon, darkMode.
 * 主要成员：audioPlayer、currentUrl、isInitialized、ivPauseResume、ivStop、disposable、updatePlayerIcon、darkMode。
 * Key behavior: Reads or writes persisted preferences; Updates views or list rendering; Talks to the system or other components via Intent or broadcast.
 * 关键行为：读写本地持久化偏好设置；更新视图或列表渲染；通过 Intent 或广播与系统及其他组件通信。
 */
class FloatingPlayer : BaseFloatingWindowService() {

    /**
     * audio player: used by setOnPlayCompleteListener, setOnStateChangeListener, close, resume; type SimpleAudioPlayer.
     * 音频播放器：被 setOnPlayCompleteListener、setOnStateChangeListener、close、resume 使用；类型为 SimpleAudioPlayer。
     */
    private lateinit var audioPlayer: SimpleAudioPlayer

    /**
     * current URL: initialized to null; type String?.
     * 当前 URL：初始值为 null；类型为 String?。
     */
    private var currentUrl: String? = null

    /**
     * is initialized: initialized to false.
     * 判断 initialized：初始值为 false。
     */
    private var isInitialized = false

    /**
     * iv pause resume: initialized to null; type ImageView?.
     * iv 暂停恢复：初始值为 null；类型为 ImageView?。
     */
    private var ivPauseResume: ImageView? = null

    /**
     * iv stop: initialized to null; type ImageView?.
     * iv 停止：初始值为 null；类型为 ImageView?。
     */
    private var ivStop: ImageView? = null
    
    /**
     * disposable: used by clear; initialized to CompositeDisposable().
     * disposable：被 clear 使用；初始值为 CompositeDisposable()。
     */
    private val disposable = CompositeDisposable()

    /**
     * Updates player icon.
     * 更新播放器 icon。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param isPlaying is playing (Boolean)
     * @param isPlaying 判断播放中（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updatePlayerIcon(isPlaying: Boolean) {
        ivPauseResume?.let {
            val darkMode = PrefsManager(this).getDarkMode()
            applyDarkModeDrawable(darkMode,
                it, getDrawable(if (isPlaying) R.drawable.ic_player_pause else
                    R.drawable.ic_player_play),
                "#FFFFFF".toColorInt(), "#1A2025".toColorInt())
        }
    }

    /**
     * Callback for create.
     * 创建的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate() {
        super.onCreate()
        audioPlayer = SimpleAudioPlayer(this)
        audioPlayer.setPlaybackCompleteListener(object : SimpleAudioPlayer.OnPlayCompleteListener {
            override fun onComplete() {
                stopSelf()
            }
        })
        audioPlayer.setPlaybackStateChangeListener(object : SimpleAudioPlayer.OnStateChangeListener {

            override fun onPlay() {
                updatePlayerIcon(true)
            }

            override fun onPause() {
                updatePlayerIcon(false)
            }

            override fun onStop() {
            }
        })
        isInitialized = true
    }

    /**
     * Callback for start command.
     * 启动 command的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @param flags flags collection
     * @param flags flags集合
     * @param startId start ID (Int)
     * @param startId 启动 ID（Int）
     * @return the resulting int
     * @return 返回int
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // URI preferred
        // 优先URI
        val uri: Uri? = intent?.getParcelableExtra(EXTRA_URI)
        if (uri != null) {
            playFromUri(uri)
            return START_STICKY
        }
        val url = intent?.getStringExtra(EXTRA_URL)
        if (!url.isNullOrEmpty()) {
            if (url != currentUrl) {
                currentUrl = url
                playByUrl(url)
            } else {
                resume()
            }
        }
        return START_STICKY
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        audioPlayer.close()
        ivPauseResume = null
        disposable.clear()
        super.onDestroy()
    }

    /**
     * Resumes playback.
     * 继续播放。
     */
    fun resume() {
        audioPlayer.resume()
        updatePlayerIcon(true)
    }

    /**
     * Pauses playback.
     * 暂停播放。
     */
    fun pause() {
        audioPlayer.pause()
        updatePlayerIcon(false)
    }

    /**
     * Plays by URL.
     * 播放按 URL。
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     */
    fun playByUrl(url: String) {
        currentUrl = url
        audioPlayer.playByUrl(url)
    }

    /**
     * Plays by URI.
     * 播放按 URI。
     * @param uri URI (Uri)
     * @param uri URI 参数（类型 Uri）
     */
    fun playFromUri(uri: Uri) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (uri.scheme) {
            "doramusic" -> {
                // NFC card: doramusic://play?url=xxx
                // NFC卡片：doramusic://play?url=xxx
                val realUrl = uri.getQueryParameter("url")
                if (!realUrl.isNullOrEmpty()) {
                    playByUrl(realUrl)
                }
            }
            "http", "https" -> {
                // If the music card holds a link to a music file
                // 如果音乐卡片那边是一个音乐文件的链接
                playByUrl(uri.toString())
            }
            else -> {
                // file/content local file
                // file/content本地文件
                audioPlayer.playFromUri(uri)
            }
        }
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.view_floating_player
    }

    /**
     * Returns initial position.
     * 返回initial 位置。
     * @return the resulting int array
     * @return 返回int array
     */
    override fun getInitialPosition(): IntArray {
        return intArrayOf(ScreenUtils.getScreenWidth() - DensityUtils.DP100,
            ScreenUtils.getScreenHeight() - DensityUtils.DP100)
    }

    /**
     * Initializes views.
     * 初始化views。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initViews() {
        ivPauseResume = findViewById(R.id.iv_floating_pause_resume)
        ivStop = findViewById<ImageView>(R.id.iv_floating_stop)
        ivPauseResume!!.setOnClickListener {
            if (audioPlayer.isPlaying()) {
                pause()
            } else {
                resume()
            }
        }
        ivStop!!.setOnClickListener {
            stopSelf()
        }
        // Initial dark mode styling
        // 初始深色模式样式
        applyDarkModeStyle()
        // Listen for dark mode changes
        // 监听深色模式变化
        addDisposable(
            RxBus.getInstance()
                .toObservable(RefreshDarkModeEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    applyDarkModeStyle()
                }
        )
    }

    /**
     * Adds disposable.
     * 添加disposable。
     * @param d parameter of type Disposable
     * @param d 类型为 Disposable 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addDisposable(d: Disposable) {
        disposable.add(d)
    }

    /**
     * Refreshes dark mode.
     * 刷新深色模式模式。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun applyDarkModeStyle() {
        if (ivPauseResume == null || ivStop == null) return
        val darkMode = PrefsManager(this).getDarkMode()
        val llContainer = findViewById<LinearLayout>(R.id.ll_floating_player)
        val drawable = ContextCompat.getDrawable(this, R.drawable.shape_floating_border)
        applyDarkModeBackground(
            darkMode,
            llContainer,
            drawable,
            "#37393C".toColorInt(),
            "#E4E6F5".toColorInt()
        )
        val isPlaying = isInitialized && audioPlayer.isPlaying()
        applyDarkModeDrawable(
            darkMode,
            ivPauseResume!!,
            getDrawable(
                if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play
            ),
            "#FFFFFF".toColorInt(),
            "#1A2025".toColorInt()
        )
        applyDarkModeDrawable(darkMode,
            ivStop!!, ContextCompat.getDrawable(this,
                R.drawable.ic_player_stop),
            "#FFFFFF".toColorInt(), "#1A2025".toColorInt())
    }
}