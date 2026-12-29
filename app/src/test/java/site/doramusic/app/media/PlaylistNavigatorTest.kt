/**
 * File: PlaylistNavigatorTest.kt
 * 文件：PlaylistNavigatorTest.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Unit tests for the playlist index state machine covering wrap-around, empty lists, list loop/sequential/single/shuffle modes and all unknown-mode branches.
 * 职责：播放列表索引推进状态机单元测试：覆盖越界折回、空列表、列表循环/顺序/单曲/随机模式以及未知模式的全部边界分支。
 * Role: JVM unit test
 * 角色：JVM 单元测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.doramusic.app.conf.AppConfig
import java.util.Random

/**
 * State machine tests for play modes and index advance.
 * 播放模式与索引推进的状态机测试。
 *
 * Covers the branches in MusicControl that regress most easily and are hardest to verify by hand:
 * 覆盖 MusicControl 里最容易回归、又最难手点验证的分支：
 * loop wrap-around, in-order stopping at both ends, single-repeat replay in place, shuffle index range,
 * 列表循环跨首尾、顺序播放在两端停住、单曲循环原地重播、随机索引的取值域、
 * and unknown modes never start playback.
 * 以及未知模式一律不播放。
 *
 * Unit tests for the playlist index state machine covering wrap-around, empty lists, list loop/sequential/single/shuffle modes and all unknown-mode branches.
 * 播放列表索引推进状态机单元测试：覆盖越界折回、空列表、列表循环/顺序/单曲/随机模式以及未知模式的全部边界分支。
 * Main members: size, random, index.
 * 主要成员：size、random、index。
 */
class PlaylistNavigatorTest {

    /**
     * size: used by reviseIndex, prevTarget, nextTarget; initialized to 5.
     * 大小：被 reviseIndex、prevTarget、nextTarget 使用；初始值为 5。
     */
    private val size = 5
    /**
     * random: used by randomIndex, nextTarget; initialized to Random(42).
     * 随机：被 randomIndex、nextTarget 使用；初始值为 Random(42)。
     */
    private val random = Random(42) // fixed seed so the test case is reproducible

    // ---- reviseIndex ----
    // ---- 修正索引 ----

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `索引越界时折回两端`() {
        assertEquals(4, PlaylistNavigator.reviseIndex(-1, size))
        assertEquals(0, PlaylistNavigator.reviseIndex(size, size))
        assertEquals(2, PlaylistNavigator.reviseIndex(2, size))
    }

    /**
     * Handles 0.
     * 处理空列表时索引折回 0。
     */
    @Test
    fun `空列表时索引折回 0`() {
        assertEquals(0, PlaylistNavigator.reviseIndex(-1, 0))
        assertEquals(0, PlaylistNavigator.reviseIndex(0, 0))
    }

    // ---- next ----
    // ---- 下一个 ----

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `列表循环下末首的下一首回到首首`() {
        assertEquals(0, PlaylistNavigator.nextTarget(
            AppConfig.MPM_PLAYLIST_LOOP, size - 1, size, random
        ))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `顺序播放在末首停住`() {
        assertEquals(PlaylistNavigator.STAY, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, size - 1, size, random
        ))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `顺序播放在中间正常前进`() {
        assertEquals(3, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 2, size, random
        ))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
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
    // ---- 上一个 ----

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `列表循环下首首的上一首回到末首`() {
        assertEquals(size - 1, PlaylistNavigator.prevTarget(
            AppConfig.MPM_PLAYLIST_LOOP, 0, size, random
        ))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `顺序播放在首首停住`() {
        assertEquals(PlaylistNavigator.STAY, PlaylistNavigator.prevTarget(
            AppConfig.MPM_SEQUENTIAL_PLAYBACK, 0, size, random
        ))
    }

    // ---- shuffle ----
    // ---- 随机 ----

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `随机模式下目标索引始终落在列表范围内`() {
        repeat(200) {
            val index = PlaylistNavigator.nextTarget(
                AppConfig.MPM_SHUFFLE_PLAYBACK, 2, size, random
            )
            assertTrue("index=$index 越界", index in 0 until size)
        }
    }

    /**
     * Handles 0.
     * 处理随机模式下空列表回落到 0。
     */
    @Test
    fun `随机模式下空列表回落到 0`() {
        assertEquals(0, PlaylistNavigator.nextTarget(
            AppConfig.MPM_SHUFFLE_PLAYBACK, 0, 0, random
        ))
    }

    /**
     * Handles random index 1.
     * 处理随机索引对空列表返回-1。
     */
    @Test
    fun `randomIndex 对空列表返回 -1`() {
        assertEquals(-1, PlaylistNavigator.randomIndex(0, random))
    }

    // ---- invalid mode ----
    // ---- 非法模式 ----

    /**
     * Handles invalid mode.
     * 处理未知播放模式返回 invalid 模式。
     */
    @Test
    fun `未知播放模式返回 INVALID MODE`() {
        assertEquals(PlaylistNavigator.INVALID_MODE, PlaylistNavigator.nextTarget(999, 0, size, random))
        assertEquals(PlaylistNavigator.INVALID_MODE, PlaylistNavigator.prevTarget(999, 0, size, random))
    }
}