/**
 * File: PadUtils.kt
 * 文件：PadUtils.kt
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: Tablet and large-screen helpers: decides tablet by short side >= 600dp and reports landscape and landscape-tablet combinations.
 * 职责：平板与大屏适配工具：按短边 >=600dp 判定平板、判定横屏与平板横屏组合状态。
 * Role: Utility helpers
 * 角色：工具类
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util

import android.content.Context
import android.content.res.Configuration

/**
 * PadUtils — Utility helpers.
 * PadUtils — 工具类。
 * Tablet and large-screen helpers: decides tablet by short side >= 600dp and reports landscape and landscape-tablet combinations.
 * 平板与大屏适配工具：按短边 >=600dp 判定平板、判定横屏与平板横屏组合状态。
 * Main members: isPad, metrics, widthDp, heightDp, minDp, isLandscape, windowSize, dm.
 * 主要成员：isPad、metrics、widthDp、heightDp、minDp、isLandscape、windowSize、dm。
 * Key behavior: Clamps values to safe bounds.
 * 关键行为：对数值做安全边界钳制。
 */
object PadUtils {

    /**
     * Whether the device is a tablet (short side >= 600dp, Android large screen standard).
     * 是否平板（短边>=600dp，Android标准大屏）。
     *
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return true when pad holds
     * @return 当pad成立时为 true
     */
    fun isPad(context: Context): Boolean {
        val metrics = context.resources.displayMetrics
        val widthDp = metrics.widthPixels / metrics.density
        val heightDp = metrics.heightPixels / metrics.density
        val minDp = minOf(widthDp, heightDp)
        return minDp >= 600
    }

    /**
     * Whether it is landscape (current orientation: width > height).
     * 是否横屏（当前方向：宽 > 高）。
     *
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return true when landscape holds
     * @return 当landscape成立时为 true
     */
    fun isLandscape(context: Context): Boolean {
        return context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    /**
     * Current window size in pixels [width, height].
     * 当前窗口的像素宽高 [width, height]。
     *
     * Note: do not use the no-arg methods of dora.util.ScreenUtils — they rely on the global Application Context
     * 注意：不要使用 dora.util.ScreenUtils 的无参方法——它基于 Application Context 的全局
     * Display may be out of sync with the current Activity window orientation after a long background stay (width/height swapped),
     * Display，长时间后台回前台后可能与当前 Activity 窗口方向不同步（宽高互换），
     * halving height-dependent views and doubling width-dependent ones. The Activity's own
     * 导致依赖"高度"的控件减半、依赖"宽度"的控件翻倍。Activity 自己的
     * resources.displayMetrics updates with the window configuration in real time and is a reliable source.
     * resources.displayMetrics 随窗口配置实时更新，是可靠来源。
     *
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting int array
     * @return 返回int array
     */
    fun windowSize(context: Context): IntArray {
        val dm = context.resources.displayMetrics
        return intArrayOf(dm.widthPixels, dm.heightPixels)
    }

    /**
     * Whether it is a landscape tablet.
     * 是否横屏平板。
     *
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return true when pad landscape holds
     * @return 当pad landscape成立时为 true
     */
    fun isPadLandscape(context: Context): Boolean {
        return isPad(context) && isLandscape(context)
    }
}
