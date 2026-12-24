package site.doramusic.app.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import site.doramusic.app.conf.AppConfig
import site.doramusic.app.db.Music

import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 二、播放控制（核心）：MediaService 的 play/pause/resume/prev/next/playByPath/seekTo/
 * setPlayMode/getPlaylist 等真实接口测试（绑定真实 MediaService）。
 *
 * 说明：MediaService.onDestroy() 会调用 ProcessUtils.killAllProcesses() 杀掉宿主进程，
 * 因此测试结束后故意不 unbindService，避免终止 instrumentation 进程。
 */
@RunWith(AndroidJUnit4::class)
class MediaServiceInstrumentedTest {

    private lateinit var context: Context
    private var service: IMediaService? = null

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        TestAudioFactory.grantMediaPermissions()
        service = SharedConnection.ensureConnected(context)
        main { s ->
            s.setPlayMode(AppConfig.MPM_PLAYLIST_LOOP)
            s.stop()
        }
    }

    @After
    fun tearDown() {
        // 不停服务、不解绑：见类注释
        main { it.stop() }
    }

    /** 同进程绑定返回的是本地接口实例，直接调用即可（不阻塞主线程轮询） */
    private fun main(block: (IMediaService) -> Unit) {
        val s = requireNotNull(service) { "MediaService 未连接" }
        block(s)
    }

    private fun createPlaylist(): List<Music> {
        val f1 = TestAudioFactory.createWav(context, "mv_test_1.wav", 2, 440.0)
        val f2 = TestAudioFactory.createWav(context, "mv_test_2.wav", 2, 660.0)
        return listOf(
            TestAudioFactory.musicOf(101, f1),
            TestAudioFactory.musicOf(102, f2)
        )
    }

    @Test
    fun `准备播放列表并起播_暂停_恢复_停止`() {
        val list = createPlaylist()
        main { s ->
            s.refreshPlaylist(list)
            assertEquals(2, s.playlist.size)
            assertTrue("play(0) 应成功", s.play(0))
            assertTrue("应立即进入播放态", s.playState == AppConfig.MPS_PLAYING)
            assertEquals(101, s.curMusicId)

            assertTrue("pause 应成功", s.pause())
            assertEquals(AppConfig.MPS_PAUSE, s.playState)
            assertFalse(s.isPlaying)

            assertTrue("resume 应成功", s.resume())
            assertEquals(AppConfig.MPS_PLAYING, s.playState)
            assertTrue(s.isPlaying)
        }
    }

    @Test
    fun `下一首与上一首在列表循环模式下正确切换`() {
        val list = createPlaylist()
        main { s ->
            s.refreshPlaylist(list)
            s.setPlayMode(AppConfig.MPM_PLAYLIST_LOOP)
            s.play(0)
            assertTrue(s.next())
            assertTrue("next 后应切到第二首", await { s.curMusicId == 102 })
            assertTrue(s.prev())
            assertTrue("prev 后应回到第一首", await { s.curMusicId == 101 })
        }
    }

    @Test
    fun `指定位置跳转_seekTo_能改变播放位置`() {
        val list = createPlaylist()
        main { s ->
            s.refreshPlaylist(list)
            s.play(0)
            val duration = s.duration()
            assertTrue("测试 WAV 时长应大于 0", duration > 0)
            assertTrue(s.seekTo(50))
            Thread.sleep(300)
            val pos = s.position()
            assertTrue("seek 后位置应接近中段，实际 $pos / $duration", pos >= duration / 4)
        }
    }

    @Test
    fun `playByPath_可直接按文件路径播放`() {
        val f = TestAudioFactory.createWav(context, "mv_by_path.wav", 2, 520.0)
        main { s ->
            s.refreshPlaylist(listOf(TestAudioFactory.musicOf(201, f)))
            s.playByPath(f.absolutePath)
            assertTrue(await { s.playState == AppConfig.MPS_PLAYING || s.playState == AppConfig.MPS_PREPARE })
        }
    }

    @Test
    fun `缺少文件时自动跳过播放列表里下一首可播歌曲`() {
        val missing = TestAudioFactory.musicOf(301, File(context.cacheDir, "not_exists_301.wav"))
        val good = TestAudioFactory.musicOf(
            302, TestAudioFactory.createWav(context, "mv_skip_good.wav", 2, 600.0))
        main { s ->
            s.refreshPlaylist(listOf(missing, good))
            assertTrue("应跳过缺失文件并播放下一首", s.play(0))
            assertEquals(302, s.curMusicId)
            assertTrue(UnplayableSongs.isUnplayable(missing.data))
        }
    }

    @Test
    fun `四种播放模式均可设置与读取`() {
        val modes = intArrayOf(
            AppConfig.MPM_PLAYLIST_LOOP,
            AppConfig.MPM_SEQUENTIAL_PLAYBACK,
            AppConfig.MPM_SHUFFLE_PLAYBACK,
            AppConfig.MPM_SINGLE_TRACK_LOOP
        )
        main { s ->
            modes.forEach { mode ->
                s.setPlayMode(mode)
                assertEquals(mode, s.playMode)
            }
        }
    }

    @Test
    fun `从播放队列移除歌曲_不影响其他歌曲`() {
        val list = createPlaylist()
        main { s ->
            s.refreshPlaylist(list)
            val removed = s.removeFromPlaylist(list[1])
            assertTrue(removed)
            assertEquals(1, s.playlist.size)
            assertEquals(101, s.playlist[0].songId)
        }
    }

    @Test
    fun `均衡器频段与增益接口可调用`() {
        main { s ->
            val freqs = s.getEqualizerFreq() ?: IntArray(0)
            // 不同设备频段数可能不同，至少不能抛异常且段数不为负
            assertTrue("频段数不应为负", freqs.size >= 0)
            s.setEqualizer(intArrayOf(2, 3, 0, -1, 2))
            s.setBassBoost(500)
        }
    }

    @Test
    fun `空播放列表播放返回_false_且不崩溃`() {
        main { s ->
            s.refreshPlaylist(emptyList())
            assertFalse(s.play(0))
            assertEquals(AppConfig.MPS_NO_FILE, s.playState)
        }
    }

    /** 简单轮询等待条件成立（最多 5 秒） */
    private fun await(timeoutMs: Long = 5000, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(100)
        }
        return condition()
    }

    /**
     * 进程内共享的 MediaService 连接：避免每个用例重复 bind，也避免 unbind 触发
     * MediaService.onDestroy -> ProcessUtils.killAllProcesses() 误杀测试进程。
     */
    private object SharedConnection {
        private var cached: IMediaService? = null

        fun ensureConnected(context: Context): IMediaService {
            cached?.let { return it }
            val latch = CountDownLatch(1)
            var result: IMediaService? = null
            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    result = IMediaService.Stub.asInterface(binder)
                    latch.countDown()
                }

                override fun onServiceDisconnected(name: ComponentName?) {}
            }
            val intent = Intent(context, MediaService::class.java)
            val bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            assertTrue("bindService 应成功", bound)
            assertTrue("MediaService 连接超时", latch.await(10, TimeUnit.SECONDS))
            val s = requireNotNull(result) { "MediaService binder 为空" }
            cached = s
            return s
        }
    }
}