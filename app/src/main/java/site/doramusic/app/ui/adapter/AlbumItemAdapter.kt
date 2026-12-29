/**
 * File: AlbumItemAdapter.kt
 * 文件：AlbumItemAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Album list adapter: binds album rows and generates pinyin sort keys.
 * 职责：专辑列表适配器：绑定专辑条目并生成拼音排序键。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import com.chad.library.adapter.base.viewholder.BaseViewHolder

import site.doramusic.app.R
import site.doramusic.app.db.Album

/**
 * AlbumItemAdapter — List adapter.
 * AlbumItemAdapter — 列表适配器。
 * Album list adapter: binds album rows and generates pinyin sort keys.
 * 专辑列表适配器：绑定专辑条目并生成拼音排序键。
 * Main members: getSortKey, convert.
 * 主要成员：getSortKey、convert。
 */
class AlbumItemAdapter(list: MutableList<Album>) : BaseSortItemAdapter<Album>(
    R.layout.item_album, list) {

    /**
     * Returns sort key.
     * 返回排序键。
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting string
     * @return 返回string
     */
    override fun getSortKey(data: Album): String {
        return data.album_name
    }

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (Album)
     * @param item 条目（Album）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: Album) {
        holder.setText(R.id.tv_album_name, item.album_name)
        holder.setText(R.id.tv_album_number_of_songs,
            String.format(context.getString(R.string.items), item.number_of_songs))
    }
}
