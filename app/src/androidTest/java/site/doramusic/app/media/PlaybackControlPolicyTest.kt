package site.doramusic.app.media

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

import site.doramusic.app.conf.AppConfig

import java.util.Random

/**
 * 二、播放控制（核心）：
 *  - 播放/暂停/上下曲/进度拖动/指定位置跳转
 *  - 启动秒播性能基线
 *  - 四种播放模式下「播完自动切下一首」行为
 */
class PlaybackControlPolicyTest {

    private val random = Random(7)

    private fun playlist(size: Int) = (1..size).map {
        LibraryScanPolicy.Track(it, "歌曲$it", "歌手", "专辑", "/music")
    }

    @Test
    fun `进度拖动百分比被钳制到 0 到 100`() {
        assertEquals(0, PlaybackControlPolicy.reviseSeekValue(-100))
        assertEquals(0, PlaybackControlPolicy.reviseSeekValue(0))
        assertEquals(45, PlaybackControlPolicy.reviseSeekValue(45))
        assertEquals(100, PlaybackControlPolicy.reviseSeekValue(100))
        assertEquals(100, PlaybackControlPolicy.reviseSeekValue(999))
    }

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

    @Test
    fun `列表循环播完末首自动回首首`() {
        assertEquals(0, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_PLAYLIST_LOOP, 4, 5, random))
    }

    @Test
    fun `顺序播放播完末首停住不再切歌`() {
        assertEquals(PlaylistNavigator.STAY, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 4, 5, random))
        assertEquals(2, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 1, 5, random))
    }

    @Test
    fun `单曲循环播完原地重播`() {
        assertEquals(PlaylistNavigator.STAY, PlaybackControlPolicy.targetAfterCompletion(
            AppConfig.MPM_SINGLE_TRACK_LOOP, 2, 5, random))
    }

    @Test
    fun `随机播放播完切到合法范围内的索引`() {
        repeat(100) {
            val idx = PlaybackControlPolicy.targetAfterCompletion(
                AppConfig.MPM_SHUFFLE_PLAYBACK, 2, 5, random)
            assertTrue("index=$idx 越界", idx in 0 until 5)
        }
    }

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

    @Test
    fun `秒播基线判定冷启动耗时阈值`() {
        assertTrue(PlaybackControlPolicy.isColdStartFastEnough(0))
        assertTrue(PlaybackControlPolicy.isColdStartFastEnough(800))
        assertTrue(PlaybackControlPolicy.isColdStartFastEnough(1500))
        assertFalse(PlaybackControlPolicy.isColdStartFastEnough(1501))
        assertFalse(PlaybackControlPolicy.isColdStartFastEnough(-1))
    }
}