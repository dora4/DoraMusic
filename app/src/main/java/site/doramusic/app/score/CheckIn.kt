package site.doramusic.app.score

import dora.db.constraint.Id
import dora.db.constraint.Unique
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable
import dora.db.table.Table

/**
 * 每日签到记录表。
 *
 * 一天最多一条，靠 [checkInDate]（yyyy-MM-dd，只取系统时间的自然日）唯一约束兜底：
 * 同一天重复签到时 insert 会失败，[CheckInManager] 捕获后返回当日已有记录，不重复发奖。
 *
 * 累计听歌分钟 T 不建表，取自播放器持久化在 SP 中的
 * [site.doramusic.app.util.MusicTimer.KEY_TOTAL_PLAY_MINUTES]；签到当时把 T 快照进 [listenedMin]，
 * 保证 SP 后续增长不会改变历史记录的口径。T 不按自然日切片——签到可能隔数天才发生一次，
 * T 自然包含上次签到之后实际听过的全部分钟。
 *
 * [streakDays] 记的是「本次连续签到的第几天（含今日）」，取值 1 起，断签后重置为 1；
 * 第 7 天起连签加成封顶。展示层直接用即可，无需再 +1。
 */
@Table("check_in")
data class CheckIn(

    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,
    /** 签到日，格式 yyyy-MM-dd，由系统时间决定，不接受外部传入 */
    @Column("check_in_date")
    @Unique
    val checkInDate: String = "",
    /** 签到时刻，毫秒时间戳 */
    @Column("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    /** 签到时所属阶段，见 [CheckInStage] */
    @Column("stage")
    val stage: String = "",
    /** 签到当时 SP 中的累计听歌分钟 T（快照），不按自然日归属 */
    @Column("listened_min")
    val listenedMin: Long = 0L,
    /** 基础音符（已含连签加成）= min(floor(max(10, min(floor(log10(T+1)*10), 60)) * f(s)), 96) */
    @Column("base_points")
    val basePoints: Int = 0,
    /** 随机加成 = Rand[0, floor(k * 基础)]，k 随阶段 0 -> 1，随加成后基线放大 */
    @Column("bonus_points")
    val bonusPoints: Int = 0,
    /** 实发音符 = base + bonus，也等于写入 user_points 的增量 */
    @Column("total_points")
    val totalPoints: Int = 0,
    /** 本次连续签到第几天（含今日），1 起；断签后重置为 1 */
    @Column("streak_days")
    val streakDays: Int = 0,
    /** 明细 json：{"k":..,"cap":60,"streak":..,"streakFactor":..}，由 JSON 库构造 */
    @Column("extra")
    val extra: String? = null,
    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {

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