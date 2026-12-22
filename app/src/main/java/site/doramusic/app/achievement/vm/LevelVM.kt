package site.doramusic.app.achievement.vm

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * 等级卡模型。progress 是「升到下一级」的完成度（当前点/下一级门槛），0f..1f，直接绑进度条。
 */
data class LevelVM(
    val level: Int = 1,
    val name: String = "",
    val points: Int = 0,
    val nextThreshold: Int = 50,
    val progress: Float = 0f,
) {
    val levelText: String get() = GlobalContext.get().getString(R.string.ach_level_prefix, level)
    val thresholdText: String get() = GlobalContext.get().getString(R.string.ach_level_threshold_format, points, nextThreshold)

    companion object {
        private val NAME_RES = intArrayOf(
            R.string.ach_level_name_1, R.string.ach_level_name_2, R.string.ach_level_name_3,
            R.string.ach_level_name_4, R.string.ach_level_name_5, R.string.ach_level_name_6,
            R.string.ach_level_name_7, R.string.ach_level_name_8, R.string.ach_level_name_9,
            R.string.ach_level_name_10,
        )

        fun placeholder() = LevelVM(name = nameOf(1))

        fun nameOf(level: Int): String {
            val res = NAME_RES.getOrElse(level - 1) { NAME_RES.last() }
            return GlobalContext.get().getString(res)
        }
    }
}
