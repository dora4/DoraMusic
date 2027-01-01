/**
 * File: SimpleAudioPlayer.kt
 * 文件：SimpleAudioPlayer.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
 * 职责：带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import dora.util.LogUtils
import java.io.IOException

/**
 * Simple audio player that handles AudioFocus, for temporary playback; never added to the playlist.
 * 考虑了AudioFocus的简单音频播放器，用于临时播放音频，不会加入播放列表。
 *
 * Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
 * 带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
 * Main members: context, userPaused, mediaPlayer, audioManager, audioFocusListener, stateListener, completeListener, setOnStateChangeListener.
 * 主要成员：context、userPaused、mediaPlayer、audioManager、audioFocusListener、stateListener、completeListener、setOnStateChangeListener。
 * Key behavior: Drives the audio player or playback service; Manages audio focus and audio output routing.
 * 关键行为：驱动音频播放器或播放服务；管理音频焦点与音频输出路由。
 */
class SimpleAudioPlayer(private val context: Context) {

    /**
     * user paused: initialized to false.
     * 用户 paused：初始值为 false。
     */
    private var userPaused = false

    /**
     * media player: used by reset, setDataSource, prepareAsync; initialized to null; type MediaPlayer?.
     * 媒体播放器：被 reset、setDataSource、prepareAsync 使用；初始值为 null；类型为 MediaPlayer?。
     */
    private var mediaPlayer: MediaPlayer? = null

    /**
     * audio manager: used by requestAudioFocus.
     * 音频管理器：被 requestAudioFocus 使用。
     */
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /**
     * audio focus listener: initialized to SimpleAudioFocusChangeListener().
     * 音频音频焦点监听器：初始值为 SimpleAudioFocusChangeListener()。
     */
    private var audioFocusListener = SimpleAudioFocusChangeListener()

    /**
     * state listener: used by onPlay; initialized to null; type OnStateChangeListener?.
     * 状态监听器：被 onPlay 使用；初始值为 null；类型为 OnStateChangeListener?。
     */
    private var stateListener: OnStateChangeListener? = null
    /**
     * complete listener: used by onComplete; initialized to null; type OnPlayCompleteListener?.
     * complete 监听器：被 onComplete 使用；初始值为 null；类型为 OnPlayCompleteListener?。
     */
    private var completeListener: OnPlayCompleteListener? = null

    /**
     * Sets on state change listener.
     * 设置on 状态切换监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun setPlaybackStateChangeListener(listener: OnStateChangeListener) {
        this.stateListener = listener
    }

    /**
     * OnStateChangeListener — Media playback.
     * OnStateChangeListener — 媒体播放。
     * Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
     * 带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
     * Main members: onPlay, onPause, onStop.
     * 主要成员：onPlay、onPause、onStop。
     */
    interface OnStateChangeListener {
        /**
         * Callback for play.
         * 播放的回调。
         */
        fun onPlay()
        /**
         * Callback for pause.
         * 暂停的回调。
         */
        fun onPause()
        /**
         * Callback for stop.
         * 停止的回调。
         */
        fun onStop()
    }

    /**
     * Sets on play complete listener.
     * 设置on 播放 complete 监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun setPlaybackCompleteListener(listener: OnPlayCompleteListener) {
        this.completeListener = listener
    }

    /**
     * OnPlayCompleteListener — Media playback.
     * OnPlayCompleteListener — 媒体播放。
     * Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
     * 带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
     * Main members: onComplete.
     * 主要成员：onComplete。
     */
    interface OnPlayCompleteListener {
        /**
         * Callback for complete.
         * complete的回调。
         */
        fun onComplete()
    }

    /**
     * State — Data model.
     * State — 数据模型。
     * Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
     * 带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
     */
    // ===================== state machine =====================
    // ===================== 状态机 =====================
    private enum class State {
        IDLE,
        PREPARING,
        PLAYING,
        PAUSED,
        /**
         * enum_entry — Media playback.
         * enum_entry — 媒体播放。
         * Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
         * 带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
         */
        STOPPED
    }

    /**
     * state: initialized to State.IDLE.
     * 状态：初始值为 State.IDLE。
     */
    private var state = State.IDLE
    /**
     * is playing: initialized to false.
     * 判断播放中：初始值为 false。
     */
    private var isPlaying = false

    /**
     * Checks whether playing.
     * 判断是否播放中。
     * @return true when playing holds
     * @return 当播放中成立时为 true
     */
    fun isPlaying(): Boolean {
        return state == State.PLAYING && mediaPlayer?.isPlaying == true
    }

    /**
     * Requests focus.
     * 请求音频焦点。
     * Notes:
     * 说明：
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    // ===================== audio focus =====================
    // ===================== 音频焦点 =====================
    private fun requestFocus(): Boolean {
        val result = audioManager.requestAudioFocus(
            audioFocusListener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN
        )
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    /**
     * Plays by URL.
     * 播放按 URL。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     */
    // ===================== play URL =====================
    // ===================== 播放 URL =====================
    fun playByUrl(url: String) {
        if (!requestFocus()) return
        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            }
            mediaPlayer?.reset()
            state = State.PREPARING
            mediaPlayer?.setDataSource(url)
            mediaPlayer?.prepareAsync()
            mediaPlayer?.setOnPreparedListener {
                it.start()
                state = State.PLAYING
                stateListener?.onPlay()
                isPlaying = true
            }
            mediaPlayer?.setOnCompletionListener {
                completeListener?.onComplete()
                state = State.STOPPED
                isPlaying = false
            }
        } catch (e: IllegalArgumentException) {
            // Invalid or unsupported URL: release the half-built player before surfacing the failure
            // URL 无效或不受支持：先释放构建到一半的播放器，再记录失败
            LogUtils.e("SimpleAudioPlayer", "playByUrl rejected by player: $url", e)
            releaseMediaPlayer()
        } catch (e: IOException) {
            // Network or codec source failed to open
            // 网络或解码数据源打开失败
            LogUtils.e("SimpleAudioPlayer", "playByUrl IO error: $url", e)
            releaseMediaPlayer()
        }
    }

    /**
     * Plays by URI.
     * 播放按 URI。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param uri URI (Uri)
     * @param uri URI 参数（类型 Uri）
     */
    fun playFromUri(uri: Uri) {
        if (!requestFocus()) return
        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            }
            mediaPlayer?.reset()
            state = State.PREPARING
            mediaPlayer?.setDataSource(context, uri)
            mediaPlayer?.prepareAsync()
            mediaPlayer?.setOnPreparedListener {
                it.start()
                state = State.PLAYING
                stateListener?.onPlay()
                isPlaying = true
            }
            mediaPlayer?.setOnCompletionListener {
                completeListener?.onComplete()
                state = State.STOPPED
                isPlaying = false
            }
        } catch (e: SecurityException) {
            // App lacks read permission for this URI
            // 应用没有该 URI 的读取权限
            LogUtils.e("SimpleAudioPlayer", "playByUri permission denied: $uri", e)
            releaseMediaPlayer()
        } catch (e: IOException) {
            // URI source failed to open
            // URI 数据源打开失败
            LogUtils.e("SimpleAudioPlayer", "playByUri IO error: $uri", e)
            releaseMediaPlayer()
        } catch (e: Exception) {
            // Catch unexpected player failures so the caller does not crash
            // 捕获播放器的非预期失败，避免调用方崩溃
            LogUtils.e("SimpleAudioPlayer", "playByUri failed: $uri", e)
            releaseMediaPlayer()
        }
    }

    /**
     * Plays by raw ID.
     * 播放按 raw ID。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param rawId raw ID (Int)
     * @param rawId raw ID 参数（类型 Int）
     */
    // ===================== play built-in file =====================
    // ===================== 播放内置文件 =====================
    fun playFromRawResource(rawId: Int) {
        if (!requestFocus()) return
        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            }
            mediaPlayer?.reset()
            val afd = context.resources.openRawResourceFd(rawId)
            mediaPlayer?.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mediaPlayer?.prepareAsync()
            mediaPlayer?.setOnPreparedListener {
                it.start()
                state = State.PLAYING
                isPlaying = true
            }
            mediaPlayer?.setOnCompletionListener {
                state = State.STOPPED
                isPlaying = false
            }
        } catch (e: Exception) {
            // Raw resource missing or unsupported
            // raw 资源不存在或格式不支持
            LogUtils.e("SimpleAudioPlayer", "playByRawId failed: $rawId", e)
            releaseMediaPlayer()
        }
    }

    /**
     * Plays the target.
     * 播放目标。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     */
    fun play(source: String) {
        if (source.startsWith("content://")) {
            playFromUri(Uri.parse(source))
        } else {
            playByUrl(source)
        }
    }

    /**
     * Pauses playback.
     * 暂停播放。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     */
    // ===================== pause =====================
    // ===================== 暂停 =====================
    fun pause() {
        try {
            mediaPlayer?.let {
                if (state == State.PLAYING) {
                    it.pause()
                    state = State.PAUSED
                    stateListener?.onPause()
                    isPlaying = false
                    // user paused
                    // 用户主动暂停
                    userPaused = true
                }
            }
        } catch (e: Exception) {
            // Pause may race with completion; keep the current state and only log
            // 暂停可能与播放完成竞争，保持当前状态并仅记录日志
            LogUtils.e("SimpleAudioPlayer", "pause failed", e)
        }
    }

    /**
     * Resumes playback.
     * 继续播放。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     */
    // ===================== resume =====================
    // ===================== 恢复 =====================
    fun resume() {
        try {
            mediaPlayer?.let {
                if (state == State.PAUSED) {
                    if (!requestFocus()) return
                    it.start()
                    state = State.PLAYING
                    isPlaying = true
                    // user resumed
                    // 用户主动恢复播放
                    userPaused = false
                }
            }
        } catch (e: IllegalStateException) {
            // Player was released or reset between the state check and start()
            // 在状态检查与 start() 之间，播放器被释放或重置
            LogUtils.e("SimpleAudioPlayer", "resume failed", e)
        }
    }

    /**
     * Closes the current target.
     * 关闭当前目标。
     */
    // ===================== stop and release =====================
    // ===================== 停止并释放 =====================
    fun close() {
        releaseMediaPlayer()
    }

    /**
     * Releases player.
     * 释放播放器。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (e: Exception) {
            // stop() throws when the player is already idle or released
            // 播放器已处于空闲或已释放状态时 stop() 会抛异常
            LogUtils.w("SimpleAudioPlayer", "stop before release failed", e)
        }

        try {
            mediaPlayer?.release()
        } catch (e: Exception) {
            // Release errors leave nothing else to clean up; the reference is dropped below
            // 释放失败也无其他可清理的内容，下面直接丢弃引用
            LogUtils.w("SimpleAudioPlayer", "release player failed", e)
        }
        // Give the audio focus back so other apps can resume playback
        // 归还音频焦点，让其它应用可以恢复播放
        try {
            audioManager.abandonAudioFocus(audioFocusListener)
        } catch (e: Exception) {
            // Focus request may already be gone; playback is still cleaned up
            // 焦点请求可能已失效，播放器资源仍会完成清理
            LogUtils.w("SimpleAudioPlayer", "abandon audio focus failed", e)
        }
        mediaPlayer = null
        state = State.IDLE
        stateListener?.onStop()
        isPlaying = false
    }

    /**
     * SimpleAudioFocusChangeListener — Media playback.
     * SimpleAudioFocusChangeListener — 媒体播放。
     * Lightweight player with audio focus management: plays sound effects or network audio without joining the playlist, keeping an idle/playing/paused/stopped state machine and focus callbacks.
     * 带音频焦点管理的轻量播放器：用于临时播放音效/网络音频而不加入播放列表，维护空闲/播放/暂停/停止状态机与焦点变化回调。
     * Main members: SimpleAudioFocusChangeListener, onAudioFocusChange.
     * 主要成员：SimpleAudioFocusChangeListener、onAudioFocusChange。
     * Key behavior: Manages audio focus and audio output routing.
     * 关键行为：管理音频焦点与音频输出路由。
     */
    // ===================== audio focus listener =====================
    // ===================== 音频焦点监听 =====================
    private inner class SimpleAudioFocusChangeListener :
        AudioManager.OnAudioFocusChangeListener {

        /**
         * Callback for audio focus change.
         * 音频音频焦点切换的回调。
         * Notes:
         * 说明：
         * - Manages audio focus and audio output routing.
         * - 管理音频焦点与音频输出路由。
         * @param focusChange focus change (Int)
         * @param focusChange 音频焦点切换（Int）
         * @return the resulting fun
         * @return 返回函数
         */
        override fun onAudioFocusChange(focusChange: Int) {
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    pause()
                    // system pause, not a user action
                    // 系统暂停，不是用户操作
                    userPaused = false
                }
                AudioManager.AUDIOFOCUS_GAIN -> {
                    // Restores only the state of what was playing before the system interruption
                    // 只恢复“系统打断前正在播放”的状态
                    if (!userPaused && state == State.PAUSED) {
                        resume()
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS -> {
                    pause()
                    userPaused = false
                }
            }
        }
    }
}