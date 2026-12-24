package site.doramusic.app.media

import site.doramusic.app.conf.AppConfig
import java.util.Random

/**
 * 播放控制的纯逻辑策略：进度钳制、按 id 定位、播完切歌决策、秒播基线判定。
 * 无 Android 依赖，便于纯 JVM 单元测试。
 */
object PlaybackControlPolicy {

    /** 冷启动秒播阈值（毫秒），≤ 该值视为达标。 */
    const val COLD_START_THRESHOLD_MS = 1500L

    /**
     * 把拖动进度百分比钳制到 [0, 100]。
     */
    fun reviseSeekValue(percent: Int): Int = when {
        percent < 0 -> 0
        percent > 100 -> 100
        else -> percent
    }

    /**
     * 按 songId 在播放列表中定位下标。
     * 列表为 null / 空 / 找不到 / id 非法 均返回 -1。
     */
    fun seekPosById(list: List<LibraryScanPolicy.Track>?, songId: Int): Int {
        if (list == null || list.isEmpty() || songId < 0) return -1
        for (i in list.indices) {
            if (list[i].songId == songId) return i
        }
        return -1
    }

    /**
     * 一首歌播完后，按播放模式决定下一首下标。
     *
     * @param mode        当前播放模式（AppConfig.MPM_*）
     * @param curIndex    当前下标
     * @param size        列表长度
     * @param random      随机源（随机播放模式用，便于测试注入固定种子）
     * @return 下一首下标；[PlaylistNavigator.STAY] 表示原地停住/重播，不切歌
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
     * 冷启动耗时是否达到秒播基线（≤ [COLD_START_THRESHOLD_MS]）。负数视为不达标。
     */
    fun isColdStartFastEnough(elapsedMs: Long): Boolean =
        elapsedMs in 0..COLD_START_THRESHOLD_MS
}
