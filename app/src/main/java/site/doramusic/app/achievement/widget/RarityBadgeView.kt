/**
 * File: RarityBadgeView.kt
 * 文件：RarityBadgeView.kt
 * Package: site.doramusic.app.achievement.widget
 * 包名：site.doramusic.app.achievement.widget
 * Responsibility: Custom rarity badge view: draws a rarity-dependent gradient background and icon, can update rarity without losing the bound icon, and optionally hides the rarity text label.
 * 职责：品质徽章自定义 View：绘制按品质变化的渐变背景与图标，支持更新品质而不丢失已绑定图标，并可选择隐藏品质文字标签。
 * Role: Custom view
 * 角色：自定义控件
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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

/**
 * RarityBadgeView — Custom view.
 * RarityBadgeView — 自定义控件。
 * Custom rarity badge view: draws a rarity-dependent gradient background and icon, can update rarity without losing the bound icon, and optionally hides the rarity text label.
 * 品质徽章自定义 View：绘制按品质变化的渐变背景与图标，支持更新品质而不丢失已绑定图标，并可选择隐藏品质文字标签。
 * Annotations: @JvmOverloads.
 * 注解：@JvmOverloads。
 * Main members: bgPaint, labelBgPaint, labelPaint, density, badgeSize, labelH, corner, rect.
 * 主要成员：bgPaint、labelBgPaint、labelPaint、density、badgeSize、labelH、corner、rect。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class RarityBadgeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /**
     * background paint: used by drawRoundRect; initialized to Paint(Paint.ANTI_ALIAS_FLAG).
     * 背景 paint：被 drawRoundRect 使用；初始值为 Paint(Paint.ANTI_ALIAS_FLAG)。
     */
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    /**
     * label background paint: initialized to Paint(Paint.ANTI_ALIAS_FLAG).apply.
     * label 背景 paint：初始值为 Paint(Paint.ANTI_ALIAS_FLAG).apply。
     */
    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.achv_rarity_label_bg)
    }

    /**
     * label paint: used by measureText; initialized to Paint(Paint.ANTI_ALIAS_FLAG).apply.
     * label paint：被 measureText 使用；初始值为 Paint(Paint.ANTI_ALIAS_FLAG).apply。
     */
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = resources.displayMetrics.density * 9f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        color = Color.WHITE
    }

    /**
     * density: initialized to resources.displayMetrics.density.
     * density：初始值为 resources.displayMetrics.density。
     */
    private val density = resources.displayMetrics.density

    /**
     * badge size: used by toInt, set; initialized to 44f * density.
     * badge 大小：被 toInt、set 使用；初始值为 44f * density。
     */
    private val badgeSize = 44f * density

    /**
     * label h: used by toInt; initialized to 11f * density.
     * label h：被 toInt 使用；初始值为 11f * density。
     */
    private val labelH = 11f * density

    /**
     * corner: used by drawRoundRect; initialized to 6f * density.
     * corner：被 drawRoundRect 使用；初始值为 6f * density。
     */
    private val corner = 6f * density

    /**
     * rect: used by set, drawRoundRect; initialized to RectF().
     * rect：被 set、drawRoundRect 使用；初始值为 RectF()。
     */
    private val rect = RectF()

    /**
     * gradient: initialized to null; type LinearGradient?.
     * gradient：初始值为 null；类型为 LinearGradient?。
     */
    private var gradient: LinearGradient? = null

    /**
     * icon: used by getDrawable, mutate; initialized to null; type Drawable?.
     * icon：被 getDrawable、mutate 使用；初始值为 null；类型为 Drawable?。
     */
    private var icon: Drawable? = null

    /**
     * rarity: initialized to Rarity.BRONZE; type Rarity.
     * 品质：初始值为 Rarity.BRONZE；类型为 Rarity。
     */
    private var rarity: Rarity = Rarity.BRONZE

    /**
     * label: used by measureText; initialized to Rarity.BRONZE.label; type String.
     * label：被 measureText 使用；初始值为 Rarity.BRONZE.label；类型为 String。
     */
    private var label: String = Rarity.BRONZE.label

    /**
     * dimmed: initialized to false.
     * dimmed：初始值为 false。
     */
    private var dimmed = false

    /** Whether to draw the quality text label; the unlock dialog hides it per the design and keeps only the icon badge */
    /** 是否绘制品质文字标签；解锁弹窗按设计稿隐藏，仅保留图标徽章 */
    private var showLabel = true

    /**
     * Binds the target.
     * 绑定目标。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param rarity rarity (Rarity)
     * @param rarity 品质（Rarity）
     * @param iconRes icon resource collection
     * @param iconRes icon res集合
     * @param dimmed dimmed (Boolean)
     * @param dimmed dimmed 参数（类型 Boolean）
     * @param showLabel show label (Boolean)
     * @param showLabel 显示 label（Boolean）
     */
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

    /**
     * Callback for measure.
     * measure的回调。
     * @param widthMeasureSpec width measure spec (Int)
     * @param widthMeasureSpec width measure spec 参数（类型 Int）
     * @param heightMeasureSpec height measure spec (Int)
     * @param heightMeasureSpec height measure spec 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = resolveSize(badgeSize.toInt(), widthMeasureSpec)
        val h = resolveSize((badgeSize + labelH).toInt(), heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    /**
     * Callback for size changed.
     * 大小变化的回调。
     * @param w parameter of type Int
     * @param w 类型为 Int 的参数
     * @param h parameter of type Int
     * @param h 类型为 Int 的参数
     * @param oldW old w (Int)
     * @param oldW old w 参数（类型 Int）
     * @param oldH old h (Int)
     * @param oldH old h 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        gradient = buildGradient(rarity)
    }

    /**
     * Callback for draw.
     * 抽卡的回调。
     * @param canvas canvas collection
     * @param canvas canvas集合
     * @return the resulting fun
     * @return 返回函数
     */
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
            // Label rectangle: horizontally centered, vertical range
            // 标签矩形：水平居中，上下范围
            val tagTop = badgeSize - labelH
            val tagBottom = badgeSize
            rect.set(cx - tagW / 2, tagTop, cx + tagW / 2, tagBottom)
            canvas.drawRoundRect(rect, 3f * density, 3f * density, labelBgPaint)
            // Text: centered horizontally with a small bottom margin (2.5dp here)
            // 文字：水平居中，底部留一点边距（这里 2.5dp）
            val bottomMargin = 2.5f * density
            val baselineY = tagBottom - bottomMargin - labelPaint.descent()
            canvas.drawText(label, cx, baselineY, labelPaint)
        }
    }

    /**
     * Callback for detached from window.
     * detached 从 window的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        icon = null
        gradient = null
        bgPaint.shader = null
    }

    /**
     * Builds gradient.
     * 构造gradient。
     * @param r parameter of type Rarity
     * @param r 类型为 Rarity 的参数
     * @return the resulting linear gradient
     * @return 返回linear gradient
     */
    private fun buildGradient(r: Rarity): LinearGradient {
        val (light, base) = rarityColors(r)
        return LinearGradient(0f, 0f, badgeSize, badgeSize, light, base, Shader.TileMode.CLAMP)
    }

    /**
     * Handles rarity colors.
     * 处理品质 colors。
     * @param r parameter of type Rarity
     * @param r 类型为 Rarity 的参数
     * @return the resulting pair int int
     * @return 返回pair<int,int>
     */
    private fun rarityColors(r: Rarity): Pair<Int, Int> = when (r) {
        Rarity.BRONZE -> R.color.ach_bronze_light to R.color.ach_bronze
        Rarity.SILVER -> R.color.ach_silver_light to R.color.ach_silver
        Rarity.GOLD -> R.color.ach_gold_light to R.color.ach_gold
        Rarity.DIAMOND -> R.color.ach_diamond_light to R.color.ach_diamond
        Rarity.LEGEND -> R.color.ach_legend_light to R.color.ach_legend
    }.let {
        context.getColor(it.first) to context.getColor(it.second)
    }

    /**
     * Updates only the quality, keeping the existing icon; if never bound, only the gradient with no icon
     * 仅更新品质并保留现有图标；若从未绑过，则只显示渐变而不显示图标
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param newRarity new rarity (Rarity)
     * @param newRarity new 品质（Rarity）
     * @param dim dim (Boolean)
     * @param dim dim 参数（类型 Boolean）
     */
    fun setRarity(newRarity: Rarity, dim: Boolean = dimmed) {
        this.rarity = newRarity
        this.dimmed = dim
        this.label = newRarity.label
        gradient = buildGradient(newRarity)
        bgPaint.alpha = if (dim) 153 else 255
        invalidate()
    }
}