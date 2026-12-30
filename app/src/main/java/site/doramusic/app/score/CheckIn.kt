/**
 * File: CheckIn.kt
 * 文件：CheckIn.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Daily check-in record ORM entity: stores the check-in date, reward notes and streak days with a unique constraint on the yyyy-MM-dd day, and overrides equals/hashCode.
 * 职责：每日签到记录 ORM 实体：按 yyyy-MM-dd 自然日唯一约束存储签到日期、奖励音符与连续天数，并重写 equals/hashCode。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import dora.db.constraint.Id
import dora.db.constraint.Unique
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable
import dora.db.table.Table

/**
 * Daily check-in records table.
 * 每日签到记录表。
 *
 * At most one per day, guaranteed by the unique constraint on [checkInDate] (yyyy-MM-dd, the calendar day of system time):
 * 一天最多一条，靠 [checkInDate]（yyyy-MM-dd，只取系统时间的自然日）唯一约束兜底：
 * A repeat insert on the same day fails; [CheckInManager] catches it and returns that day's existing record without granting rewards again.
 * 同一天重复签到时 insert 会失败，[CheckInManager] 捕获后返回当日已有记录，不重复发奖。
 *
 * Cumulative listening minutes T has no table; it comes from the value the player persists in SP
 * 累计听歌分钟 T 不建表，取自播放器持久化在 SP 中的
 * [site.doramusic.app.util.MusicTimer.KEY_TOTAL_PLAY_MINUTES]; at check-in time T is snapshotted into [listenedMin],
 * [site.doramusic.app.util.MusicTimer.KEY_TOTAL_PLAY_MINUTES]；签到当时把 T 快照进 [listenedMin]，
 * keeps later SP growth from changing historical records. T is not sliced by calendar day — check-ins may be days apart,
 * 保证 SP 后续增长不会改变历史记录的口径。T 不按自然日切片——签到可能隔数天才发生一次，
 * T naturally covers every minute actually listened to since the last check-in.
 * T 自然包含上次签到之后实际听过的全部分钟。
 *
 * [streakDays] records "which day of the current check-in streak (including today)", starts at 1 and resets to 1 after a break;
 * [streakDays] 记的是「本次连续签到的第几天（含今日）」，取值 1 起，断签后重置为 1；
 * The streak bonus caps from day 7 on. The display layer can use it directly, no +1 needed.
 * 第 7 天起连签加成封顶。展示层直接用即可，无需再 +1。
 *
 * Daily check-in record ORM entity: stores the check-in date, reward notes and streak days with a unique constraint on the yyyy-MM-dd day, and overrides equals/hashCode.
 * 每日签到记录 ORM 实体：按 yyyy-MM-dd 自然日唯一约束存储签到日期、奖励音符与连续天数，并重写 equals/hashCode。
 * Annotations: @Table, @Id, @Column, @Unique.
 * 注解：@Table, @Id, @Column, @Unique。
 * Main members: id, checkInDate, timestamp, stage, listenedMin, basePoints, bonusPoints, totalPoints.
 * 主要成员：id、checkInDate、timestamp、stage、listenedMin、basePoints、bonusPoints、totalPoints。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("check_in")
data class CheckIn(

    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,
    /** Check-in date, yyyy-MM-dd, derived from system time and never supplied externally */
    /** 签到日，格式 yyyy-MM-dd，由系统时间决定，不接受外部传入 */
    @Column("check_in_date")
    @Unique
    val checkInDate: String = "",
    /** Check-in time, millisecond timestamp */
    /** 签到时刻，毫秒时间戳 */
    @Column("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    /** Stage at check-in time, see [CheckInStage] */
    /** 签到时所属阶段，见 [CheckInStage] */
    @Column("stage")
    val stage: String = "",
    /** Cumulative listening minutes T in SP at check-in time (snapshot), not attributed to calendar days */
    /** 签到当时 SP 中的累计听歌分钟 T（快照），不按自然日归属 */
    @Column("listened_min")
    val listenedMin: Long = 0L,
    /** Base notes (streak bonus included) = min(floor(max(10, min(floor(log10(T+1)*10), 60)) * f(s)), 96) */
    /** 基础音符（已含连签加成）= min(floor(max(10, min(floor(log10(T+1)*10), 60)) * f(s)), 96) */
    @Column("base_points")
    val basePoints: Int = 0,
    /** Random bonus = Rand[0, floor(k * base)]; k goes 0 -> 1 across stages and scales with the boosted base */
    /** 随机加成 = Rand[0, floor(k * 基础)]，k 随阶段 0 -> 1，随加成后基线放大 */
    @Column("bonus_points")
    val bonusPoints: Int = 0,
    /** Granted notes = base + bonus, equal to the delta written to user_points */
    /** 实发音符 = base + bonus，也等于写入 user_points 的增量 */
    @Column("total_points")
    val totalPoints: Int = 0,
    /** Which day of the current check-in streak (including today), starting at 1; resets to 1 after a missed day */
    /** 本次连续签到第几天（含今日），1 起；断签后重置为 1 */
    @Column("streak_days")
    val streakDays: Int = 0,
    /** Detail json: {"k":..,"cap":60,"streak":..,"streakFactor":..}, built with a JSON library */
    /** 明细 json：{"k":..,"cap":60,"streak":..,"streakFactor":..}，由 JSON 库构造 */
    @Column("extra")
    val extra: String? = null,
    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {

    /**
     * Handles equals.
     * 判断是否相等目标。
     * - Branches into 13 conditional paths for the different states.
     * - 根据状态分为 13 个条件分支。
     * @param other other (Any?)
     * @param other other 参数（类型 Any?）
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as CheckIn
        if (id != other.id) return false
        if (checkInDate != other.checkInDate) return false
        if (timestamp != other.timestamp) return false
        if (stage != other.stage) return false
        if (listenedMin != other.listenedMin) return false
        if (basePoints != other.basePoints) return false
        if (bonusPoints != other.bonusPoints) return false
        if (totalPoints != other.totalPoints) return false
        if (streakDays != other.streakDays) return false
        if (extra != other.extra) return false
        if (isUpgradeRecreated != other.isUpgradeRecreated) return false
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
        result = 31 * result + checkInDate.hashCode()
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + stage.hashCode()
        result = 31 * result + listenedMin.hashCode()
        result = 31 * result + basePoints.hashCode()
        result = 31 * result + bonusPoints.hashCode()
        result = 31 * result + totalPoints.hashCode()
        result = 31 * result + streakDays.hashCode()
        result = 31 * result + (extra?.hashCode() ?: 0)
        result = 31 * result + isUpgradeRecreated.hashCode()
        return result
    }
}