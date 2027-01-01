/**
 * File: LyricLoader.kt
 * 文件：LyricLoader.kt
 * Package: site.doramusic.app.lrc.loader
 * 包名：site.doramusic.app.lrc.loader
 * Responsibility: Abstract lyric loader: manages local .lrc paths (download folder first, then the song's folder), creates directories, filters file names, searches online lyrics and saves lyric text.
 * 职责：抽象歌词加载器：管理本地 .lrc 文件路径（先已下载目录、后歌曲所在目录）、创建目录、过滤文件名、搜索在线歌词与保存歌词文本。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.lrc.loader

import dora.util.GlobalContext
import dora.util.IoUtils
import dora.util.LogUtils
import dora.util.TextUtils
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.db.Music
import site.doramusic.app.lrc.LyricScroller
import site.doramusic.app.lrc.LyricScroller.LyricListener
import java.io.File
import java.io.IOException
import java.util.regex.Pattern

/**
 * Abstract lyric loader.
 * 抽象的歌词加载器。
 *
 * Abstract lyric loader: manages local .lrc paths (download folder first, then the song's folder), creates directories, filters file names, searches online lyrics and saves lyric text.
 * 抽象歌词加载器：管理本地 .lrc 文件路径（先已下载目录、后歌曲所在目录）、创建目录、过滤文件名、搜索在线歌词与保存歌词文本。
 * Main members: lyricScroller, lyricListener, LRC_SAVE_FOLDER, FLAC, MP3, LRC, clearLocalLrc, loadLocalLrc.
 * 主要成员：lyricScroller、lyricListener、LRC_SAVE_FOLDER、FLAC、MP3、LRC、clearLocalLrc、loadLocalLrc。
 */
abstract class LyricLoader(protected var lyricScroller: LyricScroller, protected var lyricListener: LyricListener) {

    /**
     * Companion object — Media playback.
     * 伴生对象 — 媒体播放。
     * Abstract lyric loader: manages local .lrc paths (download folder first, then the song's folder), creates directories, filters file names, searches online lyrics and saves lyric text.
     * 抽象歌词加载器：管理本地 .lrc 文件路径（先已下载目录、后歌曲所在目录）、创建目录、过滤文件名、搜索在线歌词与保存歌词文本。
     * Main members: LRC_SAVE_FOLDER, FLAC, MP3, LRC.
     * 主要成员：LRC_SAVE_FOLDER、FLAC、MP3、LRC。
     */
    companion object {

        /**
         * lyric save folder: initialized to AppConfig.FOLDER_LRC.
         * 歌词保存文件夹：初始值为 AppConfig.FOLDER_LRC。
         */
        @JvmStatic
        protected val LRC_SAVE_FOLDER = AppConfig.FOLDER_LRC

        /**
         * flac: immutable constant; initialized to ".flac".
         * flac：不可变常量；初始值为 ".flac"。
         */
        protected const val FLAC = ".flac"

        /**
         * mp 3: immutable constant; initialized to ".mp3".
         * mp3：不可变常量；初始值为 ".mp3"。
         */
        protected const val MP3 = ".mp3"

        /**
         * lyric: immutable constant; initialized to ".lrc".
         * 歌词：不可变常量；初始值为 ".lrc"。
         */
        protected const val LRC = ".lrc"
    }

    /**
     * Clears local lyric.
     * 清空本地歌词。
     */
    fun clearLocalLyric() {
        loadLocalLyric(null)
    }

    /**
     * Loads local lyric.
     * 加载本地歌词。
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     */
    fun loadLocalLyric(path: String?) {
        lyricScroller.loadSongLyric(path)
        lyricScroller.setLyricPlaybackListener(lyricListener)
    }

    /**
     * Get the lyric path<br></br>
     * 获取歌词路径<br></br>
     * Looks in the download folder first, then in the folder of the song file.
     * 先从已下载文件夹中查找，如果不存在，则从歌曲文件所在文件夹查找。
     *
     * @return the path if present, otherwise null
     * @return 如果存在返回路径，否则返回null
     *
     * @param music the target Music entity
     * @param music 目标歌曲实体
     */
    fun getLyricFilePath(music: Music): String {
        var lrcFilePath = LRC_SAVE_FOLDER + getLyricFileName(music.artist, music.musicName)
        if (!exists(lrcFilePath)) {
            lrcFilePath = music.data.replace(FLAC, LRC).replace(MP3, LRC)
            if (!exists(lrcFilePath)) {
                lrcFilePath = ""
            }
        }
        return lrcFilePath
    }

    /**
     * Handles mkdirs.
     * 处理mkdirs。
     * @param dir directory (String)
     * @param dir 目录（String）
     * @return the resulting string
     * @return 返回string
     */
    private fun mkdirs(dir: String): String {
        val file = File(dir)
        if (!file.exists()) {
            file.mkdirs()
        }
        return dir
    }

    /**
     * Handles exists.
     * 处理exists。
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    private fun exists(path: String): Boolean {
        val file = File(path)
        return file.exists()
    }

    /**
     * Returns flac file name.
     * 返回flac 文件名称。
     * @param artist artist (String?)
     * @param artist 歌手（String?）
     * @param title title text
     * @param title 标题文本
     * @return the resulting string
     * @return 返回string
     */
    fun getFlacFileName(artist: String?, title: String?): String {
        return getFileName(artist, title) + FLAC
    }

    /**
     * Returns mp 3 file name.
     * 返回mp 3 文件名称。
     * @param artist artist (String?)
     * @param artist 歌手（String?）
     * @param title title text
     * @param title 标题文本
     * @return the resulting string
     * @return 返回string
     */
    fun getMp3FileName(artist: String?, title: String?): String {
        return getFileName(artist, title) + MP3
    }

    /**
     * Returns lyric file name.
     * 返回歌词文件名称。
     * @param artist artist (String?)
     * @param artist 歌手（String?）
     * @param title title text
     * @param title 标题文本
     * @return the resulting string
     * @return 返回string
     */
    fun getLyricFileName(artist: String?, title: String?): String {
        return getFileName(artist, title) + LRC
    }

    /**
     * Returns file name.
     * 返回文件名称。
     * @param artist artist (String?)
     * @param artist 歌手（String?）
     * @param title title text
     * @param title 标题文本
     * @return the resulting string
     * @return 返回string
     */
    fun getFileName(artist: String?, title: String?): String {
        var artist = artist
        var title = title
        if (TextUtils.isEmpty(artist)) {
            artist = GlobalContext.get().getString(R.string.unknown)
        }
        if (TextUtils.isEmpty(title)) {
            title = GlobalContext.get().getString(R.string.unknown)
        }
        artist = stringFilter(artist)
        title = stringFilter(title)
        return "$artist - $title"
    }

    /**
     * Filter special characters (\/:*?"<>|)
     * 过滤特殊字符(\/:*?"<>|)
     *
     * @param str str (String?)
     * @param str str 参数（类型 String?）
     * @return the resulting string, or null when unavailable
     * @return 返回string，不可用时为 null
     */
    private fun stringFilter(str: String?): String? {
        if (str == null) {
            return null
        }
        val regEx = "[/:*?\"<>|]"
        val p = Pattern.compile(regEx)
        val m = p.matcher(str)
        return m.replaceAll("")
    }

    /**
     * Searches lyric.
     * 搜索歌词。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     */
    abstract fun searchLrc(music: Music?)

    /**
     * Searches lyric by song ID.
     * 搜索歌词按歌曲 ID。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @param lrcSaveFileName lyric save file name (String)
     * @param lrcSaveFileName 歌词保存文件名称（String）
     */
    abstract fun searchLrcBySongId(id: Long, lrcSaveFileName: String)

    /**
     * Saves lyric.
     * 保存歌词。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param lyric lyric (String)
     * @param lyric 歌词（String）
     * @param lrcFileName lyric file name (String)
     * @param lrcFileName 歌词文件名称（String）
     * @return the resulting fun
     * @return 返回函数
     */
    protected fun saveLyric(lyric: String, lrcFileName: String) {
        val lyricFile = File("$LRC_SAVE_FOLDER/$lrcFileName")
        if (!lyricFile.parentFile?.exists()!!) {
            lyricFile.parentFile?.mkdirs()
        }
        try {
            IoUtils.write(lyric.toByteArray(), lyricFile.absolutePath)
        } catch (e: IOException) {
            // The cache write is best-effort: the lyric still shows for this session and is fetched again next time
            // 缓存写入属于尽力而为：本次播放仍可显示歌词，下次会重新获取
            LogUtils.w("LyricLoader", "save lyric cache failed: ${lyricFile.absolutePath}", e)
        }
    }
}