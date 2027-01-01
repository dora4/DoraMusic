/**
 * File: DoraLyric.kt
 * 文件：DoraLyric.kt
 * Package: site.doramusic.app.lrc
 * 包名：site.doramusic.app.lrc
 * Responsibility: Lyric data model carrying a song's lyric text and metadata.
 * 职责：歌词数据模型，承载一首歌的歌词文本与元信息。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.lrc

/**
 * DoraLyric — Data model.
 * DoraLyric — 数据模型。
 * Lyric data model carrying a song's lyric text and metadata.
 * 歌词数据模型，承载一首歌的歌词文本与元信息。
 * Main members: musicId, musicName, musicArtist, lrc.
 * 主要成员：musicId、musicName、musicArtist、lrc。
 */
class DoraLyric {

    /**
     * music ID: initialized to null; type String?.
     * 歌曲 ID：初始值为 null；类型为 String?。
     */
    var musicId: String? = null

    /**
     * music name: initialized to null; type String?.
     * 歌曲名称：初始值为 null；类型为 String?。
     */
    var musicName: String? = null

    /**
     * music artist: initialized to null; type String?.
     * 歌曲歌手：初始值为 null；类型为 String?。
     */
    var musicArtist: String? = null
    
    /**
     * lyric: initialized to null; type String?.
     * 歌词：初始值为 null；类型为 String?。
     */
    var lrc: String? = null
}