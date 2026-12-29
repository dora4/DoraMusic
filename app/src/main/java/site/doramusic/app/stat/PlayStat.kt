/**
 * File: PlayStat.kt
 * 文件：PlayStat.kt
 * Package: site.doramusic.app.stat
 * 包名：site.doramusic.app.stat
 * Responsibility: Listening stats response model: aggregates total duration (ms) and song count, with localized hour/minute formatting.
 * 职责：听歌统计返回模型：汇总总时长（毫秒）与歌曲首数，并提供中文小时/分钟格式化方法。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.stat

import android.content.Context
import site.doramusic.app.R
import java.util.Locale

/**
 * Response model for listening statistics.
 * 听歌统计返回模型。
 * totalDuration: total duration in milliseconds
 * totalDuration：总时长 毫秒
 * totalCount: number of songs
 * totalCount：歌曲首数
 *
 * Listening stats response model: aggregates total duration (ms) and song count, with localized hour/minute formatting.
 * 听歌统计返回模型：汇总总时长（毫秒）与歌曲首数，并提供中文小时/分钟格式化方法。
 * Main members: totalDuration, totalCount, formatDuration, totalMin, h, m, res, hourText.
 * 主要成员：totalDuration、totalCount、formatDuration、totalMin、h、m、res、hourText。
 */
data class PlayStat(
    var totalDuration: Long = 0L,
    var totalCount: Int = 0
) {

    /**
     * Millisecond formatting:
     * 毫秒格式化：
     * - h>0, m=0 -> hours only, e.g. 6 hours
     * - h>0, m=0 → 只显示小时，例：6小时
     * - h>0, m>0 -> 6 hours 23 minutes (no space in Chinese, space-separated in other languages)
     * - h>0, m>0 → 6小时23分钟（中文无空格，其他语言空格分隔）
     * - h=0, m>0 -> 23 minutes
     * - h=0, m>0 → 23分钟
     * - h=0, m=0 -> 0 minutes
     * - h=0, m=0 → 0分钟
     * Uses plurals resources to handle singular/plural per language
     * 使用plurals资源自动适配各语言单复数
     *
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting string
     * @return 返回string
     */
    fun formatDuration(context: Context): String {
        val totalMin = totalDuration / 1000 / 60
        val h = (totalMin / 60).toInt()
        val m = (totalMin % 60).toInt()
        val res = context.resources

        return when {
            h > 0 && m == 0 -> {
                // Hours only when minutes are 0
                // 只有小时，分钟为0，只展示小时
                res.getQuantityString(R.plurals.stat_hour, h, h)
            }
            h > 0 && m > 0 -> {
                val hourText = res.getQuantityString(R.plurals.stat_hour, h, h)
                val minuteText = res.getQuantityString(R.plurals.stat_minute, m, m)
                if (Locale.getDefault().language == "zh") {
                    "$hourText$minuteText"
                } else {
                    "$hourText $minuteText"
                }
            }
            else -> {
                // h=0, show minutes only (including m=0, which outputs 0 minutes)
                // h=0，只展示分钟（包含m=0，输出0分钟）
                res.getQuantityString(R.plurals.stat_minute, m, m)
            }
        }
    }
}
