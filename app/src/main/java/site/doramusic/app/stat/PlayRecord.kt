/**
 * File: PlayRecord.kt
 * 文件：PlayRecord.kt
 * Package: site.doramusic.app.stat
 * 包名：site.doramusic.app.stat
 * Responsibility: Playback record detail ORM entity: one row per playback (full listen or mid-song skip) with songId, actual duration, completion flag and equality semantics.
 * 职责：播放记录明细 ORM 实体：一次播放行为（完整听完或中途切歌）生成一条，记录 songId、实际播放时长与是否听完及相等性实现。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.stat

import dora.db.constraint.Id
import dora.db.migration.OrmMigration
import dora.db.table.OrmTable
import dora.db.table.Column
import dora.db.table.Table

/**
 * Playback record detail, one row per playback (both full listens and mid-song switches).
 * 播放记录明细，一次播放行为一条（听完/中途切歌都生成）。
 *
 * Playback record detail ORM entity: one row per playback (full listen or mid-song skip) with songId, actual duration, completion flag and equality semantics.
 * 播放记录明细 ORM 实体：一次播放行为（完整听完或中途切歌）生成一条，记录 songId、实际播放时长与是否听完及相等性实现。
 * Annotations: @Table, @Id, @Column, @Co.
 * 注解：@Table, @Id, @Column, @Co。
 * Main members: id, songId, songName, playTime, duration, actualDuration, isFinished, isUpgradeRecreated.
 * 主要成员：id、songId、songName、playTime、duration、actualDuration、isFinished、isUpgradeRecreated。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("play_record")
data class PlayRecord(

    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,

    /**
     * Song id.
     * 歌曲id。
     */
    @Column("song_id")
    var songId: Int = -1,

    /**
     * Song title.
     * 歌曲名称。
     */
    @Column("song_name")
    var songName: String = "",

    /**
     * Playback end timestamp in ms (the moment it finished or was skipped).
     * 本次播放结束时间戳 ms（听完/切歌那一刻）。
     */
    @Column("play_time")
    var playTime: Long = 0L,

    /**
     * Original full song duration in ms (fixed full length, for legacy compatibility).
     * 歌曲原始总时长 ms（固定歌曲全长，兼容旧逻辑）。
     */
    @Column("duration")
    var duration: Long = 0L,

    /**
     * Actual playback duration this time in ms (used for summing stats).
     * 本次实际播放时长 ms（统计求和用这个）。
     */
    @Column("actual_duration")
    var actualDuration: Long = 0L,

    /**
     * Playback completion flag: true = listened to the end, false = switched mid-song / stopped by pause.
     * 播放完成标记：true=正常听完，false=中途切歌/暂停停止。
     */
    @Column("is_finished")
    var isFinished: Boolean = true,

    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()

) : OrmTable {

    /**
     * Handles equals.
     * 判断是否相等目标。
     * - Branches into 11 conditional paths for the different states.
     * - 根据状态分为 11 个条件分支。
     * @param other other (Any?)
     * @param other other 参数（类型 Any?）
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as PlayRecord
        if (id != other.id) return false
        if (playTime != other.playTime) return false
        if (duration != other.duration) return false
        if (actualDuration != other.actualDuration) return false
        if (isFinished != other.isFinished) return false
        if (isUpgradeRecreated != other.isUpgradeRecreated) return false
        if (songId != other.songId) return false
        if (songName != other.songName) return false
        if (!migrations.contentEquals(other.migrations)) return false
        return true
    }

    /**
     * Handles hash code.
     * 计算哈希代码。
     * @return the resulting int
     * @return 返回int
     */
    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + playTime.hashCode()
        result = 31 * result + duration.hashCode()
        result = 31 * result + actualDuration.hashCode()
        result = 31 * result + isFinished.hashCode()
        result = 31 * result + isUpgradeRecreated.hashCode()
        result = 31 * result + songId.hashCode()
        result = 31 * result + songName.hashCode()
        result = 31 * result + (migrations?.contentHashCode() ?: 0)
        return result
    }
}
