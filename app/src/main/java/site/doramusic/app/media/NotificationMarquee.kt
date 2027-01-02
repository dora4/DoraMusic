/**
 * File: NotificationMarquee.kt
 * 文件：NotificationMarquee.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Notification bar marquee: slices a line of text into fixed-width image pages for a ViewFlipper to scroll seamlessly, since RemoteViews cannot enable TextView marquee.
 * 职责：通知栏跑马灯：将一行文字按固定宽度切成图片页交给 ViewFlipper 无缝滚动，因为 RemoteViews 无法启用 TextView 自带跑马灯。
 * Role: Notification UI
 * 角色：通知栏界面
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import android.widget.RemoteViews
import site.doramusic.app.R
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

/**
 * NotificationMarquee — Notification UI.
 * NotificationMarquee — 通知栏界面。
 * Notification bar marquee: slices a line of text into fixed-width image pages for a ViewFlipper to scroll seamlessly, since RemoteViews cannot enable TextView marquee.
 * 通知栏跑马灯：将一行文字按固定宽度切成图片页交给 ViewFlipper 无缝滚动，因为 RemoteViews 无法启用 TextView 自带跑马灯。
 * Main members: PAGE_SIZES, bindLine, bindStatic, createPaint, choosePages, dp.
 * 主要成员：PAGE_SIZES、bindLine、bindStatic、createPaint、choosePages、dp。
 * Key behavior: Draws text into bitmaps; Updates remote views rendering; Picks the best page width and count to match the loop gap.
 * 关键行为：将文字绘制为位图；更新 RemoteViews 渲染；挑选最佳页宽与页数以匹配循环间隔。
 */
internal object NotificationMarquee {

    // Page width tiers (dp), must stay consistent with res/layout/notification_marquee_page_w*.xml and dimens
    // 页面宽度档位（dp），必须与 res/layout/notification_marquee_page_w*.xml 及 dimens 保持一致
    private data class PageSize(
        val widthDp: Int,
        val layoutRes: Int,
        val dimenRes: Int
    )

    private val PAGE_SIZES = listOf(
        PageSize(260, R.layout.notification_marquee_page_w260, R.dimen.notification_marquee_page_w260),
        PageSize(300, R.layout.notification_marquee_page_w300, R.dimen.notification_marquee_page_w300),
        PageSize(340, R.layout.notification_marquee_page_w340, R.dimen.notification_marquee_page_w340),
        PageSize(380, R.layout.notification_marquee_page_w380, R.dimen.notification_marquee_page_w380),
        PageSize(420, R.layout.notification_marquee_page_w420, R.dimen.notification_marquee_page_w420),
        PageSize(460, R.layout.notification_marquee_page_w460, R.dimen.notification_marquee_page_w460),
        PageSize(500, R.layout.notification_marquee_page_w500, R.dimen.notification_marquee_page_w500),
        PageSize(540, R.layout.notification_marquee_page_w540, R.dimen.notification_marquee_page_w540),
        PageSize(580, R.layout.notification_marquee_page_w580, R.dimen.notification_marquee_page_w580),
        PageSize(620, R.layout.notification_marquee_page_w620, R.dimen.notification_marquee_page_w620),
        PageSize(660, R.layout.notification_marquee_page_w660, R.dimen.notification_marquee_page_w660),
        PageSize(700, R.layout.notification_marquee_page_w700, R.dimen.notification_marquee_page_w700)
    )

    // Loop gap range kept after the title and artist name
    // 标题与歌手名后面留出的循环间隔范围
    private const val MIN_GAP_DP = 8f
    private const val MAX_GAP_DP = 96f
    private const val TARGET_GAP_DP = 48f
    private const val MAX_PAGES = 8
    private const val MAX_TEXT_WIDTH_DP = 1200f

    // Notification width capped at 600dp (tablet/landscape notifications do not fill the whole screen)
    // 通知栏宽度上限按 600dp 估算（平板/横屏通知不会占满整屏宽度）
    private const val NOTIFICATION_MAX_WIDTH_DP = 600f

    // Notification text area width = notification width - inner padding(20dp) - cover area(80dp) - text right margin(5dp)
    // 通知文字区域宽度 = 通知宽度 - 内层左右 padding(20dp) - 封面区域(80dp) - 文字右侧 margin(5dp)
    // 105dp is the theoretical upper bound, 140dp the conservative lower bound; real width lands in between
    // 105dp 是理论上界，140dp 是保守下界；实际宽度介于两者之间
    private const val VIEWPORT_UPPER_DEDUCTION_DP = 105f
    private const val VIEWPORT_LOWER_DEDUCTION_DP = 140f

    private data class PageChoice(
        val size: PageSize,
        val widthPx: Int,
        val pageCount: Int,
        val gapPx: Int
    )

    /**
     * Binds marquee for one line in the notification bar.
     * 为通知栏的一行文字绑定跑马灯。
     * Notes:
     * 说明：
     * Draws text into bitmaps.
     * 将文字绘制为位图。
     * Updates remote views rendering.
     * 更新 RemoteViews 渲染。
     * @param context context (Context)
     * @param context 上下文（Context）
     * @param remoteViews notification bar RemoteViews (RemoteViews)
     * @param remoteViews 通知栏 RemoteViews（RemoteViews）
     * @param flipperId ViewFlipper id (Int)
     * @param flipperId ViewFlipper 的 id（Int）
     * @param staticTextViewId id of the static TextView used when text is not too long (Int)
     * @param staticTextViewId 文字不超长时使用的静态 TextView 的 id（Int）
     * @param text text to display (CharSequence)
     * @param text 要显示的文本（CharSequence）
     * @param styleRes text style, used to read text size and color (Int)
     * @param styleRes 文字样式，用于读取字号和颜色（Int）
     */
    fun bindLine(
        context: Context,
        remoteViews: RemoteViews,
        flipperId: Int,
        staticTextViewId: Int,
        text: CharSequence,
        styleRes: Int
    ) {
        val textValue = text.toString()
        if (textValue.isEmpty()) {
            bindStatic(remoteViews, flipperId, staticTextViewId, text)
            return
        }
        val resources = context.resources
        val density = resources.displayMetrics.density
        val paint = createPaint(context, styleRes)
        val pageHeightPx = resources.getDimensionPixelSize(R.dimen.notification_marquee_page_height)
        // System font scaling may push text beyond the fixed line height, so scale it down proportionally
        // 通知栏文字字号可能因系统字体放大而超出固定行高，这里等比例缩小到行高以内
        val fontMetrics = paint.fontMetrics
        val textHeight = fontMetrics.descent - fontMetrics.ascent
        val maxTextHeight = (pageHeightPx - dp(context, 2f)).toFloat()
        if (textHeight > maxTextHeight) {
            paint.textSize = paint.textSize * maxTextHeight / textHeight
        }
        val textWidthPx = ceil(paint.measureText(textValue)).toInt()
        val maxNotificationWidthPx = NOTIFICATION_MAX_WIDTH_DP * density
        val effectiveWidthPx = min(resources.displayMetrics.widthPixels.toFloat(), maxNotificationWidthPx)
        // Conservative lower bound: below it the text shows fully on most devices, so render statically
        // 保守下界：文字宽度不超过它时，在绝大多数机型上都能完整显示，直接静态展示
        val viewportLowerBound = effectiveWidthPx - dp(context, VIEWPORT_LOWER_DEDUCTION_DP)
        if (textWidthPx.toFloat() <= viewportLowerBound || textWidthPx > dp(context, MAX_TEXT_WIDTH_DP)) {
            bindStatic(remoteViews, flipperId, staticTextViewId, text)
            return
        }
        // Upper bound: page width must not be smaller than it, so pages always fill the text area and close the loop
        // 上界：每页宽度必须不小于它，才能保证无论通知栏实际多宽，页面都能铺满文字区域并首尾衔接
        val viewportUpperBound = effectiveWidthPx - dp(context, VIEWPORT_UPPER_DEDUCTION_DP)
        val choice = choosePages(context, textWidthPx, viewportUpperBound)
        if (choice == null) {
            bindStatic(remoteViews, flipperId, staticTextViewId, text)
            return
        }
        val drawFontMetrics = paint.fontMetrics
        val baseline = (pageHeightPx - (drawFontMetrics.descent - drawFontMetrics.ascent)) / 2f - drawFontMetrics.ascent
        // Slice the whole line into end-to-end image pages by page width
        // 按页面宽度把整行文字绘制成若干张首尾相接的切片
        val pageBitmaps = ArrayList<Bitmap>(choice.pageCount)
        for (index in 0 until choice.pageCount) {
            val bitmap = Bitmap.createBitmap(choice.widthPx, pageHeightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.translate(-(index * choice.widthPx).toFloat(), 0f)
            canvas.drawText(textValue, 0f, baseline, paint)
            pageBitmaps.add(bitmap)
        }
        remoteViews.removeAllViews(flipperId)
        remoteViews.setViewVisibility(staticTextViewId, View.GONE)
        // With a single page, duplicate it so ViewFlipper scrolls seamlessly in a same-page loop
        // 只有一个页面时复制一页，让 ViewFlipper 能以“同页循环”的方式无缝滚动
        val childCount = if (choice.pageCount == 1) 2 else choice.pageCount
        for (index in 0 until childCount) {
            val pageRemoteViews = RemoteViews(context.packageName, choice.size.layoutRes)
            pageRemoteViews.setImageViewBitmap(R.id.iv_marquee_page, pageBitmaps[index % choice.pageCount])
            remoteViews.addView(flipperId, pageRemoteViews)
        }
        remoteViews.setDisplayedChild(flipperId, 0)
    }

    /**
     * Binds a static (non-scrolling) text line.
     * 绑定静态（不滚动）的文字行。
     * @param remoteViews notification bar RemoteViews (RemoteViews)
     * @param remoteViews 通知栏 RemoteViews（RemoteViews）
     * @param flipperId ViewFlipper id (Int)
     * @param flipperId ViewFlipper 的 id（Int）
     * @param staticTextViewId static TextView id (Int)
     * @param staticTextViewId 静态 TextView 的 id（Int）
     * @param text text to display (CharSequence)
     * @param text 要显示的文本（CharSequence）
     */
    private fun bindStatic(
        remoteViews: RemoteViews,
        flipperId: Int,
        staticTextViewId: Int,
        text: CharSequence
    ) {
        remoteViews.removeAllViews(flipperId)
        remoteViews.setViewVisibility(staticTextViewId, View.VISIBLE)
        remoteViews.setTextViewText(staticTextViewId, text)
    }

    /**
     * Creates a Paint from the given text style (text size and color).
     * 根据给定文字样式创建 Paint（读取字号和颜色）。
     * @param context context (Context)
     * @param context 上下文（Context）
     * @param styleRes text style resource (Int)
     * @param styleRes 文字样式资源（Int）
     * @return the resulting Paint
     * @return 返回 Paint
     */
    private fun createPaint(context: Context, styleRes: Int): Paint {
        val typedArray = context.obtainStyledAttributes(
            styleRes,
            intArrayOf(android.R.attr.textSize, android.R.attr.textColor)
        )
        var textSizePx = 16f * context.resources.displayMetrics.scaledDensity
        var textColor = Color.WHITE
        try {
            textSizePx = typedArray.getDimensionPixelSize(0, textSizePx.toInt()).toFloat()
            textColor = typedArray.getColor(1, Color.WHITE)
        } finally {
            typedArray.recycle()
        }
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT
            textSize = textSizePx
            color = textColor
            textAlign = Paint.Align.LEFT
        }
    }

    /**
     * Picks page width and count: makes "total page width - text width" as close to the target gap as possible,
     * preferring a smaller page width so scrolling speed stays consistent across songs.
     * 选择页面宽度和页数：让“总页宽 - 文字宽度”的间隔尽量接近目标值，并优先选择较小的页宽，
     * 避免不同歌曲的滚动速度差异过大。
     * @param context context (Context)
     * @param context 上下文（Context）
     * @param textWidthPx measured text width in pixels (Int)
     * @param textWidthPx 测得的文字宽度（像素，Int）
     * @param viewportUpperBound upper bound of the text viewport in pixels (Float)
     * @param viewportUpperBound 文字区域上界（像素，Float）
     * @return the chosen PageChoice, or null if none fits
     * @return 选中的 PageChoice；若无合适项则返回 null
     */
    private fun choosePages(
        context: Context,
        textWidthPx: Int,
        viewportUpperBound: Float
    ): PageChoice? {
        val minGapPx = dp(context, MIN_GAP_DP)
        val maxGapPx = dp(context, MAX_GAP_DP)
        val targetGapPx = dp(context, TARGET_GAP_DP)
        var bestInRange: PageChoice? = null
        var bestFallback: PageChoice? = null
        for (pageSize in PAGE_SIZES) {
            val widthPx = context.resources.getDimensionPixelSize(pageSize.dimenRes)
            if (widthPx.toFloat() < viewportUpperBound) {
                continue
            }
            for (pageCount in 1..MAX_PAGES) {
                val periodPx = pageCount.toLong() * widthPx
                if (periodPx > Int.MAX_VALUE) {
                    continue
                }
                val gapPx = (periodPx - textWidthPx).toInt()
                if (gapPx < minGapPx) {
                    continue
                }
                val candidate = PageChoice(pageSize, widthPx, pageCount, gapPx)
                if (gapPx <= maxGapPx) {
                    val current = bestInRange
                    if (current == null
                        || candidate.widthPx < current.widthPx
                        || (candidate.widthPx == current.widthPx && candidate.pageCount < current.pageCount)
                    ) {
                        bestInRange = candidate
                    }
                }
                val fallback = bestFallback
                if (fallback == null || abs(gapPx - targetGapPx) < abs(fallback.gapPx - targetGapPx)) {
                    bestFallback = candidate
                }
            }
        }
        return bestInRange ?: bestFallback
    }

    /**
     * Converts dp to pixels (rounded).
     * 将 dp 转换为像素（四舍五入）。
     * @param context context (Context)
     * @param context 上下文（Context）
     * @param value dp value (Float)
     * @param value dp 数值（Float）
     * @return the resulting pixels
     * @return 返回像素值
     */
    private fun dp(context: Context, value: Float): Int {
        return (value * context.resources.displayMetrics.density + 0.5f).toInt()
    }
}