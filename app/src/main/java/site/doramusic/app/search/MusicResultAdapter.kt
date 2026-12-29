/**
 * File: MusicResultAdapter.kt
 * 文件：MusicResultAdapter.kt
 * Package: site.doramusic.app.search
 * 包名：site.doramusic.app.search
 * Responsibility: Adapter for local scan results: selects songs to add to the library; because scanning happens before rows exist in the music table, database ids are not used as the selection key.
 * 职责：本地歌曲扫描结果适配器：勾选待加入曲库的歌曲；因扫描阶段尚未写入 music 表，故不以数据库 id 作为选择依据。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.search

import android.widget.TextView
import androidx.core.content.ContextCompat
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R
import site.doramusic.app.db.Music

/**
 * Adapter for local music scan results.
 * 本地音乐扫描结果 Adapter。
 *
 * Note:
 * 注意：
 * Music rows from the scan phase are not yet written to the local music database,
 * 扫描阶段的 Music 还没有写入本地 music 数据库，
 * so Music.id cannot be used to determine the selected state.
 * 所以不能使用 Music.id 判断选中状态。
 *
 * Uses Music.data (absolute song file path) as the unique key.
 * 使用 Music.data（歌曲文件绝对路径）作为唯一 Key。
 *
 * Adapter for local scan results: selects songs to add to the library; because scanning happens before rows exist in the music table, database ids are not used as the selection key.
 * 本地歌曲扫描结果适配器：勾选待加入曲库的歌曲；因扫描阶段尚未写入 music 表，故不以数据库 id 作为选择依据。
 * Main members: selectedIds, listener, onChecked, convert, key, selected.
 * 主要成员：selectedIds、listener、onChecked、convert、key、selected。
 */
class MusicResultAdapter(
    list: MutableList<Music>,
    private val selectedIds: Set<String>,
    private val listener: Listener
) : BaseQuickAdapter<Music, BaseViewHolder>(
    R.layout.item_music_result,
    list
) {

    /**
     * Listener — List adapter.
     * Listener — 列表适配器。
     * Adapter for local scan results: selects songs to add to the library; because scanning happens before rows exist in the music table, database ids are not used as the selection key.
     * 本地歌曲扫描结果适配器：勾选待加入曲库的歌曲；因扫描阶段尚未写入 music 表，故不以数据库 id 作为选择依据。
     * Main members: onChecked.
     * 主要成员：onChecked。
     */
    interface Listener {

        /**
         * Callback for checked.
         * checked的回调。
         * @param song information about the song
         * @param song 歌曲信息
         */
        fun onChecked(song: Music)
    }

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (Music)
     * @param item 条目（Music）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(
        holder: BaseViewHolder,
        item: Music
    ) {

        /**
         * Song title.
         * 歌曲名称。
         */
        holder.setText(
            R.id.tv_song_title,
            item.musicName ?: ContextCompat.getString(context, R.string.unknown)
        )

        /**
         * Artists.
         * 歌手。
         */
        holder.setText(
            R.id.tv_song_subtitle,
            item.artist ?: ContextCompat.getString(context, R.string.unknown)
        )

        /**
         * Uses the file path to determine the selected state.
         * 使用文件路径判断选中状态。
         *
         * item.id is not used.
         * 不使用 item.id。
         */
        val key = item.data

        val selected =
            !key.isNullOrBlank() &&
                    selectedIds.contains(key)

        /**
         * Update the button text.
         * 更新按钮文字。
         */
        holder.setText(
            R.id.tv_song_check,
            if (selected) {
                context.getString(R.string.result_adapter_selected)
            } else {
                context.getString(R.string.result_adapter_add)
            }
        )
        holder.setTextColor(
            R.id.tv_song_check,
            if (selected) {
                context.getColor(dora.widget.colors.R.color.gray)
            } else {
                context.getColor(R.color.colorDefault)
            }
        )
        /**
         * Tap the whole row.
         * 点击整行。
         */
        holder.itemView.setOnClickListener {
            listener.onChecked(item)
        }

        /**
         * Tap the add / selected button.
         * 点击添加 / 已选择按钮。
         */
        holder.getView<TextView>(
            R.id.tv_song_check
        ).setOnClickListener {
            listener.onChecked(item)
        }
    }
}