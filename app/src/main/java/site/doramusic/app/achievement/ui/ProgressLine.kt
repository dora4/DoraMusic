package site.doramusic.app.achievement.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import site.doramusic.app.R

/** dp 换算（UI 层统一出口，避免各处手写 density 倍数） */
fun Context.dp(value: Float): Float = value * resources.displayMetrics.density

fun Context.dpInt(value: Float): Int = dp(value).toInt()

/**
 * 极简进度条：圆角轨道 + 圆角填充，支持数值变化动画。
 *
 * 比 ProgressBar 轻，且能精确还原设计稿的「5dp 高、4dp 圆角、主题色填充」；
 * 等级卡上复用同一控件，只换颜色（白色填充 + 30% 白色轨道）。
 */
class ProgressLine @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val rect = android.graphics.RectF()

    var trackColor: Int = ContextCompat.getColor(context, R.color.ach_track)
        private set
    var barColor: Int = ContextCompat.getColor(context, R.color.ach_theme_default)
        private set

    var radius: Float = context.dp(2.5f)

    var animateChange: Boolean = true

    var maxValue: Int = 100
        private set
    var value: Int = 0
        private set

    private var animator: android.animation.ValueAnimator? = null
    private var shownFraction = 0f

    fun setColors(track: Int, bar: Int) {
        trackColor = track
        barColor = bar
        invalidate()
    }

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

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }
}
