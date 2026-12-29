/**
 * File: HomeAdapter.kt
 * 文件：HomeAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Home feature grid adapter binding entry icons, labels and statistics numbers.
 * 职责：首页功能入口网格适配器，绑定各入口图标、名称与统计数字。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.content.res.ColorStateList
import androidx.appcompat.widget.AppCompatImageView
import android.widget.TextView
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R
import site.doramusic.app.ui.fragment.HomeFragment
import site.doramusic.app.util.ThemeSelector

/**
 * HomeAdapter — List adapter.
 * HomeAdapter — 列表适配器。
 * Home feature grid adapter binding entry icons, labels and statistics numbers.
 * 首页功能入口网格适配器，绑定各入口图标、名称与统计数字。
 * Main members: convert, themeColor.
 * 主要成员：convert、themeColor。
 */
class HomeAdapter : BaseQuickAdapter<HomeFragment.HomeItem, BaseViewHolder>(
    R.layout.item_home_module) {

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (HomeFragment.HomeItem)
     * @param item 条目（HomeFragment.HomeItem）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: HomeFragment.HomeItem) {
        holder.getView<AppCompatImageView>(R.id.iv_home_module_icon).apply {
            setImageResource(item.iconRes)
            val themeColor = ThemeSelector.getThemeColor(context)
            imageTintList = ColorStateList.valueOf(themeColor)
        }

        holder.getView<TextView>(R.id.tv_home_module_name).text = item.name
        holder.getView<TextView>(R.id.tv_home_module_num).text = "${item.musicNum}"
    }
}
