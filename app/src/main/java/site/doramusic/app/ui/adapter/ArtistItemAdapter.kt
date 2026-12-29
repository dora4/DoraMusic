/**
 * File: ArtistItemAdapter.kt
 * 文件：ArtistItemAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Artist list adapter: binds artist rows and generates pinyin sort keys.
 * 职责：歌手列表适配器：绑定歌手条目并生成拼音排序键。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import com.chad.library.adapter.base.viewholder.BaseViewHolder

import site.doramusic.app.R
import site.doramusic.app.db.Artist

/**
 * ArtistItemAdapter — List adapter.
 * ArtistItemAdapter — 列表适配器。
 * Artist list adapter: binds artist rows and generates pinyin sort keys.
 * 歌手列表适配器：绑定歌手条目并生成拼音排序键。
 * Main members: getSortKey, convert.
 * 主要成员：getSortKey、convert。
 */
class ArtistItemAdapter(list: MutableList<Artist>) : BaseSortItemAdapter<Artist>(
    R.layout.item_artist, list) {

    /**
     * Returns sort key.
     * 返回排序键。
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting string
     * @return 返回string
     */
    override fun getSortKey(data: Artist): String {
        return data.name
    }

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (Artist)
     * @param item 条目（Artist）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: Artist) {
        holder.setText(R.id.tv_artist_name, item.name)
        holder.setText(R.id.tv_artist_number_of_tracks,
            String.format(context.getString(R.string.items), item.number_of_tracks))
    }
}
