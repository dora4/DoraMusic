/**
 * File: FolderItemAdapter.kt
 * 文件：FolderItemAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Folder list adapter: binds directory rows and generates pinyin sort keys.
 * 职责：文件夹列表适配器：绑定目录条目并生成拼音排序键。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import com.chad.library.adapter.base.viewholder.BaseViewHolder

import site.doramusic.app.R
import site.doramusic.app.db.Folder

/**
 * FolderItemAdapter — List adapter.
 * FolderItemAdapter — 列表适配器。
 * Folder list adapter: binds directory rows and generates pinyin sort keys.
 * 文件夹列表适配器：绑定目录条目并生成拼音排序键。
 * Main members: getSortKey, convert.
 * 主要成员：getSortKey、convert。
 */
class FolderItemAdapter(list: MutableList<Folder>) : BaseSortItemAdapter<Folder>(
    R.layout.item_folder, list) {

    /**
     * Returns sort key.
     * 返回排序键。
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting string
     * @return 返回string
     */
    override fun getSortKey(data: Folder): String {
        return data.name
    }

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (Folder)
     * @param item 条目（Folder）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: Folder) {
        holder.setText(R.id.tv_folder_name, item.name)
        holder.setText(R.id.tv_folder_path, item.path)
    }
}
