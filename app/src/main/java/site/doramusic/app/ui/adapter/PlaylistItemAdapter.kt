/**
 * File: PlaylistItemAdapter.kt
 * 文件：PlaylistItemAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Play queue adapter: binds queue rows and generates pinyin sort keys.
 * 职责：播放列表适配器：绑定队列歌曲条目并生成拼音排序键。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.annotation.SuppressLint
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import dora.skin.SkinManager
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.COLOR_THEME
import site.doramusic.app.db.Music
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.UnplayableSongs
import site.doramusic.app.util.PrefsManager

/**
 * PlaylistItemAdapter — List adapter.
 * PlaylistItemAdapter — 列表适配器。
 * Play queue adapter: binds queue rows and generates pinyin sort keys.
 * 播放列表适配器：绑定队列歌曲条目并生成拼音排序键。
 * Main members: getSortKey, convert, tvIndex, vIndicator, prefsManager, themeColor.
 * 主要成员：getSortKey、convert、tvIndex、vIndicator、prefsManager、themeColor。
 * Key behavior: Reads or writes persisted preferences; Drives the audio player or playback service; Updates views or list rendering.
 * 关键行为：读写本地持久化偏好设置；驱动音频播放器或播放服务；更新视图或列表渲染。
 */
class PlaylistItemAdapter : BaseSortItemAdapter<Music>(R.layout.item_playlist) {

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
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    @SuppressLint("SetTextI18n")
    override fun convert(holder: BaseViewHolder, item: Music) {
        val tvIndex = holder.getView<TextView>(R.id.tvIndex)
        val vIndicator = holder.getView<View>(R.id.vIndicator)
        holder.getView<LinearLayout>(R.id.ll_playlist).background = ContextCompat
            .getDrawable(context, R.drawable.selector_item_common)
        tvIndex.text = "${holder.layoutPosition + 1}"
        holder.getView<TextView>(R.id.tvTitle).text = item.musicName
        holder.getView<TextView>(R.id.tvSubTitle).text = item.artist
        val prefsManager = PrefsManager(context)
        val themeColor = if (prefsManager.getSkinType() == 0) {
            prefsManager.getSkinColor()
        } else {
            SkinManager.getLoader().getColor(COLOR_THEME)
        }
        tvIndex.setTextColor(themeColor)
        vIndicator.setBackgroundColor(themeColor)
        if (MediaManager.curMusicId == item.songId && MediaManager.playState == AppConfig.MPS_PLAYING) {
            vIndicator.visibility = View.VISIBLE
        } else {
            vIndicator.visibility = View.INVISIBLE
        }
        // Unplayable songs are slightly greyed out as a visual hint only; taps and other interactions still work
        // 无法播放的歌曲整体变灰一点，仅视觉提示，不影响点击等任何操作
        holder.itemView.alpha = if (UnplayableSongs.isUnplayable(item.data)) 0.5f else 1f
    }
}
