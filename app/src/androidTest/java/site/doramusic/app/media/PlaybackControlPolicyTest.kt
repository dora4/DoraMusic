/**
 * File: PlaybackControlPolicyTest.kt
 * 文件：PlaybackControlPolicyTest.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: JVM unit tests for PlaybackControlPolicy covering progress clamp boundaries, lookup by id, end-of-song switching under the four play modes and the instant-play threshold check.
 * 职责：PlaybackControlPolicy 的 JVM 单元测试，覆盖进度钳制边界、按 id 定位、四种播放模式下的播完切歌与秒播阈值判定。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

import site.doramusic.app.conf.AppConfig

import java.util.Random

/**
 * II. Playback control (core):
 * 二、播放控制（核心）：
 * - Play/pause, previous/next, progress dragging, seek to a given position
 * - 播放/暂停/上下曲/进度拖动/指定位置跳转
 * - Instant-play startup performance baseline
 * - 启动秒播性能基线
 * - Auto-advance-to-next behavior in the four play modes
 * - 四种播放模式下「播完自动切下一首」行为
 *
 * JVM unit tests for PlaybackControlPolicy covering progress clamp boundaries, lookup by id, end-of-song switching under the four play modes and the instant-play threshold check.
 * PlaybackControlPolicy 的 JVM 单元测试，覆盖进度钳制边界、按 id 定位、四种播放模式下的播完切歌与秒播阈值判定。
 * Main members: random, playlist, list, idx, target.
 * 主要成员：random、playlist、list、idx、target。
 */
class PlaybackControlPolicyTest {

    /**
     * random: used by targetAfterCompletion; initialized to Random(7).
     * 随机：被 targetAfterCompletion 使用；初始值为 Random(7)。
     */
    private val random = Random(7)

    /**
     * Handles playlist.
     * 处理播放队列。
     * @param size number of elements
     * @param size 元素数量
     * @return the resulting fun
     * @return 返回函数
     */
    private fun playlist(size: Int) = (1..size).map {
        LibraryScanPolicy.Track(it, "歌曲$it", "歌手", "专辑", "/music")
    }

    /**
     * Handles 0 100.
     * 处理进度拖动百分比被钳制到 0 到 100。
     */
    @Test
    fun `进度拖动百分比被钳制到 0 到 100`() {
        assertEquals(0, PlaybackControlPolicy.reviseSeekValue(-100))
        assertEquals(0, PlaybackControlPolicy.reviseSeekValue(0))
        assertEquals(45, PlaybackControlPolicy.reviseSeekValue(45))
        assertEquals(100, PlaybackControlPolicy.reviseSeekValue(100))
        assertEquals(100, PlaybackControlPolicy.reviseSeekValue(999))
    }

    /**
     * Handles song ID 1.
     * 处理指定位置跳转按歌曲 ID 定位空表与-1 安全返回。
     */
    @Test
    fun `指定位置跳转按 songId 定位 空表与 -1 安全返回`() {
        val list = playlist(5)
        assertEquals(0, PlaybackControlPolicy.seekPosById(list, 1))
        assertEquals(3, PlaybackControlPolicy.seekPosById(list, 4))
        assertEquals(-1, PlaybackControlPolicy.seekPosById(list, 99))
        assertEquals(-1, PlaybackControlPolicy.seekPosById(list, -1))
        assertEquals(-1, PlaybackControlPolicy.seekPosById(null, 1))
        assertEquals(-1, PlaybackControlPolicy.seekPosById(emptyList(), 1))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `列表循环播完末首自动回首首`() {
        assertEquals(0, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_PLAYLIST_LOOP, 4, 5, random))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `顺序播放播完末首停住不再切歌`() {
        assertEquals(PlaylistNavigator.STAY, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 4, 5, random))
        assertEquals(2, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 1, 5, random))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `单曲循环播完原地重播`() {
        assertEquals(PlaylistNavigator.STAY, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_SINGLE_TRACK_LOOP, 2, 5, random))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `随机播放播完切到合法范围内的索引`() {
        repeat(100) {
            val idx = PlaybackControlPolicy.targetAfterCompletion(
                AppConfig.MPM_SHUFFLE_PLAYBACK, 2, 5, random)
            assertTrue("index=$idx 越界", idx in 0 until 5)
        }
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `空播放列表四种模式均不触发切歌`() {
        for (mode in intArrayOf(
            AppConfig.MPM_PLAYLIST_LOOP, AppConfig.MPM_SEQUENTIAL_PLAYBACK,
            AppConfig.MPM_SINGLE_TRACK_LOOP, AppConfig.MPM_SHUFFLE_PLAYBACK
        )) {
            val target = PlaybackControlPolicy.targetAfterCompletion(mode, 0, 0, random)
            assertTrue("mode=$mode", target == PlaylistNavigator.STAY || target == 0)
        }
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `秒播基线判定冷启动耗时阈值`() {
        assertTrue(PlaybackControlPolicy.isColdStartFastEnough(0))
        assertTrue(PlaybackControlPolicy.isColdStartFastEnough(800))
        assertTrue(PlaybackControlPolicy.isColdStartFastEnough(1500))
        assertFalse(PlaybackControlPolicy.isColdStartFastEnough(1501))
        assertFalse(PlaybackControlPolicy.isColdStartFastEnough(-1))
    }
}