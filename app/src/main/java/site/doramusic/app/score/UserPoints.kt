/**
 * File: UserPoints.kt
 * 文件：UserPoints.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: User note ledger and points record ORM entities (UserPoints / PointsRecord) recording source, delta and time with proper equality semantics.
 * 职责：用户音符总账与积分流水 ORM 实体（UserPoints / PointsRecord），记录来源、变更值与时间并重写相等性。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import dora.db.constraint.Id
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable
import dora.db.table.Table

/**
 * UserPoints — Data model.
 * UserPoints — 数据模型。
 * User note ledger and points record ORM entities (UserPoints / PointsRecord) recording source, delta and time with proper equality semantics.
 * 用户音符总账与积分流水 ORM 实体（UserPoints / PointsRecord），记录来源、变更值与时间并重写相等性。
 * Annotations: @Table, @Id, @Column.
 * 注解：@Table, @Id, @Column。
 * Main members: id, totalPoints, isUpgradeRecreated, migrations, equals, hashCode, result.
 * 主要成员：id、totalPoints、isUpgradeRecreated、migrations、equals、hashCode、result。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("user_points")
data class UserPoints(
    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,
    @Column("total_points")
    val totalPoints: Int = 0,
    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {
    /**
     * Handles equals.
     * 判断是否相等目标。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param other other (Any?)
     * @param other other 参数（类型 Any?）
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as UserPoints

        if (id != other.id) return false
        if (totalPoints != other.totalPoints) return false
        if (isUpgradeRecreated != other.isUpgradeRecreated) return false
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
        result = 31 * result + totalPoints
        result = 31 * result + isUpgradeRecreated.hashCode()
        result = 31 * result + (migrations?.contentHashCode() ?: 0)
        return result
    }
}

/**
 * PointsRecord — Data model.
 * PointsRecord — 数据模型。
 * User note ledger and points record ORM entities (UserPoints / PointsRecord) recording source, delta and time with proper equality semantics.
 * 用户音符总账与积分流水 ORM 实体（UserPoints / PointsRecord），记录来源、变更值与时间并重写相等性。
 * Annotations: @Table, @Id, @Column.
 * 注解：@Table, @Id, @Column。
 * Main members: id, type, points, timestamp, extra, isUpgradeRecreated, migrations, equals.
 * 主要成员：id、type、points、timestamp、extra、isUpgradeRecreated、migrations、equals。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("points_record")
data class PointsRecord(
    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,
    @Column("type")
    val type: String,
    @Column("points")
    val points: Int,
    @Column("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    @Column("extra")
    val extra: String? = null,
    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {
    /**
     * Handles equals.
     * 判断是否相等目标。
     * - Branches into 9 conditional paths for the different states.
     * - 根据状态分为 9 个条件分支。
     * @param other other (Any?)
     * @param other other 参数（类型 Any?）
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PointsRecord

        if (id != other.id) return false
        if (points != other.points) return false
        if (timestamp != other.timestamp) return false
        if (isUpgradeRecreated != other.isUpgradeRecreated) return false
        if (type != other.type) return false
        if (extra != other.extra) return false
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
        result = 31 * result + points
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + isUpgradeRecreated.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + (extra?.hashCode() ?: 0)
        result = 31 * result + (migrations?.contentHashCode() ?: 0)
        return result
    }
}