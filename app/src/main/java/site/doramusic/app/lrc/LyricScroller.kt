/**
 * File: LyricScroller.kt
 * 文件：LyricScroller.kt
 * Package: site.doramusic.app.lrc
 * 包名：site.doramusic.app.lrc
 * Responsibility: Lyric display and scrolling controller: parses LRC text, locates the current line from playback progress, computes scroll positions and reports line changes via LyricListener.
 * 职责：歌词显示与滚动控制器：解析 LRC 文本、按播放进度定位当前句、计算自动滚动位置并通过 LyricListener 回调句子变化与跳转。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.lrc

import android.util.Log
import dora.util.LogUtils
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.util.*
import java.util.regex.Pattern

/**
 * Lyric display control.
 * 歌词的显示控制。
 *
 * Lyric display and scrolling controller: parses LRC text, locates the current line from playback progress, computes scroll positions and reports line changes via LyricListener.
 * 歌词显示与滚动控制器：解析 LRC 文本、按播放进度定位当前句、计算自动滚动位置并通过 LyricListener 回调句子变化与跳转。
 * Main members: lines, lyricListener, hasLocalLyric, indexOfCurrentSentence, bracketPattern, timePattern, charset, onLyricLoaded.
 * 主要成员：lines、lyricListener、hasLocalLyric、indexOfCurrentSentence、bracketPattern、timePattern、charset、onLyricLoaded。
 */
class LyricScroller {

    /**
     * The set of sentences.
     * 句子集合。
     */
    private val lines: ArrayList<LyricLine> = ArrayList()

    /**
     * lyric listener: initialized to null; type LyricListener?.
     * 歌词监听器：初始值为 null；类型为 LyricListener?。
     */
    private var lyricListener: LyricListener? = null

    /**
     * Whether local lyrics exist.
     * 是否有本地歌词。
     */
    private var hasLocalLyric = false

    /**
     * Index of the currently playing lyric sentence in the sentence list.
     * 当前正在播放的歌词句子的在句子集合中的索引号。
     */
    private var indexOfCurrentSentence = -1

    /**
     * A cached regex that captures the content inside [] without the brackets.
     * 用于缓存的一个正则表达式对象，识别[]中的内容，不包括中括号。
     */
    private val bracketPattern = Pattern
        .compile("(?<=\\[).*?(?=])")

    /**
     * Holds the current time pattern.
     * 保存当前的time pattern。
     */
    private val timePattern = Pattern
        .compile("(?<=\\[)(\\d{2}:\\d{2}\\.?\\d{0,3})(?=])")

    /**
     * charset: initialized to "utf-8".
     * charset：初始值为 "utf-8"。
     */
    private val charset = "utf-8"

    /**
     * Listener that notifies outsiders of lyric load and change events.
     * 用于向外通知歌词载入、变化的监听器。
     *
     * Lyric display and scrolling controller: parses LRC text, locates the current line from playback progress, computes scroll positions and reports line changes via LyricListener.
     * 歌词显示与滚动控制器：解析 LRC 文本、按播放进度定位当前句、计算自动滚动位置并通过 LyricListener 回调句子变化与跳转。
     * Main members: onLyricLoaded, onLyricSentenceChanged.
     * 主要成员：onLyricLoaded、onLyricSentenceChanged。
     */
    interface LyricListener {

        /**
         * Called when lyrics are loaded.
         * 歌词载入时调用。
         *
         * @param lyricLines     all lyric sentences after processing the lyric text
         * @param lyricLines     歌词文本处理后的所有歌词句子
         * @param indexOfCurSentence index of the currently playing sentence within the sentence list
         * @param indexOfCurSentence 正在播放的句子在句子集合中的索引号
         */
        fun onLyricLoaded(
            lyricLines: MutableList<LyricLine>,
            indexOfCurSentence: Int
        )

        /**
         * Called when the lyric changes.
         * 歌词变化时调用。
         *
         * @param indexOfCurSentence index of the currently playing sentence within the sentence list
         * @param indexOfCurSentence 正在播放的句子在句子集合中的索引号
         */
        fun onLyricSentenceChanged(indexOfCurSentence: Int)
    }

    /**
     * lyric sentences: initialized to lines; type List<LyricLine> get().
     * 歌词 sentences：初始值为 lines；类型为 List<LyricLine> get()。
     */
    val lyricSentences: List<LyricLine>
        get() = lines

    /**
     * Sets lyric listener.
     * 设置歌词监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun setLyricPlaybackListener(listener: LyricListener?) {
        lyricListener = listener
    }

    /**
     * Releases the listener and the parsed lyric lines held by the scroller.
     * 释放滚动器持有的监听器与已解析歌词。
     * Called when the player page is disposed so the detached views can be collected.
     * 播放页释放时调用，使已分离的视图能够被回收。
     * @return the resulting fun
     * @return 返回函数
     */
    fun release() {
        // Clear the callback first so later notifyTime calls do nothing
        // 先清空回调，后续 notifyTime 调用不再产生任何动作
        lyricListener = null
        lines.clear()
        indexOfCurrentSentence = -1
        hasLocalLyric = false
    }

    /**
     * Reads and parses the lyric text from the lyric file path.
     * 根据歌词文件的路径，读取出歌词文本并解析。
     *
     * @param lyricPath lyric file path
     * @param lyricPath 歌词文件路径
     * @return true if lyrics exist, false otherwise
     * @return true表示存在歌词，false表示不存在歌词
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     */
    fun loadSongLyric(lyricPath: String?): Boolean {
        hasLocalLyric = false
        lines.clear()
        if (lyricPath != null) {
            val file = File(lyricPath)
            if (file.exists()) {
                Log.i(TAG, "歌词文件存在")
                hasLocalLyric = true
                try {
                    val fr = FileInputStream(file)
                    val isr = InputStreamReader(fr, charset)
                    val br = BufferedReader(isr)
                    var line: String
                    // Analyze the lyric text line by line
                    // 逐行分析歌词文本
                    while ((br.readLine().also { line = it }) != null) {
                        Log.i(TAG, "lyric line:$line")
                        parseLine(line)
                    }
                    // Sorts the sentence list by time
                    // 按时间排序句子集合
                    lines.sortWith { object1, object2 ->
                        // Inline anonymous compare class
                        // 内嵌，匿名的compare类
                        if (object1.startTime > object2
                                .startTime
                        ) {
                            1
                        } else if (object1.startTime < object2
                                .startTime
                        ) {
                            -1
                        } else {
                            0
                        }
                    }
                    for (i in 0 until lines.size - 1) {
                        lines[i].duringTime = lines[i + 1].startTime
                    }
                    lines[lines.size - 1]
                        .duringTime = Int.MAX_VALUE.toLong()
                    fr.close()
                } catch (e: Exception) {
                    // Keep the lyrics parsed so far: a truncated or locked file still shows partial lines
                    // 保留已解析的歌词：文件被截断或被占用时仍可显示已读到的部分
                    LogUtils.e("LyricScroller", "read local lyric file failed", e)
                }
            } else {
                Log.i(TAG, "歌词文件不存在")
            }
        }
        // If anyone is listening, notify that lyrics finished loading and pass the loaded sentence list
        // 如果有谁在监听，通知它歌词载入完啦，并把载入的句子集合也传递过去
        if (lyricListener != null) {
            lyricListener!!.onLyricLoaded(
                lines,
                indexOfCurrentSentence
            )
        }
        if (hasLocalLyric) {
            Log.i(
                TAG, ("Lyric file existed.Lyric has " + lines.size
                        + " Sentences")
            )
        } else {
            Log.i(TAG, "Lyric file does not existed")
        }
        return hasLocalLyric
    }

    /**
     * Computes which sentence in the list corresponds to the elapsed milliseconds, then notifies listeners of the playback position.
     * 根据传递过来的已播放的毫秒数，计算应当对应到句子集合中的哪一句，再通知监听者播放到的位置。
     *
     * @param millisecond elapsed playback time in milliseconds
     * @param millisecond 已播放的毫秒数
     */
    fun notifyTime(millisecond: Long) {
        if (hasLocalLyric && (lines.isNotEmpty())) {
            val newLyricIndex = seekSentenceIndex(millisecond)
            // when the found lyric is not the current sentence
            // 当找到的歌词不是当前句时
            if (newLyricIndex != -1 && newLyricIndex != indexOfCurrentSentence) {
                // Notify that the lyric has moved to another line!
                // 告诉一声，歌词已经变成另外一句啦！
                lyricListener?.onLyricSentenceChanged(newLyricIndex)
                indexOfCurrentSentence = newLyricIndex
            }
        }
    }

    /**
     * Handles seek sentence index.
     * 处理跳转进度歌词句索引。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param millisecond elapsed milliseconds
     * @param millisecond 已流逝的毫秒数
     * @return the resulting int
     * @return 返回int
     */
    private fun seekSentenceIndex(millisecond: Long): Int {
        var findStart = 0
        // if lyrics were already set, start from the current position
        // 已设置过歌词时，从当前位置开始
        if (indexOfCurrentSentence >= 0) {
            findStart = indexOfCurrentSentence
        }
        try {
            val lyricTime = lines[findStart].startTime
            // when the requested time is after the current subtitle time
            // 当请求时间在当前字幕时间之后时
            if (millisecond > lyricTime) {
                // If the start position is already the last sentence, return it directly.
                // 如果开始位置经是最后一句了，直接返回最后一句。
                if (findStart == (lines.size - 1)) {
                    return findStart
                }
                var newIndex = findStart + 1
                // Finds the first lyric whose start time is after the given time
                // 找到第一句开始时间大于输入时间的歌词
                while ((newIndex < lines.size
                            && lines[newIndex].startTime <= millisecond)
                ) {
                    ++newIndex
                }
                // The sentence before this lyric is the one we want.
                // 这句歌词的前一句就是我们要找的了。
                return newIndex - 1
            // when the requested time is before the current subtitle time
            // 当请求时间在当前字幕时间之前时
            } else if (millisecond < lyricTime) {
                // If the start position is already the first sentence, return it directly.
                // 如果开始位置经是第一句了，直接返回第一句。
                if (findStart == 0) {
                    return 0
                }
                var new_index = findStart - 1
                // Finds the lyric whose start time is before the given time
                // 找到开始时间小于输入时间的歌词
                while ((new_index > 0
                            && lines[new_index].startTime > millisecond)
                ) {
                    --new_index
                }
                // That's the one.
                // 就是它了。
                return new_index
            // no need to look further
            // 无需继续查找
            } else {
                return findStart
            }
        } catch (e: IndexOutOfBoundsException) {
            // Lyrics were replaced between two frames; the old index is no longer valid, so restart from line 0
            // 两帧之间歌词已被替换，旧索引失效，因此从第 0 行重新开始
            LogUtils.w("LyricScroller", "lyric line index out of bounds after reload, return 0", e)
            Log.i(TAG, "新的歌词载入了，所以产生了越界错误，不用理会，返回0")
            return 0
        }
    }

    /**
     * Parse each lyric line; one line of text may correspond to several timestamps.
     * 解析每行歌词文本,一行文本歌词可能对应多个时间戳。
     *
     * Notes:
     * 说明：
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param line line (String)
     * @param line line 参数（类型 String）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun parseLine(line: String) {
        if ((line == "")) {
            return
        }
        var content: String
        val timeLength: Int
        var index: Int
        val matcher = timePattern.matcher(line)
        // index of the last time tag
        // 上一个时间标签的索引
        var lastIndex = -1
        // length of the last time tag
        // 上一个时间标签的长度
        var lastLength = -1
        // One text line may map to several timestamps, e.g. "[01:02.3][01:11:22.import site.doramusic.app.R;]In this bright spring sunshine"
        // 一行文本歌词可能对应多个时间戳，如“[01:02.3][01:11:22.import site.doramusic.app.R;]在这阳光明媚的春天里”
// One line may hold several sentences, e.g. "[01:02.3]In this bright spring sunshine[01:02:22.33]my tears keep falling"
// 一行也可能包含多个句子，如“[01:02.3]在这阳光明媚的春天里[01:02:22.33]我的眼泪忍不住流淌”
        val times: MutableList<String> =
            ArrayList()
        // Finds all timestamps in this line and stores them in times
        // 寻找出本行所有时间戳，存入times中
        // matches the contents inside brackets, e.g. 01:02.3, 01:11:22.33
        // 匹配中括号内的内容，例如 01:02.3、01:11:22.33
        while (matcher.find()) {
            val s = matcher.group()
            index = line.indexOf("[$s]")
            // a larger value than last time means something else sits in between
            // 比上一个时间大很多说明中间夹了其它内容
            if (lastIndex != -1 && index - lastIndex > lastLength + 2) {
// This is where segmentation starts
// 这个时候就要分段了
                content = trimBracket(
                    line.substring(
                        lastIndex + lastLength + 2, index
                    )
                )
                // stores one sentence per timestamp into the sentence list
                // 按时间戳逐句存入句子列表
                for (string: String in times) {
                    val t = parseTime(string)
                    if (t != -1L) {
                        Log.i(
                            TAG,
                            "line content match-->$content"
                        )
                        lines.add(LyricLine(t, content))
                    }
                }
                times.clear()
            }
            times.add(s)
            lastIndex = index
            lastLength = s.length
            Log.i(TAG, "time match--->$s")
        }
        // An empty list means no tags were extracted from this line
        // 如果列表为空，则表示本行没有分析出任何标签
        if (times.isEmpty()) {
            return
        }
        timeLength = lastLength + 2 + lastIndex
        if (timeLength > line.length) {
            content = trimBracket(line.substring(line.length))
        } else {
            content = trimBracket(line.substring(timeLength))
        }
        Log.i(TAG, "line content match-->$content")
        // Stores one sentence per timestamp into the sentence list
        // 将每个时间戳对应的一份句子存入句子集合
        for (s: String in times) {
            val t = parseTime(s)
            if (t != -1L) {
                lines.add(LyricLine(t, content))
            }
        }
    }

    /**
     * Removes [XXX]-style segments from the given string.
     * 去除指定字符串中包含[XXX]形式的字符串。
     *
     * @param content content (String)
     * @param content 内容（String）
     * @return the resulting string
     * @return 返回string
     */
    private fun trimBracket(content: String): String {
        var s: String
        var result = content
        val matcher = bracketPattern.matcher(content)
        while (matcher.find()) {
            s = matcher.group()
            result = result.replace("[$s]", "")
        }
        return result
    }

    /**
     * Converts a lyric timestamp string into milliseconds, e.g. 00:01:23.45.
     * 将歌词的时间字符串转化成毫秒数，如果参数是00:01:23.45。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param strTime str time (String)
     * @param strTime str time 参数（类型 String）
     * @return the resulting long
     * @return 返回长按
     */
    private fun parseTime(strTime: String): Long {
        var beforeDot = "00:00:00"
        var afterDot: String? = "0"
        // Splits the string at the decimal point into whole seconds and a fractional part.
        // 将字符串按小数点拆分成整秒部分和小数部分。
        val dotIndex = strTime.indexOf(".")
        when {
            dotIndex < 0 -> {
                beforeDot = strTime
            }
            dotIndex == 0 -> {
                afterDot = strTime.substring(1)
            }
            else -> {
                beforeDot = strTime.substring(0, dotIndex) // 00:01:23
                afterDot = strTime.substring(dotIndex + 1) // 45
            }
        }
        var intSeconds: Long = 0
        var counter = 0
        while (beforeDot.isNotEmpty()) {
            val colonPos = beforeDot.indexOf(":")
            try {
                // found the colon.
                // 找到了冒号。
                if (colonPos > 0) {
                    intSeconds *= 60
                    intSeconds += Integer.valueOf(
                        beforeDot.substring(
                            0,
                            colonPos
                        )
                    ).toLong()
                    beforeDot = beforeDot.substring(colonPos + 1)
                // not found: the remainder is treated as one value.
                // 未找到：剩余部分整体当作一个值。
                } else if (colonPos < 0) {
                    intSeconds *= 60
                    intSeconds += Integer.valueOf(beforeDot).toLong()
                    beforeDot = ""
                // the first character is the colon, impossible!
                // 第一个字符就是冒号，不可能出现！
                } else {
                    return -1
                }
            } catch (e: NumberFormatException) {
                // Malformed timestamp in this line: skip the line instead of failing the whole lyric
                // 该行时间戳格式错误：跳过这一行，而不是让整首歌词解析失败
                LogUtils.w("LyricScroller", "invalid lyric timestamp: $beforeDot", e)
                return -1
            }
            ++counter
            // will not exceed hours, minutes and seconds.
            // 不会超过时、分、秒三级。
            if (counter > 3) {
                return -1
            }
        }
        val totalTime = String.format("%d.%s", intSeconds, afterDot)
        // converts to decimal 83.45
        // 转换为小数 83.45
        val doubleSeconds = java.lang.Double.valueOf(totalTime)
        // converts to milliseconds 8345
        // 换算为毫秒 8345
        return (doubleSeconds * 1000).toLong()
    }

    /**
     * Companion object — Media playback.
     * 伴生对象 — 媒体播放。
     * Lyric display and scrolling controller: parses LRC text, locates the current line from playback progress, computes scroll positions and reports line changes via LyricListener.
     * 歌词显示与滚动控制器：解析 LRC 文本、按播放进度定位当前句、计算自动滚动位置并通过 LyricListener 回调句子变化与跳转。
     * Main members: TAG.
     * 主要成员：TAG。
     */
    companion object {
        /**
         * tag: initialized to LyricScroller::class.java.simpleName.
         * 标签：初始值为 LyricScroller::class.java.simpleName。
         */
        private val TAG = LyricScroller::class.java.simpleName
    }
}