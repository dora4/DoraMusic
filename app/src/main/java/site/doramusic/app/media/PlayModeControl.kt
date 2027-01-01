/**
 * File: PlayModeControl.kt
 * 文件：PlayModeControl.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Play mode UI control: switches between list loop, sequential, single repeat and shuffle, syncing button icons and hint text.
 * 职责：播放模式 UI 控制：在列表循环/顺序/单曲/随机间切换，同步按钮图标与提示文案。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.Context
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import dora.util.ToastUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis

/**
 * Controller for music play modes.
 * 音乐播放模式的控制类。
 *
 * Play mode UI control: switches between list loop, sequential, single repeat and shuffle, syncing button icons and hint text.
 * 播放模式 UI 控制：在列表循环/顺序/单曲/随机间切换，同步按钮图标与提示文案。
 * Main members: context, scope, refreshButtonStatus, changePlayMode.
 * 主要成员：context、scope、refreshButtonStatus、changePlayMode。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Drives the audio player or playback service.
 * 关键行为：通过协程/调度器执行，避免占用主线程；驱动音频播放器或播放服务。
 */
class PlayModeControl(private val context: Context) : AppConfig {

    /**
     * scope: used by report.
     * 作用域：被 report 使用。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Releases the coroutine scope used by tracking requests.
     * 释放用于埋点请求的协程作用域。
     * Called when the owning player page or bottom bar is disposed.
     * 当所属播放页或底部控制条释放时调用。
     * @return the resulting fun
     * @return 返回函数
     */
    fun dispose() {
        // Cancel pending tracking requests so the context is not retained
        // 取消在途埋点请求，避免继续持有 context
        scope.cancel()
    }

    /**
     * Refresh the button state.
     * 刷新按钮的状态。
     *
     * @param playModeBtn
     * 播放模式按钮
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    fun refreshButtonEnabledStatus(playModeBtn: ImageButton) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (MediaManager.playMode) {
            // list loop
            // 列表循环
            AppConfig.MPM_PLAYLIST_LOOP -> {
                playModeBtn.setImageResource(R.drawable.ic_playmode_list_loop)
            }
            // single repeat
            // 单曲循环
            AppConfig.MPM_SINGLE_TRACK_LOOP -> {
                playModeBtn.setImageResource(R.drawable.ic_playmode_single_loop)
            }
            // shuffle
            // 随机播放
            AppConfig.MPM_SHUFFLE_PLAYBACK -> {
                playModeBtn.setImageResource(R.drawable.ic_playmode_random)
            }
            // sequential
            // 顺序播放
            AppConfig.MPM_SEQUENTIAL_PLAYBACK -> {
                playModeBtn.setImageResource(R.drawable.ic_playmode_order)
            }
        }
    }

    /**
     * Change the play mode.
     * 改变播放模式。
     *
     * @param playModeBtn
     * 播放模式按钮
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     */
    fun cyclePlayMode(playModeBtn: ImageButton) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (MediaManager.playMode) {
            // list loop -> sequential
            // 列表循环 -> 顺序播放
            AppConfig.MPM_PLAYLIST_LOOP -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "player",
                        "from" to "playlist loop",
                        "to" to "sequential playback",
                    )
                )
                playModeBtn.setImageResource(R.drawable.ic_playmode_order)
                MediaManager.playMode = AppConfig.MPM_SEQUENTIAL_PLAYBACK
                ToastUtils.showShort(context.getString(R.string.sequential_playback))
            }
            // sequential -> shuffle
            // 顺序播放 -> 随机播放
            AppConfig.MPM_SEQUENTIAL_PLAYBACK -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "player",
                        "from" to "sequential playback",
                        "to" to "shuffle playback",
                    )
                )
                playModeBtn.setImageResource(R.drawable.ic_playmode_random)
                MediaManager.playMode = AppConfig.MPM_SHUFFLE_PLAYBACK
                ToastUtils.showShort(context.getString(R.string.shuffle_playback))
            }
            // shuffle -> single repeat
            // 随机播放 -> 单曲循环
            AppConfig.MPM_SHUFFLE_PLAYBACK -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "player",
                        "from" to "shuffle playback",
                        "to" to "single track loop",
                    )
                )
                playModeBtn.setImageResource(R.drawable.ic_playmode_single_loop)
                MediaManager.playMode = AppConfig.MPM_SINGLE_TRACK_LOOP
                ToastUtils.showShort(context.getString(R.string.single_track_loop))
            }
            // single repeat -> list loop
            // 单曲循环 -> 列表循环
            AppConfig.MPM_SINGLE_TRACK_LOOP -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "player",
                        "from" to "single track loop",
                        "to" to "playlist loop",
                    )
                )
                playModeBtn.setImageResource(R.drawable.ic_playmode_list_loop)
                MediaManager.playMode = AppConfig.MPM_PLAYLIST_LOOP
                ToastUtils.showShort(context.getString(R.string.playlist_loop))
            }
        }
        AchHelper.onPlayModeChanged(context)
    }

    /**
     * Get the image for a play mode.
     * 获取播放模式的图片。
     *
     * @param playMode
     * 播放模式
     * @return
     * 返回值
     */
    fun getPlayModeImage(playMode: Int): Int {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (playMode) {
            AppConfig.MPM_PLAYLIST_LOOP -> return R.drawable.ic_playmode_list_loop
            AppConfig.MPM_SEQUENTIAL_PLAYBACK -> return R.drawable.ic_playmode_order
            AppConfig.MPM_SHUFFLE_PLAYBACK -> return R.drawable.ic_playmode_random
            AppConfig.MPM_SINGLE_TRACK_LOOP -> return R.drawable.ic_playmode_single_loop
        }
        throw IllegalArgumentException("无效的播放模式")
    }

    /**
     * Handles print play mode.
     * 处理print 播放模式。
     * @param playMode the play mode
     * @param playMode 播放模式
     * @return the resulting string
     * @return 返回string
     */
    fun printPlayMode(playMode: Int): String {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (playMode) {
            AppConfig.MPM_PLAYLIST_LOOP -> return context.getString(R.string.playlist_loop)
            AppConfig.MPM_SEQUENTIAL_PLAYBACK -> return context.getString(R.string.sequential_playback)
            AppConfig.MPM_SHUFFLE_PLAYBACK -> return context.getString(R.string.shuffle_playback)
            AppConfig.MPM_SINGLE_TRACK_LOOP -> return context.getString(R.string.single_track_loop)
        }
        return ""
    }

    /**
     * Changes play mode.
     * 更改播放模式。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param textView text view (TextView)
     * @param textView 文本视图（TextView）
     * @param imageView image view (ImageView)
     * @param imageView image 视图（ImageView）
     */
    fun cyclePlayMode(textView: TextView, imageView: ImageView) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (MediaManager.playMode) {
            // list loop -> sequential
            // 列表循环 -> 顺序播放
            AppConfig.MPM_PLAYLIST_LOOP -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                            "source" to "quick",
                            "from" to "playlist loop",
                            "to" to "sequential playback",
                        )
                )
                textView.text = context.getString(R.string.sequential_playback)
                MediaManager.playMode = AppConfig.MPM_SEQUENTIAL_PLAYBACK
                imageView.setImageResource(R.drawable.ic_playmode_order)
            }
            // sequential -> shuffle
            // 顺序播放 -> 随机播放
            AppConfig.MPM_SEQUENTIAL_PLAYBACK -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "quick",
                        "from" to "sequential playback",
                        "to" to "shuffle playback",
                    )
                )
                textView.text = context.getString(R.string.shuffle_playback)
                imageView.setImageResource(R.drawable.ic_playmode_random)
                MediaManager.playMode = AppConfig.MPM_SHUFFLE_PLAYBACK
            }
            // shuffle -> single repeat
            // 随机播放 -> 单曲循环
            AppConfig.MPM_SHUFFLE_PLAYBACK -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "quick",
                        "from" to "shuffle playback",
                        "to" to "single track loop",
                    )
                )
                textView.text = context.getString(R.string.single_track_loop)
                imageView.setImageResource(R.drawable.ic_playmode_single_loop)
                MediaManager.playMode = AppConfig.MPM_SINGLE_TRACK_LOOP
            }
            // single repeat -> list loop
            // 单曲循环 -> 列表循环
            AppConfig.MPM_SINGLE_TRACK_LOOP -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CHANGE_PLAY_MODE,
                    mapOf(
                        "source" to "quick",
                        "from" to "single track loop",
                        "to" to "playlist loop",
                    )
                )
                textView.text = context.getString(R.string.playlist_loop)
                imageView.setImageResource(R.drawable.ic_playmode_list_loop)
                MediaManager.playMode = AppConfig.MPM_PLAYLIST_LOOP
            }
        }
        AchHelper.onPlayModeChanged(context)
    }
}
