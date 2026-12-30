/**
 * File: UnplayableSongs.kt
 * 文件：UnplayableSongs.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Per-session set of unplayable songs: records failed songs keyed by absolute file path and clears them when prepare succeeds, used for list grey-out and auto-skip.
 * 职责：会话内「无法播放」歌曲集合：以文件绝对路径为键记录播放失败歌曲，成功准备播放时清除，供列表置灰与自动跳过使用。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import java.util.Collections
import java.util.HashSet

/**
 * Records unplayable songs within the session (keyed by absolute file path).
 * 会话内记录「无法播放」的歌曲（以文件绝对路径为 key）。
 * Set when playback fails and cleared when prepare succeeds, giving a visual grey-out of the list item.
 * 播放失败时标记，成功准备播放时清除，用于列表 item 变灰的直观提示。
 * In-memory only: does not block taps; the next tap restores normal display if the song is playable.
 * 仅内存态：不阻塞点击，下次点击若可播会自动恢复正常显示。
 *
 * Per-session set of unplayable songs: records failed songs keyed by absolute file path and clears them when prepare succeeds, used for list grey-out and auto-skip.
 * 会话内「无法播放」歌曲集合：以文件绝对路径为键记录播放失败歌曲，成功准备播放时清除，供列表置灰与自动跳过使用。
 * Main members: paths, markUnplayable, markPlayable, isUnplayable.
 * 主要成员：paths、markUnplayable、markPlayable、isUnplayable。
 */
object UnplayableSongs {

    /**
     * paths: used by synchronizedSet, add, remove, contains.
     * paths：被 synchronizedSet、add、remove、contains 使用。
     */
    private val paths = Collections.synchronizedSet(HashSet<String>())

    /**
     * Marks as unplayable, returns whether it was newly added
     * 标记为不可播放，返回是否为新增标记
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    @JvmStatic
    fun markUnplayable(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return paths.add(path)
    }

    /**
     * Clears the unplayable flag, returning whether a recovery actually happened
     * 清除不可播放标记，返回是否确实恢复了歌曲
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    @JvmStatic
    fun markPlayable(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return paths.remove(path)
    }

    /**
     * Checks whether unplayable.
     * 判断是否unplayable。
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     * @return true when unplayable holds
     * @return 当unplayable成立时为 true
     */
    @JvmStatic
    fun isUnplayable(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return paths.contains(path)
    }
}
