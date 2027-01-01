/**
 * File: PlayStatManager.kt
 * 文件：PlayStatManager.kt
 * Package: site.doramusic.app.stat
 * 包名：site.doramusic.app.stat
 * Responsibility: Listening stats manager: writes full/partial playback records, runs day/month/year SQL aggregate queries and reports playback analytics events.
 * 职责：听歌统计管理器：写入完整/部分播放记录，按日/月/年时间范围查询 SQL 聚合统计并上报播放埋点事件。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.stat

import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import site.doramusic.app.track.TrackAnalysis
import java.util.Calendar

/**
 * PlayStatManager — Core logic / engine.
 * PlayStatManager — 核心逻辑 / 引擎。
 * Listening stats manager: writes full/partial playback records, runs day/month/year SQL aggregate queries and reports playback analytics events.
 * 听歌统计管理器：写入完整/部分播放记录，按日/月/年时间范围查询 SQL 聚合统计并上报播放埋点事件。
 * Main members: recordDao, scope, QUERY_TOTAL_DURATION, QUERY_FINISHED_COUNT, addPlayRecord, record, addPartialPlayRecord, getDailyStat.
 * 主要成员：recordDao、scope、QUERY_TOTAL_DURATION、QUERY_FINISHED_COUNT、addPlayRecord、record、addPartialPlayRecord、getDailyStat。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Reads or writes the local ORM/SQLite database.
 * 关键行为：通过协程/调度器执行，避免占用主线程；读写本地 ORM/SQLite 数据库。
 */
object PlayStatManager {

    /**
     * record dao: used by getDao, insert; type OrmDao<PlayRecord>.
     * 记录 DAO：被 getDao、insert 使用；类型为 OrmDao<PlayRecord>。
     */
    private val recordDao: OrmDao<PlayRecord> = DaoFactory.getDao(PlayRecord::class.java)

    /**
     * Holds the current scope.
     * 保存当前的作用域。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Sql — Core logic / engine.
     * Sql — 核心逻辑 / 引擎。
     * Listening stats manager: writes full/partial playback records, runs day/month/year SQL aggregate queries and reports playback analytics events.
     * 听歌统计管理器：写入完整/部分播放记录，按日/月/年时间范围查询 SQL 聚合统计并上报播放埋点事件。
     * Main members: QUERY_TOTAL_DURATION, QUERY_FINISHED_COUNT.
     * 主要成员：QUERY_TOTAL_DURATION、QUERY_FINISHED_COUNT。
     */
    private object Sql {

        /**
         * Holds the current query total duration.
         * 保存当前的查询总计时长。
         */
        // Total playback duration: all playback records, summing actual_duration
        // 总播放时长：全部播放记录，取 actual_duration
        val QUERY_TOTAL_DURATION = """
            SELECT SUM(actual_duration) AS total_duration
            FROM play_record
            WHERE play_time >= ? AND play_time <= ?
        """.trimIndent()

        /**
         * Holds the current query finished count.
         * 保存当前的查询已完成数量。
         */
        // Number of songs fully listened to, is_finished=1
        // 完整听完的歌曲数量，is_finished=1
        val QUERY_FINISHED_COUNT = """
            SELECT COUNT(*) AS total_count
            FROM play_record
            WHERE play_time >= ? AND play_time <= ? AND is_finished = 1
        """.trimIndent()
    }

    /**
     * Insert a [fully listened] record (onCompletion callback).
     * 插入【完整听完】记录（onCompletion回调）。
     * @param songId song id
     * @param songId 歌曲id
     * @param songName song name
     * @param songName 歌曲名
     * @param songFullDuration original full duration of the song in ms
     * @param songFullDuration 歌曲原始全长ms
     * @param actualPlayMs actual playback duration this time (equals songFullDuration when played fully)
     * @param actualPlayMs 本次实际播放时长（听完一般等于songFullDuration）
     *
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     */
    @JvmStatic
    fun addPlayRecord(songId: Int, songName: String, songFullDuration: Long, actualPlayMs: Long = songFullDuration) {
        if (actualPlayMs <= 0) return
        val record = PlayRecord().apply {
            this.songId = songId
            this.songName = songName
            this.playTime = System.currentTimeMillis()
            this.duration = songFullDuration
            this.actualDuration = actualPlayMs
            this.isFinished = true
        }
        recordDao.insert(record)
    }

    /**
     * Insert a [switched mid-song / paused out] record (called by commitCurrentPlayDuration).
     * 插入【中途切歌/暂停退出】记录（commitCurrentPlayDuration调用）。
     * @param songId song id
     * @param songId 歌曲id
     * @param songName song name
     * @param songName 歌曲名
     * @param songFullDuration original full duration of the song in ms
     * @param songFullDuration 歌曲原始全长ms
     * @param actualPlayMs how long was actually listened this time, in ms
     * @param actualPlayMs 这次实际听了多久ms
     *
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     */
    @JvmStatic
    fun addPartialPlayRecord(songId: Int, songName: String, songFullDuration: Long, actualPlayMs: Long) {
        if (actualPlayMs <= 0) return
        val record = PlayRecord().apply {
            this.songId = songId
            this.songName = songName
            this.playTime = System.currentTimeMillis()
            this.duration = songFullDuration
            this.actualDuration = actualPlayMs
            this.isFinished = false
        }
        recordDao.insert(record)
    }

    /**
     * Returns daily stats.
     * 返回daily 统计。
     * @return the resulting play stats
     * @return 返回播放统计
     */
    fun getDailyStatistics(): PlayStat {
        val start = TimeUtils.getDailyStartMillis()
        val end = TimeUtils.getDailyEndMillis()
        return queryStatisticsByTimeRange(start, end)
    }

    /**
     * Returns monthly stats.
     * 返回monthly 统计。
     * @return the resulting play stats
     * @return 返回播放统计
     */
    fun getMonthlyStatistics(): PlayStat {
        val start = TimeUtils.getMonthlyStartMillis()
        val end = TimeUtils.getMonthlyEndMillis()
        return queryStatisticsByTimeRange(start, end)
    }

    /**
     * Returns annual stats.
     * 返回annual 统计。
     * @return the resulting play stats
     * @return 返回播放统计
     */
    fun getAnnualStatistics(): PlayStat {
        val start = TimeUtils.getAnnualStartMillis()
        val end = TimeUtils.getAnnualEndMillis()
        return queryStatisticsByTimeRange(start, end)
    }

    /**
     * Queries stats by time range.
     * 查询统计按 time range。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param startMs start ms collection
     * @param startMs 启动 ms集合
     * @param endMs end ms collection
     * @param endMs end ms集合
     * @return the resulting play stats
     * @return 返回播放统计
     */
    private fun queryStatisticsByTimeRange(startMs: Long, endMs: Long): PlayStat {
        var totalDur = 0L
        recordDao.getDB().rawQuery(Sql.QUERY_TOTAL_DURATION, arrayOf(startMs.toString(), endMs.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                totalDur = cursor.getLong(cursor.getColumnIndexOrThrow("total_duration"))
            }
        }
        var totalCnt = 0
        recordDao.getDB().rawQuery(Sql.QUERY_FINISHED_COUNT, arrayOf(startMs.toString(), endMs.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                totalCnt = cursor.getInt(cursor.getColumnIndexOrThrow("total_count"))
            }
        }
        return PlayStat(totalDur, totalCnt)
    }

    /**
     * TimeUtils — Core logic / engine.
     * TimeUtils — 核心逻辑 / 引擎。
     * Listening stats manager: writes full/partial playback records, runs day/month/year SQL aggregate queries and reports playback analytics events.
     * 听歌统计管理器：写入完整/部分播放记录，按日/月/年时间范围查询 SQL 聚合统计并上报播放埋点事件。
     * Main members: getDailyStartMs, calendar, getDailyEndMs, getMonthlyStartMs, getMonthlyEndMs, getAnnualStartMs, getAnnualEndMs.
     * 主要成员：getDailyStartMs、calendar、getDailyEndMs、getMonthlyStartMs、getMonthlyEndMs、getAnnualStartMs、getAnnualEndMs。
     */
    private object TimeUtils {

        /**
         * Returns daily start ms.
         * 返回daily 启动 ms。
         * @return the resulting long
         * @return 返回长按
         */
        fun getDailyStartMillis(): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }

        /**
         * Returns daily end ms.
         * 返回daily end ms。
         * @return the resulting long
         * @return 返回长按
         */
        fun getDailyEndMillis(): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            calendar.set(Calendar.MILLISECOND, 999)
            return calendar.timeInMillis
        }

        /**
         * Returns monthly start ms.
         * 返回monthly 启动 ms。
         * @return the resulting long
         * @return 返回长按
         */
        fun getMonthlyStartMillis(): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }

        /**
         * Returns monthly end ms.
         * 返回monthly end ms。
         * @return the resulting long
         * @return 返回长按
         */
        fun getMonthlyEndMillis(): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            calendar.set(Calendar.MILLISECOND, 999)
            return calendar.timeInMillis
        }

        /**
         * Returns annual start ms.
         * 返回annual 启动 ms。
         * @return the resulting long
         * @return 返回长按
         */
        fun getAnnualStartMillis(): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_YEAR, 1)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }

        /**
         * Returns annual end ms.
         * 返回annual end ms。
         * @return the resulting long
         * @return 返回长按
         */
        fun getAnnualEndMillis(): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_YEAR, calendar.getActualMaximum(Calendar.DAY_OF_YEAR))
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            calendar.set(Calendar.MILLISECOND, 999)
            return calendar.timeInMillis
        }
    }

    /**
     * Send a playback analytics event.
     * 发送播放埋点事件。
     *
     * @param eventType EVENT_TYPE_PLAY_FINISH_COMPLETE / EVENT_TYPE_PLAY_FINISH_PARTIAL
     * 事件类型：EVENT_TYPE_PLAY_FINISH_COMPLETE / EVENT_TYPE_PLAY_FINISH_PARTIAL
     * @param playedMs actual playback duration this time in ms
     * @param playedMs 本次实际播放时长ms
     */
    @JvmStatic
    fun sendPlayEvent(eventType: String, playedMs: Long) {
        val params = mapOf(
            "played_ms" to playedMs
        )
        TrackAnalysis.report(scope, eventType, params)
    }
}
