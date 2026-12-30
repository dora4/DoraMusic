/**
 * File: LyricAdapter.kt
 * 文件：LyricAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Lyric BaseAdapter: holds the lyric sentence list, the highlighted sentence index and the empty state for the lyric list view.
 * 职责：歌词 BaseAdapter：管理歌词句子集合、当前高亮句索引与空态，供歌词列表视图使用。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import site.doramusic.app.R
import site.doramusic.app.lrc.LyricLine
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.util.ThemeSelector
import java.util.*

/**
 * LyricAdapter — List adapter.
 * LyricAdapter — 列表适配器。
 * Lyric BaseAdapter: holds the lyric sentence list, the highlighted sentence index and the empty state for the lyric list view.
 * 歌词 BaseAdapter：管理歌词句子集合、当前高亮句索引与空态，供歌词列表视图使用。
 * Main members: context, lyricLines, indexOfCurrentSentence, currentSize, notCurrentSize, isEmpty, getCount, setLyric.
 * 主要成员：context、lyricLines、indexOfCurrentSentence、currentSize、notCurrentSize、isEmpty、getCount、setLyric。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class LyricAdapter(private var context: Context) : BaseAdapter() {

    /**
     * The collection of lyric sentences.
     * 歌词句子集合。
     */
    private var lyricLines: MutableList<LyricLine> = ArrayList()

    /**
     * Current sentence index.
     * 当前的句子索引号。
     */
    private var indexOfCurrentSentence: Int = 0

    /**
     * 20sp。
     */
    private var currentSize = 20f

    /**
     * 17sp。
     */
    private var notCurrentSize = 17f

    init {
        indexOfCurrentSentence = 0
    }

    /**
     * Checks whether empty.
     * 判断是否空。
     * @return true when empty holds
     * @return 当空成立时为 true
     */
    override fun isEmpty(): Boolean {
        return lyricLines.size == 0
    }

    /**
     * Returns count.
     * 返回数量。
     * @return the resulting int
     * @return 返回int
     */
    override fun getCount(): Int {
        return lyricLines.size
    }

    /**
     * Set the lyrics, called externally,
     * 设置歌词，由外部调用，
     *
     * @param lyric lyric (MutableList<LyricLine>?)
     * @param lyric 歌词（MutableList<LyricLine>?）
     */
    fun setLyricContent(lyric: MutableList<LyricLine>?) {
        lyricLines.clear()
        if (lyric != null) {
            lyricLines.addAll(lyric)
        }
        indexOfCurrentSentence = 0
    }

    /**
     * Checks whether enabled.
     * 判断是否enabled。
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @return true when enabled holds
     * @return 当enabled成立时为 true
     */
    override fun isEnabled(position: Int): Boolean {
        // Disable clicking on list items
        // 禁止在列表条目上点击
        return false
    }

    /**
     * Clears the current state.
     * 清空当前状态。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     */
    fun clear() {
        lyricLines.clear()
        // Notifies the adapter that data changed so the list redraws
        // 通知适配器数据已变化，触发列表重绘
        notifyDataSetChanged()
    }

    /**
     * Returns item.
     * 返回条目。
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @return the resulting any
     * @return 返回any
     */
    override fun getItem(position: Int): Any {
        return lyricLines[position].contentText
    }

    /**
     * Returns item ID.
     * 返回条目 ID。
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @return the resulting long
     * @return 返回长按
     */
    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    /**
     * Returns view.
     * 返回视图。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @param convertView convert view (View?)
     * @param convertView 转换视图（View?）
     * @param parent parent (ViewGroup)
     * @param parent parent 参数（类型 ViewGroup）
     * @return the resulting view
     * @return 返回视图
     */
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        var convertView = convertView
        val holder: ViewHolder
        if (convertView == null) {
            holder = ViewHolder()
            val inflater = context
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            convertView = inflater.inflate(R.layout.item_lyric_line, null)
            holder.lyricLine = convertView!!.findViewById(R.id.tv_lyric_line)
            convertView.tag = holder
        } else {
            holder = convertView.tag as ViewHolder
        }
        if (position >= 0 && position < lyricLines.size) {
            holder.lyricLine!!.text = lyricLines[position]
                .contentText
        }
        if (indexOfCurrentSentence == position) {
            val prefsManager = PrefsManager(context)
            val skinType = prefsManager.getSkinType()
            // The currently playing sentence is white and larger
            // 当前播放到的句子设置为白色，字体大小更大
            if (skinType == 0) {
                val skinColor = prefsManager.getSkinColor()
                holder.lyricLine!!.setTextColor(context.resources.getColor(skinColor))
            } else {
                val skinThemeColor = ThemeSelector.getThemeColor(context)
                holder.lyricLine!!.setTextColor(context.resources.getColor(skinThemeColor))
            }
            holder.lyricLine!!.textSize = currentSize
        } else {
            // Other sentences are dimmed with a smaller font size
            // 其他的句子设置为暗色，字体大小较小
            holder.lyricLine!!.setTextColor(
                context.resources.getColor(
                    R.color.trans_white
                )
            )
            holder.lyricLine!!.textSize = notCurrentSize
        }
        return convertView
    }

    /**
     * Sets current sentence index.
     * 设置当前歌词句索引。
     * @param index index of the item
     * @param index 条目在列表中的索引
     */
    fun setCurrentLyricSentenceIndex(index: Int) {
        indexOfCurrentSentence = index
    }

    /**
     * ViewHolder — List adapter.
     * ViewHolder — 列表适配器。
     * Lyric BaseAdapter: holds the lyric sentence list, the highlighted sentence index and the empty state for the lyric list view.
     * 歌词 BaseAdapter：管理歌词句子集合、当前高亮句索引与空态，供歌词列表视图使用。
     * Main members: lyricLine.
     * 主要成员：lyricLine。
     */
    inner class ViewHolder {
        /**
         * lyric line: initialized to null; type TextView?.
         * 歌词 line：初始值为 null；类型为 TextView?。
         */
        var lyricLine: TextView? = null
    }
}
