/**
 * File: LevelVM.kt
 * 文件：LevelVM.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: Level card display model: progress is the completion ratio toward the next level (0f..1f) bound straight to the progress bar, plus level name resolution.
 * 职责：等级卡展示模型：progress 为升到下一级的完成度（0f..1f），可由进度条直接绑定，并提供等级名称解析。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.vm

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * Level card model. progress is how far along the next level is (current points / next threshold), 0f..1f, bound straight to the progress bar.
 * 等级卡模型。progress 是「升到下一级」的完成度（当前点/下一级门槛），0f..1f，直接绑进度条。
 *
 * Level card display model: progress is the completion ratio toward the next level (0f..1f) bound straight to the progress bar, plus level name resolution.
 * 等级卡展示模型：progress 为升到下一级的完成度（0f..1f），可由进度条直接绑定，并提供等级名称解析。
 * Main members: level, name, points, nextThreshold, progress, levelText, thresholdText, NAME_RES.
 * 主要成员：level、name、points、nextThreshold、progress、levelText、thresholdText、NAME_RES。
 */
data class LevelVM(
    val level: Int = 1,
    val name: String = "",
    val points: Int = 0,
    val nextThreshold: Int = 50,
    val progress: Float = 0f,
) {

    /**
     * level text: used by get, getString; type String get().
     * 等级文本：被 get、getString 使用；类型为 String get()。
     */
    val levelText: String get() = GlobalContext.get().getString(R.string.ach_level_prefix, level)

    /**
     * threshold text: used by get, getString; type String get().
     * threshold 文本：被 get、getString 使用；类型为 String get()。
     */
    val thresholdText: String get() = GlobalContext.get().getString(R.string.ach_level_threshold_format, points, nextThreshold)

    /**
     * Companion object — Data model.
     * 伴生对象 — 数据模型。
     * Level card display model: progress is the completion ratio toward the next level (0f..1f) bound straight to the progress bar, plus level name resolution.
     * 等级卡展示模型：progress 为升到下一级的完成度（0f..1f），可由进度条直接绑定，并提供等级名称解析。
     * Main members: NAME_RES, placeholder, nameOf, res.
     * 主要成员：NAME_RES、placeholder、nameOf、res。
     */
    companion object {

        /**
         * Holds the current name resource.
         * 保存当前的名称 res。
         */
        private val NAME_RES = intArrayOf(
            R.string.ach_level_name_1, R.string.ach_level_name_2, R.string.ach_level_name_3,
            R.string.ach_level_name_4, R.string.ach_level_name_5, R.string.ach_level_name_6,
            R.string.ach_level_name_7, R.string.ach_level_name_8, R.string.ach_level_name_9,
            R.string.ach_level_name_10,
        )

        /**
         * Handles placeholder.
         * 处理placeholder。
         */
        fun placeholder() = LevelVM(name = nameOf(1))

        /**
         * Handles name of.
         * 处理名称的。
         * @param level level (Int)
         * @param level 等级（Int）
         * @return the resulting string
         * @return 返回string
         */
        fun nameOf(level: Int): String {
            val res = NAME_RES.getOrElse(level - 1) { NAME_RES.last() }
            return GlobalContext.get().getString(res)
        }
    }
}
