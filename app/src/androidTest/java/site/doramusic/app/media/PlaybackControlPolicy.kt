/**
 * File: PlaybackControlPolicy.kt
 * 文件：PlaybackControlPolicy.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Pure-logic playback control policy (no Android dependency): clamps dragged progress percentages, resolves the target position by songId, decides the next song after playback ends, and checks the cold-start instant-play baseline.
 * 职责：播放控制的纯逻辑策略（无 Android 依赖）：拖动进度百分比钳制、按 songId 定位待播位置、播完后的切歌决策以及冷启动秒播基线判定。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import site.doramusic.app.conf.AppConfig
import java.util.Random

/**
 * Pure logic policy for playback control: progress clamping, lookup by id, next-song decision, instant-play baseline check.
 * 播放控制的纯逻辑策略：进度钳制、按 id 定位、播完切歌决策、秒播基线判定。
 * No Android dependency, convenient for pure JVM unit tests.
 * 无 Android 依赖，便于纯 JVM 单元测试。
 *
 * Pure-logic playback control policy (no Android dependency): clamps dragged progress percentages, resolves the target position by songId, decides the next song after playback ends, and checks the cold-start instant-play baseline.
 * 播放控制的纯逻辑策略（无 Android 依赖）：拖动进度百分比钳制、按 songId 定位待播位置、播完后的切歌决策以及冷启动秒播基线判定。
 * Main members: COLD_START_THRESHOLD_MS, reviseSeekValue, seekPosById, targetAfterCompletion, isColdStartFastEnough.
 * 主要成员：COLD_START_THRESHOLD_MS、reviseSeekValue、seekPosById、targetAfterCompletion、isColdStartFastEnough。
 */
object PlaybackControlPolicy {

    /** Cold-start instant-play threshold (ms); <= this value counts as passing. */
    /** 冷启动秒播阈值（毫秒），≤ 该值视为达标。 */
    const val COLD_START_THRESHOLD_MS = 1500L

    /**
     * Clamp the dragged progress percentage to [0, 100].
     * 把拖动进度百分比钳制到 [0, 100]。
     *
     * @param percent percent (Int)
     * @param percent percent 参数（类型 Int）
     * @return the resulting int
     * @return 返回int
     */
    fun reviseSeekValue(percent: Int): Int = when {
        percent < 0 -> 0
        percent > 100 -> 100
        else -> percent
    }

    /**
     * Finds the index of songId in the playlist.
     * 按 songId 在播放列表中定位下标。
     * Returns -1 when the list is null / empty / not found / the id is invalid.
     * 列表为 null / 空 / 找不到 / id 非法 均返回 -1。
     *
     * @param list list (List<LibraryScanPolicy.Track>?)
     * @param list 列表（List<LibraryScanPolicy.Track>?）
     * @return the resulting int
     * @return 返回int
     */
    fun seekPosById(list: List<LibraryScanPolicy.Track>?, songId: Int): Int {
        if (list == null || list.isEmpty() || songId < 0) return -1
        for (i in list.indices) {
            if (list[i].songId == songId) return i
        }
        return -1
    }

    /**
     * Computes the next index according to the play mode after a song finishes.
     * 一首歌播完后，按播放模式决定下一首下标。
     *
     * @param mode        current play mode (AppConfig.MPM_*)
     * @param mode        当前播放模式（AppConfig.MPM_*）
     * @param curIndex    current index
     * @param curIndex    当前下标
     * @param size        list length
     * @param size        列表长度
     * @param random      random source (used by shuffle mode, allows tests to inject a fixed seed)
     * @param random      随机源（随机播放模式用，便于测试注入固定种子）
     * @return index of the next song; [PlaylistNavigator.STAY] means stay/replay in place without switching
     * @return 下一首下标；[PlaylistNavigator.STAY] 表示原地停住/重播，不切歌
     *
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     */
    fun targetAfterCompletion(
        mode: Int,
        curIndex: Int,
        size: Int,
        random: Random
    ): Int {
        if (size <= 0) return PlaylistNavigator.STAY
        return when (mode) {
            AppConfig.MPM_SINGLE_TRACK_LOOP -> PlaylistNavigator.STAY
            AppConfig.MPM_SEQUENTIAL_PLAYBACK ->
                if (curIndex + 1 < size) curIndex + 1 else PlaylistNavigator.STAY
            AppConfig.MPM_SHUFFLE_PLAYBACK ->
                if (size <= 1) 0 else random.nextInt(size)
            AppConfig.MPM_PLAYLIST_LOOP ->
                if (curIndex + 1 < size) curIndex + 1 else 0
            else -> PlaylistNavigator.STAY
        }
    }

    /**
     * Whether cold-start time meets the instant-play baseline (<= [COLD_START_THRESHOLD_MS]). Negative values count as failing.
     * 冷启动耗时是否达到秒播基线（≤ [COLD_START_THRESHOLD_MS]）。负数视为不达标。
     *
     * @param elapsedMs elapsed ms collection
     * @param elapsedMs elapsed ms集合
     * @return true when cold start fast enough holds
     * @return 当冷启动启动 fast enough成立时为 true
     */
    fun isColdStartFastEnough(elapsedMs: Long): Boolean =
        elapsedMs in 0..COLD_START_THRESHOLD_MS
}
