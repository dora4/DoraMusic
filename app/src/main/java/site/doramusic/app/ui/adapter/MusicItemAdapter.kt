/**
 * File: MusicItemAdapter.kt
 * 文件：MusicItemAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Song list adapter: binds song rows and generates pinyin sort keys.
 * 职责：歌曲列表适配器：绑定歌曲条目并生成拼音排序键。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.view.View
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import dora.widget.DoraAudioWaveProgressBar

import site.doramusic.app.util.MusicUtils

import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.db.Music
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.UnplayableSongs
import site.doramusic.app.util.ThemeSelector

/**
 * MusicItemAdapter — List adapter.
 * MusicItemAdapter — 列表适配器。
 * Song list adapter: binds song rows and generates pinyin sort keys.
 * 歌曲列表适配器：绑定歌曲条目并生成拼音排序键。
 * Main members: getSortKey, convert, progressBar, skinThemeColor.
 * 主要成员：getSortKey、convert、progressBar、skinThemeColor。
 * Key behavior: Drives the audio player or playback service.
 * 关键行为：驱动音频播放器或播放服务。
 */
class MusicItemAdapter : BaseSortItemAdapter<Music>(R.layout.item_music) {

    /**
     * Returns sort key.
     * 返回排序键。
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting string
     * @return 返回string
     */
    override fun getSortKey(data: Music): String {
        return data.musicName
    }

    /**
     * Converts the target.
     * 转换目标。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (Music)
     * @param item 条目（Music）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: Music) {
        holder.setText(R.id.tv_music_name, item.musicName)
        holder.setText(R.id.tv_music_artist, item.artist)
        holder.setText(R.id.tv_music_duration, MusicUtils.formatTime(item.duration.toLong()))
        val progressBar = holder.getView<DoraAudioWaveProgressBar>(R.id.progressBar)
        val skinThemeColor = ThemeSelector.getThemeColor(context)
        progressBar.setColor(skinThemeColor)
        if (MediaManager.curMusicId == item.songId
            && MediaManager.playState == AppConfig.MPS_PLAYING
        ) {
            progressBar.visibility = View.VISIBLE
        } else {
            progressBar.visibility = View.GONE
        }
        // Unplayable songs are slightly greyed out as a visual hint only; taps and other interactions still work
        // 无法播放的歌曲整体变灰一点，仅视觉提示，不影响点击等任何操作
        holder.itemView.alpha = if (UnplayableSongs.isUnplayable(item.data)) 0.5f else 1f
    }
}
