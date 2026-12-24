package site.doramusic.app.media

import site.doramusic.app.conf.AppConfig
import java.util.Random

/**
 * 播放模式下的索引推进状态机。
 *
 * 返回值约定：
 *  - [STAY]        原地重播 / 停住，不切歌
 *  - [INVALID_MODE] 未识别的播放模式，调用方应忽略
 *  - 其余 >= 0     目标索引
 */
object PlaylistNavigator {

    const val STAY = -2
    const val INVALID_MODE = -3

    /** 越界折回：负数取末首，越上界回首首；空列表恒为 0。 */
    fun reviseIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return when {
            index < 0 -> size - 1
            index >= size -> 0
            else -> index
        }
    }

    fun nextTarget(mode: Int, current: Int, size: Int, random: Random): Int =
        target(mode, current, size, random, forward = true)

    fun prevTarget(mode: Int, current: Int, size: Int, random: Random): Int =
        target(mode, current, size, random, forward = false)

    private fun target(mode: Int, current: Int, size: Int, random: Random, forward: Boolean): Int {
        if (size <= 0) {
            // 空列表：随机模式回落到 0，其余模式同样无处可去
            return if (mode == AppConfig.MPM_SHUFFLE_PLAYBACK) 0 else STAY
        }
        return when (mode) {
            AppConfig.MPM_SINGLE_TRACK_LOOP -> STAY

            AppConfig.MPM_PLAYLIST_LOOP -> {
                val step = if (forward) 1 else -1
                reviseIndex(current + step, size)
            }

            AppConfig.MPM_SEQUENTIAL_PLAYBACK -> {
                val next = current + if (forward) 1 else -1
                if (next in 0 until size) next else STAY
            }

            AppConfig.MPM_SHUFFLE_PLAYBACK -> randomIndex(size, random)

            else -> INVALID_MODE
        }
    }

    /** 随机取一个索引；空列表返回 -1。 */
    fun randomIndex(size: Int, random: Random): Int =
        if (size <= 0) -1 else random.nextInt(size)
}