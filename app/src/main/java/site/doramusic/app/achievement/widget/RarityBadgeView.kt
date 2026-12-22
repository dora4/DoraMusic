package site.doramusic.app.achievement.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat
import site.doramusic.app.R
import site.doramusic.app.achievement.Rarity

class RarityBadgeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.achv_rarity_label_bg)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = resources.displayMetrics.density * 9f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        color = Color.WHITE
    }

    private val density = resources.displayMetrics.density
    private val badgeSize = 44f * density
    private val labelH = 11f * density
    private val corner = 6f * density
    private val rect = RectF()

    private var gradient: LinearGradient? = null
    private var icon: Drawable? = null
    private var rarity: Rarity = Rarity.BRONZE
    private var label: String = Rarity.BRONZE.label
    private var dimmed = false
    /** 是否绘制品质文字标签；解锁弹窗按设计稿隐藏，仅保留图标徽章 */
    private var showLabel = true

    fun bind(
        rarity: Rarity,
        iconRes: Int,
        dimmed: Boolean = false,
        showLabel: Boolean = true,
    ) {
        this.rarity = rarity
        this.dimmed = dimmed
        this.showLabel = showLabel
        this.label = rarity.label
        this.icon = AppCompatResources.getDrawable(context, iconRes)?.mutate()?.also {
            DrawableCompat.setTint(it, Color.WHITE)
        }
        gradient = buildGradient(rarity)
        bgPaint.alpha = if (dimmed) 153 else 255
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = resolveSize(badgeSize.toInt(), widthMeasureSpec)
        val h = resolveSize((badgeSize + labelH).toInt(), heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        gradient = buildGradient(rarity)
    }

    override fun onDraw(canvas: Canvas) {
        rect.set(0f, 0f, badgeSize, badgeSize)
        bgPaint.shader = gradient
        canvas.drawRoundRect(rect, corner, corner, bgPaint)
        bgPaint.shader = null
        icon?.let {
            val s = (badgeSize * 0.5f).toInt()
            val l = ((badgeSize - s) / 2).toInt()
            it.setBounds(l, l, l + s, l + s)
            it.alpha = if (dimmed) 128 else 255
            it.draw(canvas)
        }
        if (showLabel) {
            val cx = badgeSize / 2f
            val textWidth = labelPaint.measureText(label)
            val paddingX = 4f * density
            val tagW = textWidth + paddingX * 2
            // 标签矩形：水平居中，上下范围
            val tagTop = badgeSize - labelH
            val tagBottom = badgeSize
            rect.set(cx - tagW / 2, tagTop, cx + tagW / 2, tagBottom)
            canvas.drawRoundRect(rect, 3f * density, 3f * density, labelBgPaint)
            // 文字：水平居中，底部留一点边距（这里 2.5dp）
            val bottomMargin = 2.5f * density
            val baselineY = tagBottom - bottomMargin - labelPaint.descent()
            canvas.drawText(label, cx, baselineY, labelPaint)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        icon = null
        gradient = null
        bgPaint.shader = null
    }

    private fun buildGradient(r: Rarity): LinearGradient {
        val (light, base) = rarityColors(r)
        return LinearGradient(0f, 0f, badgeSize, badgeSize, light, base, Shader.TileMode.CLAMP)
    }

    private fun rarityColors(r: Rarity): Pair<Int, Int> = when (r) {
        Rarity.BRONZE -> R.color.ach_bronze_light to R.color.ach_bronze
        Rarity.SILVER -> R.color.ach_silver_light to R.color.ach_silver
        Rarity.GOLD -> R.color.ach_gold_light to R.color.ach_gold
        Rarity.DIAMOND -> R.color.ach_diamond_light to R.color.ach_diamond
        Rarity.LEGEND -> R.color.ach_legend_light to R.color.ach_legend
    }.let {
        context.getColor(it.first) to context.getColor(it.second)
    }

    /** 仅更新品质，保留已有图标；未 bind 过则只有渐变、无图标 */
    fun setRarity(newRarity: Rarity, dim: Boolean = dimmed) {
        this.rarity = newRarity
        this.dimmed = dim
        this.label = newRarity.label
        gradient = buildGradient(newRarity)
        bgPaint.alpha = if (dim) 153 else 255
        invalidate()
    }
}