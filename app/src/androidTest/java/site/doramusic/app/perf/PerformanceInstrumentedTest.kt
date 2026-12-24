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
 * 性能与稳定性基线（Instrumented）：
 *  - 秒播：起播到进入播放态耗时
 *  - 长时播放内存增长
 *  - 连续切歌稳定性
 *  - 损坏音频文件自动跳过、不崩溃
 */
@RunWith(AndroidJUnit4::class)
class PerformanceInstrumentedTest {

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context: Context = inst.targetContext

    @Before
    fun setUp() {
        TestAudioFactory.grantMediaPermissions()
    }

    @Test
    fun `起播耗时秒播基线不超过_3_秒`() {
        val list = MediaTestClient.playTestWav(context, "perf_cold")
        MediaManager.stop()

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

    @Test
    fun `持续播放期间内存增长在基线内`() {
        MediaTestClient.playTestWav(context, "perf_mem")
        val before = currentPssKb()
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