package site.doramusic.app.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.doramusic.app.conf.AppConfig
import java.util.Random

/**
 * 播放模式与索引推进的状态机测试。
 *
 * 覆盖 MusicControl 里最容易回归、又最难手点验证的分支：
 * 列表循环跨首尾、顺序播放在两端停住、单曲循环原地重播、随机索引的取值域、
 * 以及未知模式一律不播放。
 */
class PlaylistNavigatorTest {

    private val size = 5
    private val random = Random(42) // 固定种子，保证用例可复现

    // ---- reviseIndex ----

    @Test
    fun `索引越界时折回两端`() {
        assertEquals(4, PlaylistNavigator.reviseIndex(-1, size))
        assertEquals(0, PlaylistNavigator.reviseIndex(size, size))
        assertEquals(2, PlaylistNavigator.reviseIndex(2, size))
    }

    @Test
    fun `空列表时索引折回 0`() {
        assertEquals(0, PlaylistNavigator.reviseIndex(-1, 0))
        assertEquals(0, PlaylistNavigator.reviseIndex(0, 0))
    }

    // ---- next ----

    @Test
    fun `列表循环下末首的下一首回到首首`() {
        assertEquals(0, PlaylistNavigator.nextTarget(
            AppConfig.MPM_PLAYLIST_LOOP, size - 1, size, random
        ))
    }

    @Test
    fun `顺序播放在末首停住`() {
        assertEquals(PlaylistNavigator.STAY, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, size - 1, size, random
        ))
    }

    @Test
    fun `顺序播放在中间正常前进`() {
        assertEquals(3, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 2, size, random
        ))
    }

    @Test
    fun `单曲循环原地重播`() {
        assertEquals(PlaylistNavigator.STAY, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SINGLE_TRACK_LOOP, 3, size, random
        ))
        assertEquals(PlaylistNavigator.STAY, PlaylistNavigator.prevTarget(
            AppConfig.MPM_SINGLE_TRACK_LOOP, 3, size, random
        ))
    }

    // ---- prev ----

    @Test
    fun `列表循环下首首的上一首回到末首`() {
        assertEquals(size - 1, PlaylistNavigator.prevTarget(
            AppConfig.MPM_PLAYLIST_LOOP, 0, size, random
        ))
    }

    @Test
    fun `顺序播放在首首停住`() {
        assertEquals(PlaylistNavigator.STAY, PlaylistNavigator.prevTarget(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 0, size, random
        ))
    }

    // ---- 随机 ----

    @Test
    fun `随机模式下目标索引始终落在列表范围内`() {
        repeat(200) {
            val index = PlaylistNavigator.nextTarget(
                AppConfig.MPM_SHUFFLE_PLAYBACK, 2, size, random
            )
            assertTrue("index=$index 越界", index in 0 until size)
        }
    }

    @Test
    fun `随机模式下空列表回落到 0`() {
        assertEquals(0, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SHUFFLE_PLAYBACK, 0, 0, random
        ))
    }

    @Test
    fun `randomIndex 对空列表返回 -1`() {
        assertEquals(-1, PlaylistNavigator.randomIndex(0, random))
    }

    // ---- 非法模式 ----

    @Test
    fun `未知播放模式返回 INVALID MODE`() {
        assertEquals(PlaylistNavigator.INVALID_MODE, PlaylistNavigator.nextTarget(999, 0, size, random))
        assertEquals(PlaylistNavigator.INVALID_MODE, PlaylistNavigator.prevTarget(999, 0, size, random))
    }
}