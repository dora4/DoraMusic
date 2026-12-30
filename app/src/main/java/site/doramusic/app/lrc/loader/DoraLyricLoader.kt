/**
 * File: DoraLyricLoader.kt
 * 文件：DoraLyricLoader.kt
 * Package: site.doramusic.app.lrc.loader
 * 包名：site.doramusic.app.lrc.loader
 * Responsibility: DoraMusic's official lyric loader implementation (reference only, not wired in): searches lyrics by title/artist and fetches lyrics by songId.
 * 职责：朵拉音乐官方歌词加载器实现（仅供参考，当前未接入）：按歌名/歌手搜索歌词并按 songId 获取歌词。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.lrc.loader

import site.doramusic.app.db.Music
import site.doramusic.app.lrc.LyricScroller
import site.doramusic.app.lrc.LyricScroller.LyricListener
import java.io.File

/**
 * DoraMusic's official lyric loader; reference only, not used.
 * 朵拉音乐官方歌词加载器，仅供参考，没有使用到。
 *
 * DoraMusic's official lyric loader implementation (reference only, not wired in): searches lyrics by title/artist and fetches lyrics by songId.
 * 朵拉音乐官方歌词加载器实现（仅供参考，当前未接入）：按歌名/歌手搜索歌词并按 songId 获取歌词。
 * Main members: searchLrc, musicName, artist, lrcSaveFileName, file, service, call, onSuccess.
 * 主要成员：searchLrc、musicName、artist、lrcSaveFileName、file、service、call、onSuccess。
 */
class DoraLyricLoader(scroller: LyricScroller, listener: LyricListener) : LyricLoader(scroller, listener) {

    /**
     * Searches lyric.
     * 搜索歌词。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return the resulting fun
     * @return 返回函数
     */
    override fun searchLrc(music: Music?) {
        if (music != null) {
            val musicName = music.musicName
            val artist = music.artist
            val lrcSaveFileName = "$artist - $musicName.lrc"
            val file = File("$LRC_SAVE_FOLDER/$lrcSaveFileName")
            if (file.exists()) {
                loadLocalLyric(file.absolutePath)
            } else {
                clearLocalLyric()
//                val service = RetrofitManager.getService(MusicService::class.java)
//                val call = service.searchLrc(musicName, artist)
//                call.enqueue(object: DoraCallback<DoraLyric>(){
//
//                    override fun onSuccess(body: DoraLyric) {
//                        val lrc = body.lrc
//                        if (TextUtils.isNotEmpty(lrc) &&
//                            TextUtils.isEqualTo(musicName, body.musicName) &&
//                            TextUtils.isEqualTo(artist, body.musicArtist) ) {
//                            Handler(Looper.getMainLooper()).post {
//                                val lyricSavePath = "$LRC_SAVE_FOLDER/$lrcSaveFileName"
//                                lyricScroller.loadSongLyric(lyricSavePath)
//                                lyricScroller.setLyricPlaybackListener(lyricListener)
//                            }
//                            saveLyric(lrc!!, lrcSaveFileName)
//                        }
//                    }
//
//                    override fun onFailure(code: Int, msg: String) {
//                        clearLocalLyric()
//                    }
//                })
            }
        }
    }

    /**
     * Searches lyric by song ID.
     * 搜索歌词按歌曲 ID。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @param lrcSaveFileName lyric save file name (String)
     * @param lrcSaveFileName 歌词保存文件名称（String）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun searchLrcBySongId(id: Long, lrcSaveFileName: String) {
//        val service = RetrofitManager.getService(MusicService::class.java)
//        val call = service.lyric(id)
//        call.enqueue(object: DoraCallback<DoraLyric>(){
//
//            override fun onSuccess(body: DoraLyric) {
//                val lrc = body.lrc
//                if (TextUtils.isNotEmpty(lrc)) {
//                    Handler(Looper.getMainLooper()).post {
//                        val lyricSavePath = "$LRC_SAVE_FOLDER/$lrcSaveFileName"
//                        lyricScroller.loadSongLyric(lyricSavePath)
//                        lyricScroller.setLyricPlaybackListener(lyricListener)
//                    }
//                    saveLyric(lrc!!, lrcSaveFileName)
//                }
//            }
//
//            override fun onFailure(code: Int, msg: String) {
//                clearLocalLyric()
//            }
//        })
    }
}