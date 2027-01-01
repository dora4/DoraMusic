/**
 * File: ColorAdapter.kt
 * 文件：ColorAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Skin color grid adapter binding color swatches for selection.
 * 职责：换肤颜色网格适配器，绑定色块供用户点选。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder

import site.doramusic.app.R
import site.doramusic.app.ui.activity.ColorPickerActivity

/**
 * ColorAdapter — List adapter.
 * ColorAdapter — 列表适配器。
 * Skin color grid adapter binding color swatches for selection.
 * 换肤颜色网格适配器，绑定色块供用户点选。
 * Main members: selectedPosition, convert, ivChoiceColorSkinBg, tvChoiceColorColorName, ivChoiceColorSkinSelect.
 * 主要成员：selectedPosition、convert、ivChoiceColorSkinBg、tvChoiceColorColorName、ivChoiceColorSkinSelect。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class ColorAdapter : BaseQuickAdapter<ColorPickerActivity
    .ColorData, BaseViewHolder>(R.layout.item_choose_color) {

    /**
     * Used externally, cannot be private.
     * 外部要用，不能private。
     */
    // selected position
    // 选中位置
    var selectedPosition = 0

    /**
     * Converts the target.
     * 转换目标。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (ColorPickerActivity.ColorData)
     * @param item 条目（ColorPickerActivity.ColorData）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: ColorPickerActivity.ColorData) {
        val ivChoiceColorSkinBg = holder.getView(R.id.iv_color_picker_skin_bg) as ImageView
        val tvChoiceColorColorName = holder.getView(R.id.tv_color_picker_color_name) as TextView
        val ivChoiceColorSkinSelect = holder.getView(R.id.iv_color_picker_skin_select) as ImageView
        ivChoiceColorSkinBg.setImageDrawable(item.backgroundDrawable)
        tvChoiceColorColorName.text = item.colorName
        if (getItemPosition(item) == selectedPosition) {
            ivChoiceColorSkinSelect.visibility = View.VISIBLE
        } else {
            ivChoiceColorSkinSelect.visibility = View.GONE
        }
    }
}
