/**
 * File: PlaylistNavigator.kt
 * 文件：PlaylistNavigator.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Play-mode driven playlist index state machine defining STAY/INVALID results and handling wrap-around, list loop, sequential, single-repeat and shuffle modes.
 * 职责：播放模式驱动的播放列表索引推进状态机，约定 STAY/INVALID 等返回值，处理越界折回、列表循环、顺序、单曲与随机模式。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import site.doramusic.app.conf.AppConfig
import java.util.Random

/**
 * Index advance state machine for each play mode.
 * 播放模式下的索引推进状态机。
 *
 * Return value conventions:
 * 返回值约定：
 * - [STAY]        replay in place / stay, do not switch songs
 * - [STAY]        原地重播 / 停住，不切歌
 * - [INVALID_MODE] unrecognized play mode, callers should ignore it
 * - [INVALID_MODE] 未识别的播放模式，调用方应忽略
 * - otherwise >= 0     target index
 * - 其余 >= 0     目标索引
 *
 * Play-mode driven playlist index state machine defining STAY/INVALID results and handling wrap-around, list loop, sequential, single-repeat and shuffle modes.
 * 播放模式驱动的播放列表索引推进状态机，约定 STAY/INVALID 等返回值，处理越界折回、列表循环、顺序、单曲与随机模式。
 * Main members: STAY, INVALID_MODE, reviseIndex, nextTarget, prevTarget, target, step, next.
 * 主要成员：STAY、INVALID_MODE、reviseIndex、nextTarget、prevTarget、target、step、next。
 */
object PlaylistNavigator {

    /**
     * stay: immutable constant; initialized to -2.
     * stay：不可变常量；初始值为 -2。
     */
    const val STAY = -2
    /**
     * invalid mode: immutable constant; initialized to -3.
     * invalid 模式：不可变常量；初始值为 -3。
     */
    const val INVALID_MODE = -3

    /**
     * Out-of-range wrap: negatives go to the last song, above the upper bound to the first; an empty list always yields 0.
     * 越界回绕：负数落到最后一首，超出上界回到第一首；空列表始终返回 0。
     * @param index index of the item
     * @param index 条目在列表中的索引
     * @param size number of elements
     * @param size 元素数量
     * @return the resulting int
     * @return 返回int
     */
    fun reviseIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return when {
            index < 0 -> size - 1
            index >= size -> 0
            else -> index
        }
    }

    /**
     * Handles next target.
     * 处理下一首目标。
     * @param mode the play mode to apply
     * @param mode 要应用的播放模式
     * @param current current (Int)
     * @param current 当前（Int）
     * @param size number of elements
     * @param size 元素数量
     * @param random random (Random)
     * @param random 随机（Random）
     * @return the resulting int
     * @return 返回int
     */
    fun nextTarget(mode: Int, current: Int, size: Int, random: Random): Int =
        target(mode, current, size, random, forward = true)

    /**
     * Handles previous target.
     * 处理上一首目标。
     * @param mode the play mode to apply
     * @param mode 要应用的播放模式
     * @param current current (Int)
     * @param current 当前（Int）
     * @param size number of elements
     * @param size 元素数量
     * @param random random (Random)
     * @param random 随机（Random）
     * @return the resulting int
     * @return 返回int
     */
    fun prevTarget(mode: Int, current: Int, size: Int, random: Random): Int =
        target(mode, current, size, random, forward = false)

    /**
     * Handles target.
     * 处理目标。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param mode the play mode to apply
     * @param mode 要应用的播放模式
     * @param current current (Int)
     * @param current 当前（Int）
     * @param size number of elements
     * @param size 元素数量
     * @param random random (Random)
     * @param random 随机（Random）
     * @param forward forward (Boolean)
     * @param forward forward 参数（类型 Boolean）
     * @return the resulting int
     * @return 返回int
     */
    private fun target(mode: Int, current: Int, size: Int, random: Random, forward: Boolean): Int {
        if (size <= 0) {
            // Empty list: shuffle falls back to 0 and other modes have nowhere to go either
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

    /**
     * Picks a random index; returns -1 for an empty list.
     * 随机选取一个索引；列表为空时返回 -1。
     * @param size number of elements
     * @param size 元素数量
     * @param random random (Random)
     * @param random 随机（Random）
     * @return the resulting int
     * @return 返回int
     */
    fun randomIndex(size: Int, random: Random): Int =
        if (size <= 0) -1 else random.nextInt(size)
}