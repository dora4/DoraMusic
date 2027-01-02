/**
 * File: MediaService.kt
 * 文件：MediaService.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Foreground music playback service: exposes MediaServiceImpl through the AIDL binder, handles the notification channel and compatibility, shake-to-skip, lifecycle, and forwards remote calls to MusicControl.
 * 职责：音乐播放前台服务：通过 AIDL Binder 暴露 MediaServiceImpl，负责通知栏频道与兼容、摇一摇切歌、生命周期管理，并把远程调用转发给 MusicControl。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.annotation.SuppressLint
import android.app.*
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import dora.util.LogUtils
import dora.util.RxBus
import io.reactivex.disposables.Disposable
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.ACTION_FAVORITE
import site.doramusic.app.conf.AppConfig.Companion.ACTION_NEXT
import site.doramusic.app.conf.AppConfig.Companion.ACTION_PAUSE_RESUME
import site.doramusic.app.conf.AppConfig.Companion.ACTION_PREV
import site.doramusic.app.conf.AppConfig.Companion.APP_NAME
import site.doramusic.app.conf.AppConfig.Companion.APP_PACKAGE_NAME
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_IS_PLAYING
import site.doramusic.app.db.Music
import site.doramusic.app.receiver.MusicPlayReceiver
import site.doramusic.app.shake.ShakeDetector
import site.doramusic.app.sysmsg.SysMsgEvent
import site.doramusic.app.sysmsg.SysMsgWsManager
import site.doramusic.app.ui.activity.MainActivity
import site.doramusic.app.util.PrefsManager

/**
 * Notification compatibility notes:
 * 通知兼容要点：
 * Android 8.0+ (O)	must register a NotificationChannel	✅
 * Android 8.0+ (O)	必须注册 NotificationChannel	✅
 * Android 9+ (P)	a foreground service must call startForeground() right away	✅
 * Android 9+ (P)	前台服务必须立即调用 startForeground()	✅
 * Android 12+ (S)	PendingIntent must declare FLAG_IMMUTABLE or FLAG_MUTABLE	✅
 * Android 12+ (S)	PendingIntent 必须声明 FLAG_IMMUTABLE 或 FLAG_MUTABLE	✅
 * Android 13+ (T)	recommended to call setForegroundServiceBehavior()
 * Android 13+ (T)	建议设置 setForegroundServiceBehavior()
 * Android 14+ (U)	no new requirement, but IMPORTANCE_LOW suits ongoing foreground notifications
 * Android 14+ (U)	无新要求，但 IMPORTANCE_LOW 更适合持续型前台通知
 *
 * Foreground music playback service: exposes MediaServiceImpl through the AIDL binder, handles the notification channel and compatibility, shake-to-skip, lifecycle, and forwards remote calls to MusicControl.
 * 音乐播放前台服务：通过 AIDL Binder 暴露 MediaServiceImpl，负责通知栏频道与兼容、摇一摇切歌、生命周期管理，并把远程调用转发给 MusicControl。
 * Main members: mc, binder, notificationManager, prefsManager, simplePlayer, remoteViews, detector, handler.
 * 主要成员：mc、binder、notificationManager、prefsManager、simplePlayer、remoteViews、detector、handler。
 * Key behavior: Reads or writes persisted preferences; Drives the audio player or playback service; Talks to the system or other components via Intent or broadcast.
 * 关键行为：读写本地持久化偏好设置；驱动音频播放器或播放服务；通过 Intent 或广播与系统及其他组件通信。
 */
class MediaService : Service(), ShakeDetector.OnShakeListener {

    /**
     * Music playback flow control.
     * 音乐播放流程控制。
     */
    private lateinit var mc: MusicControl

    /**
     * binder: initialized to null; type IBinder?.
     * binder：初始值为 null；类型为 IBinder?。
     */
    private var binder: IBinder? = null

    /**
     * Update the notification bar.
     * 更新通知栏。
     */
    private var notificationManager: NotificationManager? = null

    /**
     * preferences manager: initialized to null; type PrefsManager?.
     * 偏好设置管理器：初始值为 null；类型为 PrefsManager?。
     */
    private var prefsManager: PrefsManager? = null

    /**
     * simple player: used by playByRawId, close; initialized to null; type SimpleAudioPlayer?.
     * simple 播放器：被 playByRawId、close 使用；初始值为 null；类型为 SimpleAudioPlayer?。
     */
    private var simplePlayer: SimpleAudioPlayer? = null

    /**
     * remote views: initialized to null; type RemoteViews?.
     * 远程 views：初始值为 null；类型为 RemoteViews?。
     */
    private var remoteViews: RemoteViews? = null

    /**
     * detector: used by setOnShakeListener, start; type ShakeDetector.
     * detector：被 setOnShakeListener、start 使用；类型为 ShakeDetector。
     */
    private lateinit var detector: ShakeDetector
    
    /**
     * handler: used by getMainLooper, removeCallbacks, postDelayed; initialized to Handler(Looper.getMainLooper()); type Handler.
     * 处理器：被 getMainLooper、removeCallbacks、postDelayed 使用；初始值为 Handler(Looper.getMainLooper())；类型为 Handler。
     */
    private var handler: Handler = Handler(Looper.getMainLooper())

    /**
     * A natural mount point, a big advantage.
     * 天然挂载点，极具优势。
     */
    private lateinit var sysMsgWsManager: SysMsgWsManager

    /**
     * System message subscription: disposed together with the service; initialized to null; type Disposable?.
     * 系统消息订阅：随服务一起释放；初始值为 null；类型为 Disposable?。
     */
    private var sysMsgDisposable: Disposable? = null

    /**
     * Callback for bind.
     * 绑定的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting i binder, or null when unavailable
     * @return 返回i binder，不可用时为 null
     */
    override fun onBind(intent: Intent): IBinder? {
        // Reuse the existing binder so repeated binds never create parallel stubs
        // 复用已有 Binder，避免重复绑定产生多个 Stub 实例
        if (binder == null) {
            binder = MediaServiceImpl()
        }
        return binder
    }

    /**
     * shaking runnable: used by removeCallbacks, postDelayed; initialized to Runnable; type Runnable.
     * shaking runnable：被 removeCallbacks、postDelayed 使用；初始值为 Runnable；类型为 Runnable。
     */
    private val shakingRunnable: Runnable = Runnable {
        // 2. Then switch to the next song
        // 2.再切到下一首播放
        mc.next()
    }

    /**
     * Callback for shake.
     * 摇一摇的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onShake() {
        handler.removeCallbacks(shakingRunnable)
        // 1. Play the shake-to-skip sound effect first
        // 1.先播放摇一摇切歌的音效
        simplePlayer?.playFromRawResource(R.raw.shaking)
        handler.postDelayed(shakingRunnable, 2000)
    }

    /**
     * Callback for start command.
     * 启动命令的回调。
     * The service is started with startService (in addition to being bound) so the system delivers
     * Service.onTaskRemoved when the user removes the task from the system navigation / recents.
     * 服务会通过 startService 启动（同时保持绑定），这样用户从系统导航/最近任务移除任务时，
     * 系统才会回调 Service.onTaskRemoved。
     * Returns START_NOT_STICKY so the system never resurrects the service after the process is killed.
     * 返回 START_NOT_STICKY，确保进程被杀后系统不会重新拉起服务。
     * Notes:
     * 说明：
     * - Manages the foreground notification and service lifecycle.
     * - 管理前台通知与服务生命周期。
     * @param intent intent passed by the system
     * @param intent 系统传入的 Intent
     * @param flags additional start flags
     * @param flags 附加启动标志
     * @param startId unique ID of this start request
     * @param startId 本次启动请求的唯一 ID
     * @return START_NOT_STICKY
     * @return 返回 START_NOT_STICKY
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Maintains the foreground notification.
     * - 维护前台服务通知栏。
     */
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        prefsManager = PrefsManager(this)
        simplePlayer = SimpleAudioPlayer(this)
        mc = MusicControl(this)
        detector = ShakeDetector(this)
        detector.setDeviceShakeListener(this)
        detector.start()
        sysMsgWsManager = SysMsgWsManager()
        sysMsgWsManager.connect(AppConfig.URL_WS_SYS_MSG)
        // Keep the subscription reference so it can be disposed in onDestroy
        // 保存订阅引用，便于在 onDestroy 中释放
        sysMsgDisposable = RxBus.getInstance().toObservable(SysMsgEvent::class.java)
            .subscribe { event ->
                val msg = event.sysMsg
                val title = msg.title.ifBlank { "System Notification" }
                val content = msg.content.orEmpty()
                showSystemMessageNotification(title, content)
            }
    }

    /**
     * Callback for task removal: fired when the user removes the task from the system navigation / recents.
     * 任务被移除时的回调：用户在系统导航栏/最近任务中移除任务时触发。
     * Notes:
     * 说明：
     * - Reads the exit-playback switch: when off (default) the service keeps playing in the background,
     *   读取退出播放开关：关闭时（默认）服务继续在后台播放，
     * - when on, playback stops immediately and the whole playback process is killed (not only the UI).
     *   开启时则立即停止播放并杀掉整个播放进程（不只是界面）。
     * @param rootIntent root intent passed by the system
     * @param rootIntent 系统传入的根 Intent
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val prefs = prefsManager ?: PrefsManager(applicationContext)
        if (prefs.isExitPlaybackOnTaskRemoved()) {
            LogUtils.i("MediaService: task removed, exit playback is enabled")
            // Stop pending callbacks (for example a delayed shake-to-skip)
            // 停止待执行回调（例如延迟的摇一摇切歌）
            handler.removeCallbacksAndMessages(null)
            try {
                // Stop audio before tearing the service down
                // 在销毁服务前先停止音频
                mc.stop()
            } catch (e: Exception) {
                // Player may be uninitialized: exit() in onDestroy will still release it
                // 播放器可能尚未初始化：onDestroy 里的 exit() 仍会释放它
                LogUtils.e("MediaService", "stop playback on task removal failed", e)
            }
            // Drop the foreground notification
            // 移除前台通知
            cancelNotification()
            // Release the binding and stop the service so onDestroy frees player resources
            // 解除绑定并停止服务，使 onDestroy 释放播放器资源
            MediaManager.disconnectMediaService(applicationContext)
            stopSelf()
            // Finish the process so killing the task really exits the app
            // 结束进程，使杀进程时应用真正退出
            android.os.Process.killProcess(android.os.Process.myPid())
        } else {
            // Default: keep the service and playback alive after the task is removed
            // 默认：任务被移除后保留服务与播放
            LogUtils.i("MediaService: task removed, keep playing in background")
        }
        super.onTaskRemoved(rootIntent)
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * Notes:
     * 说明：
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Release listeners, callbacks and subscriptions before the service is torn down
        // 在服务销毁前释放监听器、回调与订阅
        handler.removeCallbacksAndMessages(null)
        detector.stop()
        detector.setDeviceShakeListener(null)
        sysMsgDisposable?.dispose()
        sysMsgDisposable = null
        mc.exit()
        simplePlayer?.close()
        sysMsgWsManager.close()
        binder = null
        LogUtils.e("媒体服务被销毁")
        super.onDestroy()
        // Do not kill the whole process here: onDestroy also fires when the system reclaims the service,
        // 不要在此杀掉整个进程：系统回收服务时同样会走到 onDestroy，
        // and killing all processes would turn a normal recycle into an abnormal app exit.
        // 此时杀掉所有进程会把一次正常的回收变成应用异常退出。
    }

    /**
     * MediaServiceImpl — Media playback.
     * MediaServiceImpl — 媒体播放。
     * Foreground music playback service: exposes MediaServiceImpl through the AIDL binder, handles the notification channel and compatibility, shake-to-skip, lifecycle, and forwards remote calls to MusicControl.
     * 音乐播放前台服务：通过 AIDL Binder 暴露 MediaServiceImpl，负责通知栏频道与兼容、摇一摇切歌、生命周期管理，并把远程调用转发给 MusicControl。
     * Main members: MediaServiceImpl, play, playById, playByPath, playByUrl, replay, pause, resume.
     * 主要成员：MediaServiceImpl、play、playById、playByPath、playByUrl、replay、pause、resume。
     * Key behavior: Crosses the AIDL boundary and degrades gracefully on RemoteException; Drives the audio player or playback service.
     * 关键行为：跨 AIDL 边界调用，遇到 RemoteException 时优雅降级；驱动音频播放器或播放服务。
     */
    private inner class MediaServiceImpl : IMediaService.Stub() {

        /**
         * Plays the target.
         * 播放目标。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun play(pos: Int): Boolean {
            return mc.play(pos)
        }

        /**
         * Plays by ID.
         * 播放按 ID。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun playById(id: Int): Boolean {
            return mc.playById(id)
        }

        /**
         * Plays by path.
         * 播放按路径。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun playByPath(path: String) {
            mc.play(path)
        }

        /**
         * Plays by URL.
         * 播放按 URL。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun playByUrl(music: Music?, url: String) {
            mc.playByUrl(music, url)
        }

        /**
         * Handles replay.
         * 处理重播。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun replay(): Boolean {
            return mc.replay()
        }

        /**
         * Pauses playback.
         * 暂停播放。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun pause(): Boolean {
            return mc.pause()
        }

        /**
         * Resumes playback.
         * 继续播放。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun resume(): Boolean {
            return mc.resume();
        }

        /**
         * Handles previous.
         * 处理上一首。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun prev(): Boolean {
            return mc.prev()
        }

        /**
         * Handles next.
         * 处理下一首。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun next(): Boolean {
            return mc.next()
        }

        /**
         * Stops playback.
         * 停止播放。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun stop() {
            mc.stop()
        }

        /**
         * Handles duration.
         * 处理时长。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun duration(): Int {
            return mc.duration()
        }

        /**
         * Sets current music.
         * 设置当前歌曲。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun setCurMusic(music: Music?) {
            return mc.setCurMusic(music)
        }

        /**
         * Handles position.
         * 处理位置。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun position(): Int {
            return mc.position()
        }

        /**
         * Handles pending progress.
         * 处理待处理进度。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun pendingProgress(): Int {
            return mc.pendingProgress()
        }

        /**
         * Handles seek to.
         * 处理跳转进度转为。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun seekTo(progress: Int): Boolean {
            return mc.seekTo(progress)
        }

        /**
         * Sets seeking.
         * 设置正在拖动进度。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun setSeeking(seeking: Boolean) {
            mc.isSeeking = seeking
        }

        /**
         * Checks whether seeking.
         * 判断是否正在拖动进度。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun isSeeking(): Boolean {
            return mc.isSeeking
        }

        /**
         * Refreshes playlist.
         * 刷新播放队列。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun refreshPlaylist(playlist: List<Music>) {
            mc.refreshPlaylist(playlist)
        }

        /**
         * Removes from playlist.
         * 移除从播放队列。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun removeFromPlaylist(music: Music?): Boolean {
            return mc.removeFromPlaylist(music)
        }

        /**
         * Sets bass boost.
         * 设置低音增强增强。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun setBassBoost(strength: Int) {
            mc.setBassBoost(strength)
        }

        /**
         * Sets equalizer.
         * 设置均衡器。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun setEqualizer(bandLevels: IntArray) {
            mc.setEqualizer(bandLevels)
        }

        /**
         * Returns equalizer freq.
         * 返回均衡器频率。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun getEqualizerFreq(): IntArray {
            return mc.equalizerFreq
        }

        /**
         * Returns play state.
         * 返回播放状态。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun getPlayState(): Int {
            return mc.playState
        }

        /**
         * Returns play mode.
         * 返回播放模式。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun getPlayMode(): Int {
            return mc.playMode
        }

        /**
         * Sets play mode.
         * 设置播放模式。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun setPlayMode(mode: Int) {
            mc.playMode = mode
        }

        /**
         * Returns current music ID.
         * 返回当前歌曲 ID。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun getCurMusicId(): Int {
            // This is the song id, not the database primary key
            // 获取的是歌曲的id，而非数据库主键id
            if (mc.curMusic == null) {
                return -1
            }
            return mc.curMusic.songId
        }

        /**
         * Loads current music.
         * 加载当前歌曲。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun loadCurMusic(music: Music?): Boolean {
            return mc.loadCurMusic(music)
        }

        /**
         * Returns current music.
         * 返回当前歌曲。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun getCurMusic(): Music? {
            return mc.curMusic
        }

        /**
         * Returns playlist.
         * 返回播放队列。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun getPlaylist(): List<Music> {
            return mc.playlist
        }

        /**
         * Checks whether playing.
         * 判断是否播放中。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun isPlaying(): Boolean {
            return mc.isPlaying
        }

        /**
         * Updates notification.
         * 更新通知栏。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * - Drives the audio player or playback service.
         * - 驱动音频播放器或播放服务。
         * - Updates views or list rendering.
         * - 更新视图或列表渲染。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun updateNotification(bitmap: Bitmap?, title: String, name: String) {
            this@MediaService.updateNotification(bitmap, title, name)
        }

        /**
         * Updates favorite.
         * 更新收藏。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * - Drives the audio player or playback service.
         * - 驱动音频播放器或播放服务。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun updateFavorite(favorite: Int) {
            this@MediaService.updateFavorite(favorite)
        }

        /**
         * Cancels notification.
         * 取消通知栏。
         * Notes:
         * 说明：
         * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
         * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
         * - Drives the audio player or playback service.
         * - 驱动音频播放器或播放服务。
         * @param RemoteException remote exception (:class)
         * @param RemoteException 远程异常（:class）
         */
        @Throws(RemoteException::class)
        override fun cancelNotification() {
            this@MediaService.cancelNotification()
        }
    }

    /**
     * Updates favorite.
     * 更新收藏。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Maintains the foreground notification.
     * - 维护前台服务通知栏。
     * @param favorite favorite (Int)
     * @param favorite 收藏（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateFavorite(favorite: Int) {
        remoteViews?.apply {
            setImageViewResource(
                R.id.iv_nc_favorite,
                if (favorite == 1) R.drawable.ic_favorite_checked else R.drawable.ic_favorite_unchecked
            )
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppConfig.LAUNCH_FROM_NOTIFICATION, true)
        }
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE
            else PendingIntent.FLAG_UPDATE_CURRENT
        )
        // Refresh the notification again
        // 重新刷新通知
        val notification = NotificationCompat.Builder(this, APP_PACKAGE_NAME)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pi)
            .setOngoing(true)
            .setCustomContentView(remoteViews)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        notificationManager?.notify(NOTIFICATION_ID_MUSIC, notification)
    }

    /**
     * Updates notification.
     * 更新通知栏。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Maintains the foreground notification.
     * - 维护前台服务通知栏。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     */
    @SuppressLint("ForegroundServiceType", "RemoteViewLayout")
    private fun updateNotification(bitmap: Bitmap? = null, title: String, name: String) {
        val channelId = APP_PACKAGE_NAME
        val channelName = APP_NAME
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Create the notification channel
            // 创建通知频道
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                enableLights(false)
                setSound(null, null)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
        // Create RemoteViews
        // 创建 RemoteViews
        remoteViews = RemoteViews(packageName, R.layout.view_notification).apply {
            if (bitmap != null) {
                setImageViewBitmap(R.id.iv_nc_album, bitmap)
            } else {
                setImageViewResource(R.id.iv_nc_album, R.drawable.bottom_bar_cover_bg)
            }
            setTextViewText(R.id.tv_nc_title, title)
            setTextViewText(R.id.tv_nc_text, name)
            // Keep both text lines focusable so the built-in marquee runs once a line is focused.
            // 让两行文字都可聚焦，使文字获得焦点后内置跑马灯即可滚动。
            setBoolean(R.id.tv_nc_title, "setFocusable", true)
            setBoolean(R.id.tv_nc_title, "setFocusableInTouchMode", true)
            setBoolean(R.id.tv_nc_text, "setFocusable", true)
            setBoolean(R.id.tv_nc_text, "setFocusableInTouchMode", true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Restore the focus to the title line when the notification view regains focus (Android 8.0+).
                // 在 Android 8.0+ 上通知视图重新获得焦点时，把焦点恢复到标题行。
                setBoolean(R.id.tv_nc_title, "setFocusedByDefault", true)
            }
            setImageViewResource(
                R.id.iv_nc_pause_resume,
                if (mc.isPlaying) R.drawable.ic_notification_pause else R.drawable.ic_notification_play
            )
            setImageViewResource(
                R.id.iv_nc_favorite,
                if (mc.curMusic?.favorite == 1) R.drawable.ic_favorite_checked else R.drawable.ic_favorite_unchecked
            )
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppConfig.LAUNCH_FROM_NOTIFICATION, true)
        }
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE
            else PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseResumeIntent = Intent(ACTION_PAUSE_RESUME).apply {
            component = ComponentName(packageName, MusicPlayReceiver::class.java.name)
            putExtra(NOTIFICATION_TITLE, title)
            putExtra(NOTIFICATION_NAME, name)
            putExtra(EXTRA_IS_PLAYING, mc.isPlaying)
        }
        val pauseResumePIntent = createPendingIntentForPlayback(this, 1, pauseResumeIntent)
        remoteViews?.setOnClickPendingIntent(R.id.fl_nc_pause_resume, pauseResumePIntent)
        val prevIntent = Intent(ACTION_PREV).apply {
            component = ComponentName(packageName, MusicPlayReceiver::class.java.name)
        }
        val prevPIntent = createPendingIntentForPlayback(this, 2, prevIntent)
        remoteViews?.setOnClickPendingIntent(R.id.fl_nc_previous, prevPIntent)
        val nextIntent = Intent(ACTION_NEXT).apply {
            component = ComponentName(packageName, MusicPlayReceiver::class.java.name)
        }
        val nextPIntent = createPendingIntentForPlayback(this, 3, nextIntent)
        remoteViews?.setOnClickPendingIntent(R.id.fl_nc_next, nextPIntent)
        val favoriteIntent = Intent(ACTION_FAVORITE).apply {
            component = ComponentName(packageName, MusicPlayReceiver::class.java.name)
        }
        val favoritePIntent = createPendingIntentForPlayback(this, 4, favoriteIntent)
        remoteViews?.setOnClickPendingIntent(R.id.fl_nc_favorite, favoritePIntent)
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pi)
            .setOngoing(true)
            .setTicker(title)
            .setCustomContentView(remoteViews)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        startForeground(NOTIFICATION_ID_MUSIC, notification)
    }

    /**
     * Workaround for Android 12's Caused by java.lang.IllegalArgumentException
     * 适配Android12的Caused by java.lang.IllegalArgumentException
     * site.doramusic.app.alpha: Targeting S+ (version 31 and above) requires that one of
     * site.doramusic.app.alpha：目标为 S+（版本 31 及以上）时，要求创建 PendingIntent 时指定
     * FLAG_IMMUTABLE or FLAG_MUTABLE be specified when creating a PendingIntent. Strongly consider
     * FLAG_IMMUTABLE 或 FLAG_MUTABLE。强烈建议
     * using FLAG_IMMUTABLE, only use FLAG_MUTABLE if some functionality depends on the PendingIntent
     * 使用 FLAG_IMMUTABLE；仅当某些功能依赖 PendingIntent
     * being mutable, e.g. if it needs to be used with inline replies or bubbles.
     * 可变（例如用于内联回复或气泡）时，才使用 FLAG_MUTABLE。
     *
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param requestCode request code (Int)
     * @param requestCode 请求代码（Int）
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting pending intent
     * @return 返回待处理 Intent
     */
    private fun createPendingIntentForPlayback(context: Context, requestCode: Int, intent: Intent) : PendingIntent {
        // Android 12+ requires FLAG_MUTABLE to deliver extras, otherwise the Intent may be null
        // Android 12+ 需要 FLAG_MUTABLE 才能传递 Extras，否则 Intent 可能为空。
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flag)
    }

    /**
     * Cancels notification.
     * 取消通知栏。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun cancelNotification() {
        stopForeground(true)
        notificationManager?.cancel(NOTIFICATION_ID_MUSIC)
    }

    /**
     * Shows sys message notification.
     * 显示sys 消息通知栏。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Maintains the foreground notification.
     * - 维护前台服务通知栏。
     * @param title title text
     * @param title 标题文本
     * @param content content (String)
     * @param content 内容（String）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showSystemMessageNotification(title: String, content: String) {
        val channelId = "$APP_PACKAGE_NAME-sysmsg"
        val channelName = "$APP_NAME System Notification"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager?.createNotificationChannel(channel)
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppConfig.LAUNCH_FROM_NOTIFICATION, true)
        }
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE
            else PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        // Uses a separate notification ID to avoid overwriting the music notification
        // 使用独立通知ID，避免覆盖音乐通知
        notificationManager?.notify(NOTIFICATION_ID_SYS_MSG, notification)
    }

    /**
     * Companion object — Media playback.
     * 伴生对象 — 媒体播放。
     * Foreground music playback service: exposes MediaServiceImpl through the AIDL binder, handles the notification channel and compatibility, shake-to-skip, lifecycle, and forwards remote calls to MusicControl.
     * 音乐播放前台服务：通过 AIDL Binder 暴露 MediaServiceImpl，负责通知栏频道与兼容、摇一摇切歌、生命周期管理，并把远程调用转发给 MusicControl。
     * Main members: NOTIFICATION_ID_MUSIC, NOTIFICATION_ID_SYS_MSG, NOTIFICATION_TITLE, NOTIFICATION_NAME.
     * 主要成员：NOTIFICATION_ID_MUSIC、NOTIFICATION_ID_SYS_MSG、NOTIFICATION_TITLE、NOTIFICATION_NAME。
     */
    companion object {

        /**
         * notification ID music: immutable constant; initialized to 0x1.
         * 通知栏 ID 歌曲：不可变常量；初始值为 0x1。
         */
        // music notification
        // 音乐通知
        private const val NOTIFICATION_ID_MUSIC = 0x1

        /**
         * notification ID sys message: immutable constant; initialized to 0x2.
         * 通知栏 ID sys 消息：不可变常量；初始值为 0x2。
         */
        // system message notification
        // 系统消息通知
        private const val NOTIFICATION_ID_SYS_MSG = 0x2

        /**
         * notification title: immutable constant; initialized to "notification_title".
         * 通知栏标题：不可变常量；初始值为 "notification_title"。
         */
        const val NOTIFICATION_TITLE = "notification_title"

        /**
         * notification name: immutable constant; initialized to "notification_name".
         * 通知栏名称：不可变常量；初始值为 "notification_name"。
         */
        const val NOTIFICATION_NAME = "notification_name"
    }
}
