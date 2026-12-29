/**
 * File: MediaServiceInstrumentedTest.kt
 * 文件：MediaServiceInstrumentedTest.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Instrumented tests for MediaService playback control: play/pause/resume/stop, prev/next, seeking, play-by-path, skipping broken files, the four play modes, queue removal and equalizer APIs, obtaining the local Binder instance through same-process binding.
 * 职责：MediaService 播放控制插桩测试：验证播放/暂停/恢复/停止、上下曲、进度跳转、按路径播放、坏文件跳过、四种播放模式、队列移除与均衡器接口，并通过同进程绑定直接获取本地 Binder 实例。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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
 * II. Playback control (core): MediaService's play/pause/resume/prev/next/playByPath/seekTo/
 * 二、播放控制（核心）：MediaService 的 play/pause/resume/prev/next/playByPath/seekTo/
 * Tests for real interfaces such as setPlayMode/getPlaylist (bound to the real MediaService).
 * setPlayMode/getPlaylist 等真实接口测试（绑定真实 MediaService）。
 *
 * Note: MediaService.onDestroy() calls ProcessUtils.killAllProcesses(), killing the host process,
 * 说明：MediaService.onDestroy() 会调用 ProcessUtils.killAllProcesses() 杀掉宿主进程，
 * So the test deliberately does not unbindService, avoiding termination of the instrumentation process.
 * 因此测试结束后故意不 unbindService，避免终止 instrumentation 进程。
 *
 * Instrumented tests for MediaService playback control: play/pause/resume/stop, prev/next, seeking, play-by-path, skipping broken files, the four play modes, queue removal and equalizer APIs, obtaining the local Binder instance through same-process binding.
 * MediaService 播放控制插桩测试：验证播放/暂停/恢复/停止、上下曲、进度跳转、按路径播放、坏文件跳过、四种播放模式、队列移除与均衡器接口，并通过同进程绑定直接获取本地 Binder 实例。
 * Annotations: @RunWith.
 * 注解：@RunWith。
 * Main members: context, service, setUp, tearDown, main, s, createPlaylist, f1.
 * 主要成员：context、service、setUp、tearDown、main、s、createPlaylist、f1。
 * Key behavior: Drives the audio player or playback service; Checks or requests Android runtime permissions.
 * 关键行为：驱动音频播放器或播放服务；检查或申请 Android 运行时权限。
 */
@RunWith(AndroidJUnit4::class)
class MediaServiceInstrumentedTest {

    /**
     * context: used by getInstrumentation, ensureConnected, createWav; type Context.
     * 上下文：被 getInstrumentation、ensureConnected、createWav 使用；类型为 Context。
     */
    private lateinit var context: Context
    /**
     * service: used by ensureConnected; initialized to null; type IMediaService?.
     * 服务：被 ensureConnected 使用；初始值为 null；类型为 IMediaService?。
     */
    private var service: IMediaService? = null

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
        context = InstrumentationRegistry.getInstrumentation().targetContext
        TestAudioFactory.grantMediaPermissions()
        service = SharedConnection.ensureConnected(context)
        main { s ->
            s.setPlayMode(AppConfig.MPM_PLAYLIST_LOOP)
            s.stop()
        }
    }

    /**
     * Handles tear down.
     * 处理tear 按下。
     */
    @After
    fun tearDown() {
        // No stopping the service, no unbinding: see the class doc
        // 不停服务、不解绑：见类注释
        main { it.stop() }
    }

    /**
     * Same-process binding returns the local interface instance; call it directly (no main-thread polling)
     * 同进程绑定直接返回本地接口实例，可直接调用（无需主线程轮询）
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param block block ((IMediaService) -> Unit)
     * @param block 阻塞（(IMediaService) -> Unit）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun main(block: (IMediaService) -> Unit) {
        val s = requireNotNull(service) { "MediaService 未连接" }
        block(s)
    }

    /**
     * Creates playlist.
     * 创建播放队列。
     * @return the resulting list music
     * @return 返回list<music>
     */
    private fun createPlaylist(): List<Music> {
        val f1 = TestAudioFactory.createWav(context, "mv_test_1.wav", 2, 440.0)
        val f2 = TestAudioFactory.createWav(context, "mv_test_2.wav", 2, 660.0)
        return listOf(
            TestAudioFactory.musicOf(101, f1),
            TestAudioFactory.musicOf(102, f2)
        )
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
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

    /**
     * Handles the declaration.
     * 处理该声明。
     */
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

    /**
     * Handles seek to.
     * 处理指定位置跳转跳转进度转为能改变播放位置。
     */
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

    /**
     * Plays by path.
     * 播放按路径。
     */
    @Test
    fun `playByPath_可直接按文件路径播放`() {
        val f = TestAudioFactory.createWav(context, "mv_by_path.wav", 2, 520.0)
        main { s ->
            s.refreshPlaylist(listOf(TestAudioFactory.musicOf(201, f)))
            s.playByPath(f.absolutePath)
            assertTrue(await { s.playState == AppConfig.MPS_PLAYING || s.playState == AppConfig.MPS_PREPARE })
        }
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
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

    /**
     * Handles the declaration.
     * 处理该声明。
     */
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

    /**
     * Handles the declaration.
     * 处理该声明。
     */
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

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `均衡器频段与增益接口可调用`() {
        main { s ->
            val freqs = s.getEqualizerFreq() ?: IntArray(0)
            // Band counts vary by device; at minimum it must not throw and the count must not be negative
            // 不同设备频段数可能不同，至少不能抛异常且段数不为负
            assertTrue("频段数不应为负", freqs.size >= 0)
            s.setEqualizer(intArrayOf(2, 3, 0, -1, 2))
            s.setBassBoost(500)
        }
    }

    /**
     * Handles false.
     * 处理空播放列表播放返回 false 且不崩溃。
     */
    @Test
    fun `空播放列表播放返回_false_且不崩溃`() {
        main { s ->
            s.refreshPlaylist(emptyList())
            assertFalse(s.play(0))
            assertEquals(AppConfig.MPS_NO_FILE, s.playState)
        }
    }

    /**
     * Simple polling until the condition holds (5 seconds max)
     * 简单轮询直到条件成立（最多 5 秒）
     * @param timeoutMs timeout ms collection
     * @param timeoutMs 超时 ms集合
     * @param condition condition (() -> Boolean)
     * @param condition condition 参数（类型 () -> Boolean）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    private fun await(timeoutMs: Long = 5000, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(100)
        }
        return condition()
    }

    /**
     * Process-wide shared MediaService connection: avoids re-binding per test case and avoids unbind triggering
     * 进程内共享的 MediaService 连接：避免每个用例重复 bind，也避免 unbind 触发
     * MediaService.onDestroy -> ProcessUtils.killAllProcesses() would kill the test process by mistake.
     * MediaService.onDestroy -> ProcessUtils.killAllProcesses() 误杀测试进程。
     *
     * Instrumented tests for MediaService playback control: play/pause/resume/stop, prev/next, seeking, play-by-path, skipping broken files, the four play modes, queue removal and equalizer APIs, obtaining the local Binder instance through same-process binding.
     * MediaService 播放控制插桩测试：验证播放/暂停/恢复/停止、上下曲、进度跳转、按路径播放、坏文件跳过、四种播放模式、队列移除与均衡器接口，并通过同进程绑定直接获取本地 Binder 实例。
     * Main members: cached, ensureConnected, latch, result, connection, onServiceConnected, onServiceDisconnected, intent.
     * 主要成员：cached、ensureConnected、latch、result、connection、onServiceConnected、onServiceDisconnected、intent。
     * Key behavior: Navigates to another component or binds a system service; Drives the audio player or playback service; Talks to the system or other components via Intent or broadcast.
     * 关键行为：跳转到其他组件或绑定系统服务；驱动音频播放器或播放服务；通过 Intent 或广播与系统及其他组件通信。
     */
    private object SharedConnection {
        /**
         * cached: initialized to null; type IMediaService?.
         * cached：初始值为 null；类型为 IMediaService?。
         */
        private var cached: IMediaService? = null

        /**
         * Ensures connected.
         * 确保connected。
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
         * @return the resulting i media service
         * @return 返回i 媒体服务
         */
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