/**
 * File: PerformanceInstrumentedTest.kt
 * 文件：PerformanceInstrumentedTest.kt
 * Package: site.doramusic.app.perf
 * 包名：site.doramusic.app.perf
 * Responsibility: Performance and stability baseline tests: verifies cold-start instant play within 3 seconds, controlled PSS memory growth during long playback, 20 consecutive song switches without crashing, and automatic skipping of corrupted audio.
 * 职责：性能与稳定性基线插桩测试：校验冷启动秒播 <=3 秒、长时播放 PSS 内存增长受控、连续切歌 20 次不崩溃以及损坏音频自动跳过。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.perf

import android.content.Context
import android.os.Debug
import android.os.SystemClock

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry

import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith

import site.doramusic.app.conf.AppConfig
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.TestAudioFactory

import java.io.File

/**
 * Performance and stability baselines (instrumented):
 * 性能与稳定性基线（Instrumented）：
 * - Instant play: time from playback start to the playing state
 * - 秒播：起播到进入播放态耗时
 * - Memory growth during long playback
 * - 长时播放内存增长
 * - Stability of repeated song switching
 * - 连续切歌稳定性
 * - Corrupted audio files are skipped automatically without crashing
 * - 损坏音频文件自动跳过、不崩溃
 *
 * Performance and stability baseline tests: verifies cold-start instant play within 3 seconds, controlled PSS memory growth during long playback, 20 consecutive song switches without crashing, and automatic skipping of corrupted audio.
 * 性能与稳定性基线插桩测试：校验冷启动秒播 <=3 秒、长时播放 PSS 内存增长受控、连续切歌 20 次不崩溃以及损坏音频自动跳过。
 * Annotations: @RunWith.
 * 注解：@RunWith。
 * Main members: inst, context, setUp, list, start, playing, elapsed, before.
 * 主要成员：inst、context、setUp、list、start、playing、elapsed、before。
 * Key behavior: Drives the audio player or playback service; Checks or requests Android runtime permissions.
 * 关键行为：驱动音频播放器或播放服务；检查或申请 Android 运行时权限。
 */
@RunWith(AndroidJUnit4::class)
class PerformanceInstrumentedTest {

    /**
     * inst: used by getInstrumentation.
     * inst：被 getInstrumentation 使用。
     */
    private val inst = InstrumentationRegistry.getInstrumentation()
    /**
     * context: used by playTestWav, createWav; initialized to inst.targetContext; type Context.
     * 上下文：被 playTestWav、createWav 使用；初始值为 inst.targetContext；类型为 Context。
     */
    private val context: Context = inst.targetContext

    /**
     * Sets up.
     * 设置抬起。
     * Notes:
     * 说明：
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     */
    @Before
    fun setUp() {
        TestAudioFactory.grantMediaPermissions()
    }

    /**
     * Handles 3.
     * 处理起播耗时秒播基线不超过 3 秒。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    @Test
    fun `起播耗时秒播基线不超过_3_秒`() {
        val list = MediaTestClient.playTestWav(context, "perf_cold")
        MediaManager.stop()

        // Restart timing from prepare to audible output
        // 重新从 prepare 到出声计时
        val start = SystemClock.elapsedRealtime()
        assertTrue(MediaManager.play(0))
        val playing = MediaTestClient.waitUntil(3000) {
            MediaManager.getPlayState() == AppConfig.MPS_PLAYING
        }
        val elapsed = SystemClock.elapsedRealtime() - start
        println("秒播基线：prepare->playing = ${elapsed}ms, playlist=${list.map { it.songId }}")
        assertTrue("应进入播放态", playing)
        assertTrue("起播耗时 ${elapsed}ms 超过 3 秒基线", elapsed <= 3000)
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `持续播放期间内存增长在基线内`() {
        MediaTestClient.playTestWav(context, "perf_mem")
        val before = currentPssKb()
        // Play for 6 seconds (a 2-second track looping)
        // 播放 6 秒（2 秒曲目循环播放）
        Thread.sleep(6000)
        val after = currentPssKb()
        val deltaKb = after - before
        println("内存基线：PSS before=${before}KB after=${after}KB delta=${deltaKb}KB")
        assertTrue(
            "播放 6 秒内存增长 ${deltaKb}KB 超过 64MB 基线",
            deltaKb < 64 * 1024
        )
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    @Test
    fun `连续切歌二十次不崩溃且保持播放态`() {
        MediaTestClient.playTestWav(context, "perf_switch")
        repeat(20) {
            MediaManager.next()
            Thread.sleep(50)
        }
        assertTrue(
            "连续切歌后仍应处于可播放/播放状态",
            MediaTestClient.waitUntil(3000) {
                MediaManager.getPlayState() == AppConfig.MPS_PLAYING ||
                    MediaManager.getPlayState() == AppConfig.MPS_PREPARE
            }
        )
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    @Test
    fun `损坏音频文件被跳过并继续播放下一首`() {
        val bad = File(context.cacheDir, "corrupted_audio.mp3").apply {
            writeBytes(ByteArray(4096) { (it * 31).toByte() })
        }
        val good = TestAudioFactory.createWav(context, "perf_good_after_bad.wav", 2, 700.0)
        val list = listOf(
            TestAudioFactory.musicOf(8101, bad),
            TestAudioFactory.musicOf(8102, good)
        )
        MediaManager.refreshPlaylist(list.toMutableList())
        MediaManager.setPlayMode(AppConfig.MPM_PLAYLIST_LOOP)
        assertTrue("应能播放（跳过损坏文件）", MediaManager.play(0))
        assertTrue(
            "损坏文件应被跳过，播放第二首",
            MediaTestClient.waitUntil(3000) { MediaManager.getCurMusicId() == 8102 }
        )
        assertEquals(8102, MediaManager.getCurMusicId())
    }

    /**
     * Handles current pss kb.
     * 处理当前 pss kb。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting long
     * @return 返回长按
     */
    private fun currentPssKb(): Long {
        return try {
            val info = Debug.MemoryInfo()
            Debug.getMemoryInfo(info)
            info.totalPss.toLong()
        } catch (_: Throwable) {
            val runtime = Runtime.getRuntime()
            (runtime.totalMemory() - runtime.freeMemory()) / 1024
        }
    }
}