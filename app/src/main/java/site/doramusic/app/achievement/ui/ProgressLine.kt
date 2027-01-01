/**
 * File: ProgressLine.kt
 * 文件：ProgressLine.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: Lightweight custom rounded progress bar: rounded track plus rounded fill with animated value changes and dp conversion, reproducing the achievement card design precisely.
 * 职责：轻量自定义圆角进度条：圆角轨道 + 圆角填充，支持数值变化动画与 dp 换算，用于精确还原成就卡片设计稿。
 * Role: Custom view
 * 角色：自定义控件
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import site.doramusic.app.R

/**
 * dp conversion (single UI-layer helper, avoiding hand-written density multipliers)
 * dp 换算（界面层统一的辅助方法，避免手写密度乘数）
 * @param value new value
 * @param value 新值
 * @return the resulting float
 * @return 返回float
 */
fun Context.dp(value: Float): Float = value * resources.displayMetrics.density

/**
 * Handles dp int.
 * 处理dp int。
 * @param value new value
 * @param value 新值
 * @return the resulting int
 * @return 返回int
 */
fun Context.dpInt(value: Float): Int = dp(value).toInt()

/**
 * Minimal progress bar: rounded track + rounded fill, with animated value changes.
 * 极简进度条：圆角轨道 + 圆角填充，支持数值变化动画。
 *
 * Lighter than ProgressBar and reproduces the design's "5dp height, 4dp corner radius, theme-colored fill" exactly;
 * 比 ProgressBar 轻，且能精确还原设计稿的「5dp 高、4dp 圆角、主题色填充」；
 * Reuses the same widget on the level card with different colors (white fill + 30% white track).
 * 等级卡上复用同一控件，只换颜色（白色填充 + 30% 白色轨道）。
 *
 * Lightweight custom rounded progress bar: rounded track plus rounded fill with animated value changes and dp conversion, reproducing the achievement card design precisely.
 * 轻量自定义圆角进度条：圆角轨道 + 圆角填充，支持数值变化动画与 dp 换算，用于精确还原成就卡片设计稿。
 * Annotations: @JvmOverloads.
 * 注解：@JvmOverloads。
 * Main members: paint, rect, trackColor, barColor, radius, animateChange, maxValue, value.
 * 主要成员：paint、rect、trackColor、barColor、radius、animateChange、maxValue、value。
 * Key behavior: Updates views or list rendering; Clamps values to safe bounds.
 * 关键行为：更新视图或列表渲染；对数值做安全边界钳制。
 */
class ProgressLine @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /**
     * paint: used by Paint, drawRoundRect.
     * paint：被 Paint、drawRoundRect 使用。
     */
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    /**
     * rect: used by RectF, set, toFloat, drawRoundRect; initialized to android.graphics.RectF().
     * rect：被 RectF、set、toFloat、drawRoundRect 使用；初始值为 android.graphics.RectF()。
     */
    private val rect = android.graphics.RectF()

    /**
     * track color: used by getColor; type Int.
     * 埋点颜色：被 getColor 使用；类型为 Int。
     */
    var trackColor: Int = ContextCompat.getColor(context, R.color.ach_track)
        private set

    /**
     * bar color: used by getColor; type Int.
     * 栏颜色：被 getColor 使用；类型为 Int。
     */
    var barColor: Int = ContextCompat.getColor(context, R.color.ach_theme_default)
        private set

    /**
     * radius: used by dp, drawRoundRect; initialized to context.dp(2.5f); type Float.
     * radius：被 dp、drawRoundRect 使用；初始值为 context.dp(2.5f)；类型为 Float。
     */
    var radius: Float = context.dp(2.5f)

    /**
     * animate change: initialized to true; type Boolean.
     * animate 切换：初始值为 true；类型为 Boolean。
     */
    var animateChange: Boolean = true

    /**
     * max value: initialized to 100 private set; type Int.
     * 最大值：初始值为 100 private set；类型为 Int。
     */
    var maxValue: Int = 100
        private set

    /**
     * value: used by coerceIn; initialized to 0 private set; type Int.
     * 值：被 coerceIn 使用；初始值为 0 private set；类型为 Int。
     */
    var value: Int = 0
        private set

    /**
     * animator: used by cancel, ofFloat; initialized to null; type android.animation.ValueAnimator?.
     * animator：被 cancel、ofFloat 使用；初始值为 null；类型为 android.animation.ValueAnimator?。
     */
    private var animator: android.animation.ValueAnimator? = null

    /**
     * shown fraction: used by ofFloat, coerceIn; initialized to 0f.
     * shown fraction：被 ofFloat、coerceIn 使用；初始值为 0f。
     */
    private var shownFraction = 0f

    /**
     * Sets colors.
     * 设置colors。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param track track (Int)
     * @param track 埋点（Int）
     * @param bar bar (Int)
     * @param bar 栏（Int）
     */
    fun setColors(track: Int, bar: Int) {
        trackColor = track
        barColor = bar
        invalidate()
    }

    /**
     * Sets progress.
     * 设置进度。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param value new value
     * @param value 新值
     * @param max max (Int)
     * @param max 最大（Int）
     * @param animate animate (Boolean)
     * @param animate animate 参数（类型 Boolean）
     */
    fun setProgress(value: Int, max: Int, animate: Boolean = animateChange) {
        val safeMax = max.coerceAtLeast(1)
        val safeValue = value.coerceIn(0, safeMax)
        val target = safeValue.toFloat() / safeMax
        this.maxValue = safeMax
        this.value = safeValue
        animator?.cancel()
        if (!animate) {
            shownFraction = target
            invalidate()
            return
        }
        animator = android.animation.ValueAnimator.ofFloat(shownFraction, target).apply {
            duration = 420
            addUpdateListener {
                shownFraction = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    /**
     * Callback for draw.
     * 抽卡的回调。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param canvas canvas collection
     * @param canvas canvas集合
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDraw(canvas: android.graphics.Canvas) {
        if (width <= 0 || height <= 0) return
        val h = height.toFloat()
        rect.set(0f, 0f, width.toFloat(), h)
        paint.color = trackColor
        canvas.drawRoundRect(rect, radius, radius, paint)

        val fillWidth = width * shownFraction.coerceIn(0f, 1f)
        if (fillWidth > 0f) {
            rect.set(0f, 0f, fillWidth, h)
            paint.color = barColor
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
    }

    /**
     * Callback for detached from window.
     * detached 从 window的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }
}
