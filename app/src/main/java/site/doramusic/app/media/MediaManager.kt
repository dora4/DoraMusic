/**
 * File: MediaManager.kt
 * 文件：MediaManager.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Singleton client for the AIDL remote service: extends IMediaService.Stub, binds MediaService through a ServiceConnection and proxies playback control, queue, audio effects and notification calls locally while catching RemoteException.
 * 职责：AIDL 远程服务客户端单例：继承 IMediaService.Stub 并通过 ServiceConnection 绑定 MediaService，将全部播放控制、队列、音效与通知操作代理为本地调用并捕获 RemoteException。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.IBinder
import android.os.RemoteException
import dora.util.LogUtils
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.db.Music

/**
 * Calls the AIDL remote service interface through it.
 * 通过它调用AIDL远程服务接口。
 *
 * Singleton client for the AIDL remote service: extends IMediaService.Stub, binds MediaService through a ServiceConnection and proxies playback control, queue, audio effects and notification calls locally while catching RemoteException.
 * AIDL 远程服务客户端单例：继承 IMediaService.Stub 并通过 ServiceConnection 绑定 MediaService，将全部播放控制、队列、音效与通知操作代理为本地调用并捕获 RemoteException。
 * Main members: mediaService, serviceConnection, onCompletionListener, onServiceConnected, onServiceDisconnected, setOnCompletionListener, connectService, intent.
 * 主要成员：mediaService、serviceConnection、onCompletionListener、onServiceConnected、onServiceDisconnected、setOnCompletionListener、connectService、intent。
 * Key behavior: Crosses the AIDL boundary and degrades gracefully on RemoteException; Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running.
 * 关键行为：跨 AIDL 边界调用，遇到 RemoteException 时优雅降级；用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行。
 */
object MediaManager : IMediaService.Stub(), AppConfig {

    /**
     * media service: used by onConnectCompletion, play, playById, playByPath; initialized to null; type IMediaService?.
     * 媒体服务：被 onConnectCompletion、play、playById、playByPath 使用；初始值为 null；类型为 IMediaService?。
     */
    private var mediaService: IMediaService? = null

    /**
     * service connection: used by bindService, unbindService; type ServiceConnection.
     * 服务连接：被 bindService、unbindService 使用；类型为 ServiceConnection。
     */
    private val serviceConnection: ServiceConnection

    /**
     * on completion listener: used by onConnectCompletion; initialized to null; type MusicControl.OnConnectCompletionListener?.
     * on 完成监听器：被 onConnectCompletion 使用；初始值为 null；类型为 MusicControl.OnConnectCompletionListener?。
     */
    private var onCompletionListener: MusicControl.OnConnectCompletionListener? = null
    
    /**
     * Tracks whether the service is currently bound, preventing duplicate bind / unbind calls.
     * 标记当前是否已绑定服务，避免重复 bind / unbind。
     */
    private var isBound: Boolean = false

    init {
        this.serviceConnection = object : ServiceConnection {

            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                mediaService = asInterface(service)
                if (mediaService != null) {
                    // Flag that the audio service started
                    // 音频服务启动的标志
                    LogUtils.i("MediaManager:connected")
                    onCompletionListener?.onConnectCompletion(mediaService)
                }
            }

            override fun onServiceDisconnected(name: ComponentName) {
                // Flag that the audio service disconnected
                // 音频服务断开的标志
                LogUtils.i("MediaManager:disconnected")
                // Drop the stale proxy so later calls do not hit a dead binder
                // 丢弃失效的代理，避免后续调用打到已死亡的 Binder
                mediaService = null
            }

            override fun onBindingDied(name: ComponentName) {
                // The service process restarted: drop the proxy and allow a rebuild
                // 服务进程已重启：丢弃代理并允许重新绑定
                LogUtils.i("MediaManager:bindingDied")
                mediaService = null
                isBound = false
            }

            override fun onNullBinding(name: ComponentName) {
                // The service returned a null binder: nothing can be bound
                // 服务返回了空 Binder：无法建立连接
                LogUtils.i("MediaManager:nullBinding")
                mediaService = null
                isBound = false
            }
        }
    }

    /**
     * Sets or clears the playback completion listener.
     * 设置或清除播放连接完成监听器。
     * Pass null when the host page is destroyed so the Activity or Fragment can be collected.
     * 宿主页面销毁时传入 null，使 Activity 或 Fragment 能被回收。
     * @param l parameter of type MusicControl.OnConnectCompletionListener, null clears it
     * @param l 类型为 MusicControl.OnConnectCompletionListener 的参数，传 null 表示清除
     */
    fun setPlaybackCompletionListener(l: MusicControl.OnConnectCompletionListener?) {
        onCompletionListener = l
        // Already connected: replay the callback so a recreated page still receives the service
        // 已连接：立即回放回调，使重建后的页面仍能拿到服务
        val service = mediaService
        if (l != null && service != null) {
            l.onConnectCompletion(service)
        }
    }

    /**
     * Handles connect service.
     * 处理连接服务。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun connectToMediaService(context: Context) {
        // Binding twice would leak the first ServiceConnection, so bind only once
        // 重复绑定会泄漏第一个 ServiceConnection，因此只绑定一次
        if (isBound) {
            return
        }
        val appContext = context.applicationContext ?: context
        val intent = Intent(AppConfig.MEDIA_SERVICE)
        intent.setClass(appContext, MediaService::class.java)
        // Start (not only bind) the service: the system only delivers Service.onTaskRemoved to a started service
        // 必须用 startService 真正启动服务（不能只绑定）：系统只会向已启动的服务回调 onTaskRemoved
        try {
            appContext.startService(intent)
        } catch (e: Exception) {
            // The app may be in the background where background service starts are restricted
            // 应用可能处于后台，而后台启动服务会受到系统限制
            LogUtils.e("MediaManager", "startService for media service failed", e)
        }
        try {
            isBound = appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (e: SecurityException) {
            // Binding was rejected by the system: stay disconnected instead of crashing
            // 系统拒绝绑定时保持未连接状态，而不是崩溃
            isBound = false
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "connectToMediaService failed", e)
        }
    }

    /**
     * Handles disconnect service.
     * 处理断开连接服务。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun disconnectMediaService(context: Context) {
        val appContext = context.applicationContext ?: context
        // Only unbind when a binding actually exists, otherwise the system throws IllegalArgumentException
        // 仅在确实已绑定时才解绑，否则系统会抛出 IllegalArgumentException
        if (isBound) {
            try {
                appContext.unbindService(serviceConnection)
            } catch (e: IllegalArgumentException) {
                // Already unbound by the system: ignore and continue the cleanup
                // 系统已自动解绑：忽略异常并继续清理
                // Log the failed remote call with its stack trace, then keep the existing fallback
                // 记录远程调用失败及堆栈，随后沿用已有的降级返回
                LogUtils.e("MediaManager", "disconnectMediaService failed", e)
            }
            isBound = false
        }
        mediaService = null
        // Use an explicit intent so stopService really stops the started service
        // 使用显式 Intent，确保 stopService 能真正停止已启动的服务
        try {
            appContext.stopService(Intent(appContext, MediaService::class.java))
        } catch (e: Exception) {
            LogUtils.e("MediaManager", "stopService for media service failed", e)
        }
    }

    /**
     * Plays the target.
     * 播放目标。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param pos position of the item in the list
     * @param pos 条目在列表中的位置
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun play(pos: Int): Boolean {
        try {
            return mediaService?.play(pos) ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "play failed", e)
        }
        return false
    }

    /**
     * Plays by ID.
     * 播放按 ID。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun playById(id: Int): Boolean {
        try {
            return mediaService?.playById(id) ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "playById failed", e)
        }
        return false
    }

    /**
     * Plays by path.
     * 播放按路径。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     * @return the resulting fun
     * @return 返回函数
     */
    override fun playByPath(path: String) {
        try {
            mediaService?.playByPath(path)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "playByPath failed", e)
        }
    }

    /**
     * Plays by URL.
     * 播放按 URL。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     * @return the resulting fun
     * @return 返回函数
     */
    override fun playByUrl(music: Music, url: String) {
        try {
            mediaService?.playByUrl(music, url)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "playByUrl failed", e)
        }
    }

    /**
     * Handles replay.
     * 处理重播。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun replay(): Boolean {
        try {
            return mediaService?.replay() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "replay failed", e)
        }
        return false
    }

    /**
     * Pauses playback.
     * 暂停播放。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun pause(): Boolean {
        try {
            return mediaService?.pause() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "pause failed", e)
        }
        return false
    }

    /**
     * Resumes after pause without preparing again.
     * 暂停后继续播放，不重新 prepare。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun resume(): Boolean {
        try {
            return mediaService?.resume() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "resume failed", e)
        }
        return false
    }

    /**
     * Handles previous.
     * 处理上一首。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun prev(): Boolean {
        try {
            return mediaService?.prev() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "prev failed", e)
        }
        return false
    }

    /**
     * Handles next.
     * 处理下一首。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun next(): Boolean {
        try {
            return mediaService?.next() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "next failed", e)
        }
        return false
    }

    /**
     * Stops playback.
     * 停止播放。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun stop() {
        try {
            mediaService?.stop() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "stop failed", e)
        }
    }

    /**
     * Handles duration.
     * 处理时长。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int
     * @return 返回int
     */
    override fun duration(): Int {
        try {
            return mediaService?.duration() ?: 0
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "duration failed", e)
        }
        return 0
    }

    /**
     * Sets current music.
     * 设置当前歌曲。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return the resulting fun
     * @return 返回函数
     */
    override fun setCurMusic(music: Music) {
        try {
            mediaService?.setCurMusic(music) ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "setCurMusic failed", e)
        }
    }

    /**
     * Handles position.
     * 处理位置。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int
     * @return 返回int
     */
    override fun position(): Int {
        try {
            return mediaService?.position() ?: 0
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "position failed", e)
        }
        return 0
    }

    /**
     * Handles pending progress.
     * 处理待处理进度。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int
     * @return 返回int
     */
    override fun pendingProgress(): Int {
        try {
            return mediaService?.pendingProgress() ?: 0
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "pendingProgress failed", e)
        }
        return 0
    }

    /**
     * Handles seek to.
     * 处理跳转进度转为。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param progress target progress value
     * @param progress 目标进度值
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun seekTo(progress: Int): Boolean {
        try {
            return mediaService?.seekTo(progress) ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "seekTo failed", e)
        }
        return false
    }

    /**
     * Seek bar drag gate: pausing mid-drag does not flip state.
     * 进度条拖动门控：拖动过程中暂停不会翻转状态。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param seeking seeking (Boolean)
     * @param seeking 正在拖动进度（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun setSeeking(seeking: Boolean) {
        try {
            mediaService?.setSeeking(seeking)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "setSeeking failed", e)
        }
    }

    /**
     * Checks whether seeking.
     * 判断是否正在拖动进度。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return true when seeking holds
     * @return 当正在拖动进度成立时为 true
     */
    override fun isSeeking(): Boolean {
        try {
            return mediaService?.isSeeking() ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "isSeeking failed", e)
        }
        return false
    }

    /**
     * Refreshes playlist.
     * 刷新播放队列。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param playlist the list of songs
     * @param playlist 歌曲列表
     * @return the resulting fun
     * @return 返回函数
     */
    override fun refreshPlaylist(playlist: MutableList<Music>?) {
        try {
            mediaService?.refreshPlaylist(playlist)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "refreshPlaylist failed", e)
        }
    }

    /**
     * Removes from playlist.
     * 移除从播放队列。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    override fun removeFromPlaylist(music: Music?): Boolean {
        return try {
            mediaService?.removeFromPlaylist(music) ?: false
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "removeFromPlaylist failed", e)
            false
        }
    }

    /**
     * Sets bass boost.
     * 设置低音增强增强。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param strength boost strength
     * @param strength 增强强度
     * @return the resulting fun
     * @return 返回函数
     */
    override fun setBassBoost(strength: Int) {
        try {
            mediaService?.setBassBoost(strength)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "setBassBoost failed", e)
        }
    }

    /**
     * Sets equalizer.
     * 设置均衡器。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param bandLevels equalizer band levels
     * @param bandLevels 均衡器各频段增益
     * @return the resulting fun
     * @return 返回函数
     */
    override fun setEqualizer(bandLevels: IntArray) {
        try {
            mediaService?.setEqualizer(bandLevels)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "setEqualizer failed", e)
        }
    }

    /**
     * Returns equalizer freq.
     * 返回均衡器频率。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int array, or null when unavailable
     * @return 返回int array，不可用时为 null
     */
    override fun getEqualizerFreq(): IntArray? {
        try {
            return mediaService?.equalizerFreq
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "getEqualizerFreq failed", e)
        }
        return null
    }

    /**
     * Returns play state.
     * 返回播放状态。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int
     * @return 返回int
     */
    override fun getPlayState(): Int {
        try {
            return mediaService?.playState ?: 0
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "getPlayState failed", e)
        }
        return 0
    }

    /**
     * Returns play mode.
     * 返回播放模式。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int
     * @return 返回int
     */
    override fun getPlayMode(): Int {
        try {
            return mediaService?.playMode ?: -1
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "getPlayMode failed", e)
        }
        return 0
    }

    /**
     * Sets play mode.
     * 设置播放模式。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param mode the play mode to apply
     * @param mode 要应用的播放模式
     * @return the resulting fun
     * @return 返回函数
     */
    override fun setPlayMode(mode: Int) {
        try {
            mediaService?.playMode = mode
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "setPlayMode failed", e)
        }
    }

    /**
     * Returns current music ID.
     * 返回当前歌曲 ID。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting int
     * @return 返回int
     */
    override fun getCurMusicId(): Int {
        try {
            return mediaService?.curMusicId ?: -1
        } catch (e: Exception) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "getCurMusicId failed", e)
        }
        return -1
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
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun loadCurMusic(music: Music?): Boolean {
        try {
            return mediaService?.loadCurMusic(music) ?: false
        } catch (e: Exception) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "loadCurMusic failed", e)
        }
        return false
    }

    /**
     * Returns current music.
     * 返回当前歌曲。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting music, or null when unavailable
     * @return 返回歌曲，不可用时为 null
     */
    override fun getCurMusic(): Music? {
        try {
            return mediaService?.curMusic
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "getCurMusic failed", e)
        }
        return null
    }

    /**
     * Returns playlist.
     * 返回播放队列。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting mutable list music
     * @return 返回mutable list<music>
     */
    override fun getPlaylist(): MutableList<Music> {
        try {
            return mediaService?.playlist ?: arrayListOf()
        } catch (e: Exception) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "getPlaylist failed", e)
        }
        return arrayListOf()
    }

    /**
     * Checks whether playing.
     * 判断是否播放中。
     * @return true when playing holds
     * @return 当播放中成立时为 true
     */
    override fun isPlaying(): Boolean {
        return mediaService?.isPlaying ?: false
    }

    /**
     * Updates notification.
     * 更新通知栏。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param bitmap image content
     * @param bitmap 图片内容
     * @param title title text
     * @param title 标题文本
     * @param name display name
     * @param name 显示名称
     * @return the resulting fun
     * @return 返回函数
     */
    override fun updateNotification(bitmap: Bitmap, title: String, name: String) {
        try {
            mediaService?.updateNotification(bitmap, title, name)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "updateNotification failed", e)
        }
    }

    /**
     * Updates favorite.
     * 更新收藏。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param favorite favorite (Int)
     * @param favorite 收藏（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun updateFavorite(favorite: Int) {
        try {
            mediaService?.updateFavorite(favorite)
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "updateFavorite failed", e)
        }
    }

    /**
     * Cancels notification.
     * 取消通知栏。
     * Notes:
     * 说明：
     * - Crosses the AIDL boundary and degrades gracefully on RemoteException.
     * - 跨 AIDL 边界调用，遇到 RemoteException 时优雅降级。
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun cancelNotification() {
        try {
            mediaService?.cancelNotification()
        } catch (e: RemoteException) {
            // Log the failed remote call with its stack trace, then keep the existing fallback
            // 记录远程调用失败及堆栈，随后沿用已有的降级返回
            LogUtils.e("MediaManager", "cancelNotification failed", e)
        }
    }
}
