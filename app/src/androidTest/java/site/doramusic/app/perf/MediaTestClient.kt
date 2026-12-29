/**
 * File: MediaTestClient.kt
 * 文件：MediaTestClient.kt
 * Package: site.doramusic.app.perf
 * 包名：site.doramusic.app.perf
 * Responsibility: Helper client for performance tests: feeds test WAVs from TestAudioFactory into playback and offers conditional polling helpers (waitUntil/waitUntilPlayable) to observe playback state asynchronously.
 * 职责：性能测试辅助客户端：基于 TestAudioFactory 灌入测试 WAV 并起播，提供条件轮询等待（waitUntil/waitUntilPlayable）以异步观测播放状态。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.perf

import android.content.Context
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.TestAudioFactory
import site.doramusic.app.db.Music
import java.io.File

/**
 * MediaManager helper client for performance tests:
 * 性能测试用的 MediaManager 辅助客户端：
 * - Generates a test WAV, feeds it into the playlist and starts playback
 * - 生成测试 WAV 并灌进播放列表起播
 * - Poll until the condition holds
 * - 轮询等待条件成立
 *
 * Helper client for performance tests: feeds test WAVs from TestAudioFactory into playback and offers conditional polling helpers (waitUntil/waitUntilPlayable) to observe playback state asynchronously.
 * 性能测试辅助客户端：基于 TestAudioFactory 灌入测试 WAV 并起播，提供条件轮询等待（waitUntil/waitUntilPlayable）以异步观测播放状态。
 * Main members: POLL_INTERVAL_MS, playTestWav, f1, f2, list, playByPath, waitUntil, deadline.
 * 主要成员：POLL_INTERVAL_MS、playTestWav、f1、f2、list、playByPath、waitUntil、deadline。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running; Drives the audio player or playback service.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行；驱动音频播放器或播放服务。
 */
object MediaTestClient {

    /** Default polling interval (ms) */
    /** 默认轮询间隔（毫秒） */
    private const val POLL_INTERVAL_MS = 50L

    /**
     * Generates 2 test WAVs, refreshes them into the MediaManager playlist and starts from index 0.
     * 生成 2 首测试 WAV，刷新到 MediaManager 播放列表并从第 0 首起播。
     * @param tag file name prefix, keeps artifacts of different test cases from overwriting each other
     * @param tag 文件名前缀，避免不同用例产物互相覆盖
     * @return current playlist
     * @return 当前播放列表
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun playTestWav(context: Context, tag: String): List<Music> {
        val f1 = TestAudioFactory.createWav(context, "${tag}_1.wav", 2, 440.0)
        val f2 = TestAudioFactory.createWav(context, "${tag}_2.wav", 2, 660.0)
        val list = listOf(
            TestAudioFactory.musicOf(9001, f1),
            TestAudioFactory.musicOf(9002, f2)
        )
        MediaManager.refreshPlaylist(list.toMutableList())
        MediaManager.setPlayMode(AppConfig.MPM_PLAYLIST_LOOP)
        MediaManager.play(0)
        return list
    }

    /**
     * Builds a Music for a single file path and starts playback.
     * 生成单文件路径对应的 Music 并起播。
     * Note: MediaManager.playByPath returns Unit in AIDL,
     * 注意：MediaManager.playByPath 在 AIDL 中返回 Unit，
     * Changed here to wait for the playing/preparing state before returning a Boolean, for assertions.
     * 这里改为「调用后等待进入播放/准备态」再返回 Boolean，供断言使用。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param file the target file
     * @param file 目标文件
     * @param songId MediaStore id of the song
     * @param songId 歌曲在 MediaStore 中的 ID
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun playByPath(context: Context, file: File, songId: Int = 9500): Boolean {
        val list = listOf(TestAudioFactory.musicOf(songId, file))
        MediaManager.refreshPlaylist(list.toMutableList())
        MediaManager.playByPath(file.absolutePath)
        return waitUntilPlayable(3000)
    }

    /**
     * Polls until [condition] holds, at most [timeoutMs].
     * 轮询等待 [condition] 成立，最多 [timeoutMs]。
     * @return whether the condition held before timeout
     * @return 是否在超时前成立
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     */
    fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            try {
                Thread.sleep(POLL_INTERVAL_MS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return condition()
            }
        }
        return condition()
    }

    /**
     * Whether currently in the playing state
     * 当前是否处于播放状态
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return true when playing holds
     * @return 当播放中成立时为 true
     */
    fun isPlaying(): Boolean = MediaManager.getPlayState() == AppConfig.MPS_PLAYING

    /**
     * Waits for the playing state (including PREPARE), making assertions after consecutive skips possible
     * 等待进入播放状态（含 PREPARE），便于在连续切歌后做断言
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param timeoutMs timeout ms collection
     * @param timeoutMs 超时 ms集合
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun waitUntilPlayable(timeoutMs: Long = 3000): Boolean = waitUntil(timeoutMs) {
        val st = MediaManager.getPlayState()
        st == AppConfig.MPS_PLAYING || st == AppConfig.MPS_PREPARE
    }
}
