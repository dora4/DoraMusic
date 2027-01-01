/**
 * File: SlidingView.kt
 * 文件：SlidingView.kt
 * Package: site.doramusic.app.widget
 * 包名：site.doramusic.app.widget
 * Responsibility: Playback screen swipe container: handles gesture dispatch, open/close click callbacks and captures handle + content into a Bitmap background.
 * 职责：播放控制界面滑动容器：处理手势分发、开启/关闭抽屉点击回调，并把 handle + content 整体截图转换为 Bitmap 背景。
 * Role: Custom view
 * 角色：自定义控件
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.SlidingDrawer
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import site.doramusic.app.R

/**
 * Swipe container for the playback control screen.
 * 播放控制界面滑动容器。
 *
 * Playback screen swipe container: handles gesture dispatch, open/close click callbacks and captures handle + content into a Bitmap background.
 * 播放控制界面滑动容器：处理手势分发、开启/关闭抽屉点击回调，并把 handle + content 整体截图转换为 Bitmap 背景。
 * Annotations: @JvmOverloads.
 * 注解：@JvmOverloads。
 * Main members: handleId, touchableIds, onSlidingViewClickListener, setOnSlidingViewClickListener, onClick, setHandleContentBackground, handleWidth, handleHeight.
 * 主要成员：handleId、touchableIds、onSlidingViewClickListener、setOnSlidingViewClickListener、onClick、setHandleContentBackground、handleWidth、handleHeight。
 * Key behavior: Updates views or list rendering; Clamps values to safe bounds.
 * 关键行为：更新视图或列表渲染；对数值做安全边界钳制。
 */
class SlidingView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null,
                                            defStyleAttr: Int = 0) : SlidingDrawer(context, attrs, defStyleAttr) {

    /**
     * handle ID: initialized to 0.
     * 处理 ID：初始值为 0。
     */
    private var handleId = 0

    /**
     * touchable IDs: initialized to null; type IntArray?.
     * touchable ids：初始值为 null；类型为 IntArray?。
     */
    private var touchableIds: IntArray? = null

    /**
     * on sliding view click listener: initialized to null; type OnSlidingViewClickListener?.
     * on sliding 视图点击监听器：初始值为 null；类型为 OnSlidingViewClickListener?。
     */
    private var onSlidingViewClickListener: OnSlidingViewClickListener? = null

    /**
     * Sets on sliding view click listener.
     * 设置on sliding 视图点击监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun setSlidingViewClickListener(listener: OnSlidingViewClickListener) {
        onSlidingViewClickListener = listener
    }

    /**
     * OnSlidingViewClickListener — Custom view.
     * OnSlidingViewClickListener — 自定义控件。
     * Playback screen swipe container: handles gesture dispatch, open/close click callbacks and captures handle + content into a Bitmap background.
     * 播放控制界面滑动容器：处理手势分发、开启/关闭抽屉点击回调，并把 handle + content 整体截图转换为 Bitmap 背景。
     * Main members: onClick.
     * 主要成员：onClick。
     */
    interface OnSlidingViewClickListener {
        
        /**
         * Callback for click.
         * 点击的回调。
         * @param view the target View
         * @param view 目标视图
         */
        fun onClick(view: View)
    }

    /**
     * Sets the overall Bitmap background for handle + content.
     * 设置 handle + content 整体 Bitmap 背景。
     *
     * The Bitmap is CENTER_CROP-ed against the whole area,
     * Bitmap 按整体区域进行 CENTER_CROP，
     * then cropped separately for handle and content.
     * 再分别裁剪给 handle 和 content。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param bitmap image content
     * @param bitmap 图片内容
     */
    fun setContentViewBackground(bitmap: Bitmap) {
        if (handle.width <= 0 ||
            handle.height <= 0 ||
            content.width <= 0 ||
            content.height <= 0
        ) {
            post {
                setContentViewBackground(bitmap)
            }
            return
        }
        val handleWidth = handle.width
        val handleHeight = handle.height
        val contentWidth = content.width
        val contentHeight = content.height
        val totalWidth = maxOf(
            handleWidth,
            contentWidth
        )
        val totalHeight = handleHeight + contentHeight
        val fullBitmap = createBitmap(totalWidth, totalHeight)
        val canvas = Canvas(fullBitmap)
        val scale = maxOf(
            totalWidth.toFloat() / bitmap.width.toFloat(),
            totalHeight.toFloat() / bitmap.height.toFloat()
        )
        val scaledWidth = bitmap.width * scale
        val scaledHeight = bitmap.height * scale
        val left = (totalWidth - scaledWidth) / 2f
        val top = (totalHeight - scaledHeight) / 2f
        val matrix = Matrix()
        matrix.setScale(scale, scale)
        matrix.postTranslate(left, top)
        canvas.drawBitmap(
            bitmap,
            matrix,
            null
        )
        val handleBitmap = Bitmap.createBitmap(
            fullBitmap,
            0,
            0,
            handleWidth,
            handleHeight
        )
        val contentBitmap = Bitmap.createBitmap(
            fullBitmap,
            0,
            handleHeight,
            contentWidth,
            contentHeight
        )
        handle.background = handleBitmap.toDrawable(resources)
        content.background = contentBitmap.toDrawable(resources)
        if (!fullBitmap.isRecycled) {
            fullBitmap.recycle()
        }
    }

    /**
     * Sets the overall Drawable background for handle + content.
     * 设置 handle + content 整体 Drawable 背景。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param drawable drawable (Drawable)
     * @param drawable drawable 参数（类型 Drawable）
     */
    fun setContentViewBackground(drawable: Drawable) {
        val bitmap = drawableToBitmap(drawable)
        setContentViewBackground(bitmap)
    }

    /**
     * Sets the overall resource background for handle + content.
     * 设置 handle + content 整体资源背景。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param resId resource id
     * @param resId 资源 ID
     */
    fun setContentViewBackground(resId: Int) {
        val drawable =
            ContextCompat.getDrawable(
                context,
                resId
            ) ?: return
        setContentViewBackground(drawable)
    }

    /**
     * Clear the handle + content backgrounds.
     * 清空 handle + content 背景。
     *
     * Clearing restores the views' original background color/state.
     * 清空后恢复 View 原本的背景色/背景状态。
     */
    fun clearContentViewBackground() {
        handle.background = null
        content.background = null
        setBackgroundColor(ContextCompat.getColor(context, R.color.colorPanelBg))
    }

    /**
     * Convert a Drawable to a Bitmap.
     * Drawable 转 Bitmap。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param drawable drawable (Drawable)
     * @param drawable drawable 参数（类型 Drawable）
     * @return the resulting bitmap
     * @return 返回Bitmap
     */
    private fun drawableToBitmap(
        drawable: Drawable
    ): Bitmap {
        if (drawable is BitmapDrawable) {
            return drawable.bitmap
        }
        val width =
            if (drawable.intrinsicWidth > 0) {
                drawable.intrinsicWidth
            } else {
                1
            }
        val height =
            if (drawable.intrinsicHeight > 0) {
                drawable.intrinsicHeight
            } else {
                1
            }
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        drawable.setBounds(
            0,
            0,
            width,
            height
        )
        drawable.draw(canvas)
        return bitmap
    }

    /**
     * Returns rect on screen.
     * 返回rect on screen。
     * @param view the target View
     * @param view 目标视图
     * @return the resulting rect
     * @return 返回rect
     */
    private fun getRectOnScreen(view: View): Rect {
        val rect = Rect()
        val location = IntArray(2)
        var parent = view
        if (view.parent is View) {
            parent = view.parent as View
        }
        parent.getLocationOnScreen(location)
        view.getHitRect(rect)
        rect.offset(location[0], location[1])
        return rect
    }

    /**
     * Handles dispatch touch event.
     * 处理分发触摸事件。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param event event (MotionEvent)
     * @param event 事件（MotionEvent）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val location = IntArray(2)
        var x = event.x.toInt()
        var y = event.y.toInt()
        getLocationOnScreen(location)
        x += location[0]
        y += location[1]
        if (touchableIds != null) {
            for (id in touchableIds!!) {
                val view = findViewById<View>(id)
                if (view.isShown) {
                    val rect = getRectOnScreen(view)
                    if (rect.contains(x, y)) {
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            onSlidingViewClickListener?.onClick(view)
                        }
                        return true
                    }
                }
            }
        }
        // Drawer behavior widget
        // 抽屉行为控件
        if (event.action == MotionEvent.ACTION_DOWN && handleId != 0) {
            val view = findViewById<View>(handleId)
            val rect = getRectOnScreen(view)
            // taps on the drawer widget are left to the system
            // 抽屉控件的点击事件交给系统处理
            return if (rect.contains(x, y)) {
                super.dispatchTouchEvent(event)
            } else {
                false
            }
        }
        return super.dispatchTouchEvent(event)
    }
}