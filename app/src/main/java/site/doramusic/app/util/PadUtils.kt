package site.doramusic.app.util

import android.content.Context
import android.content.res.Configuration

object PadUtils {

    /**
     * 是否平板（短边>=600dp，Android标准大屏）。
     */
    fun isPad(context: Context): Boolean {
        val metrics = context.resources.displayMetrics
        val widthDp = metrics.widthPixels / metrics.density
        val heightDp = metrics.heightPixels / metrics.density
        val minDp = minOf(widthDp, heightDp)
        return minDp >= 600
    }

    /**
     * 是否横屏（当前方向：宽 > 高）。
     */
    fun isLandscape(context: Context): Boolean {
        return context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    /**
     * 当前窗口的像素宽高 [width, height]。
     *
     * 注意：不要使用 dora.util.ScreenUtils 的无参方法——它基于 Application Context 的全局
     * Display，长时间后台回前台后可能与当前 Activity 窗口方向不同步（宽高互换），
     * 导致依赖"高度"的控件减半、依赖"宽度"的控件翻倍。Activity 自己的
     * resources.displayMetrics 随窗口配置实时更新，是可靠来源。
     */
    fun windowSize(context: Context): IntArray {
        val dm = context.resources.displayMetrics
        return intArrayOf(dm.widthPixels, dm.heightPixels)
    }

    /**
     * 是否横屏平板。
     */
    fun isPadLandscape(context: Context): Boolean {
        return isPad(context) && isLandscape(context)
    }
}
