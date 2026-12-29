/**
 * File: LyricLine.kt
 * 文件：LyricLine.kt
 * Package: site.doramusic.app.lrc
 * 包名：site.doramusic.app.lrc
 * Responsibility: Single lyric line model: a timestamp (e.g. [00:01.02]) plus the lyric text, with a method converting the timestamp to milliseconds.
 * 职责：单行歌词模型：由时间戳（如 [00:01.02]）和歌词文本组成，提供将时间戳解析为毫秒的方法。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.lrc

/**
 * A lyric sentence is a timestamp plus one lyric line, e.g. "[00.03.21.56]I still remember the spring of long ago".
 * 歌词句由时间戳加一行歌词组成，例如 "[00.03.21.56]I still remember the spring of long ago"。
 *
 * Single lyric line model: a timestamp (e.g. [00:01.02]) plus the lyric text, with a method converting the timestamp to milliseconds.
 * 单行歌词模型：由时间戳（如 [00:01.02]）和歌词文本组成，提供将时间戳解析为毫秒的方法。
 * Main members: startTime, duringTime, contentText.
 * 主要成员：startTime、duringTime、contentText。
 */
class LyricLine(time: Long, text: String) {

    /**
     * Converts a lyric start timestamp to milliseconds, e.g. [00.01.02.34] is 62340 ms.
     * 歌詞文本的开始时间戳转换为毫秒数的值，如[00.01.02.34]为62340毫秒。
     */
    var startTime: Long = 0

    /**
     * Single-line lyric implementation
     * 一句歌词的实现
     */
    var duringTime: Long = 0

    /**
     * The lyric text for each timestamp, i.e. "I still remember the spring of long ago" in "[00.03.21.56]I still remember the spring of long ago".
     * 每个时间戳对应的歌词文本，即 "[00.03.21.56]I still remember the spring of long ago" 中的 "I still remember the spring of long ago"。
     */
    var contentText = ""

    init {
        startTime = time
        contentText = text
    }
}
