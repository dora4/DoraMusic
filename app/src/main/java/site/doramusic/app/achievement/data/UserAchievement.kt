/**
 * File: UserAchievement.kt
 * 文件：UserAchievement.kt
 * Package: site.doramusic.app.achievement.data
 * 包名：site.doramusic.app.achievement.data
 * Responsibility: ORM entity for user achievement progress: stores the achievement key, current progress, state, first unlock/claim times and reward snapshot, shared by the database and in-memory mirror.
 * 职责：用户成就进度 ORM 实体：记录成就 key、当前进度、状态、首次解锁/领取时间与奖励快照，作为数据库与内存镜像共用的行模型。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.data

import dora.db.constraint.Id
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable
import dora.db.table.Since
import dora.db.table.Table

/**
 * UserAchievement — Data access / persistence.
 * UserAchievement — 数据访问与持久化。
 * ORM entity for user achievement progress: stores the achievement key, current progress, state, first unlock/claim times and reward snapshot, shared by the database and in-memory mirror.
 * 用户成就进度 ORM 实体：记录成就 key、当前进度、状态、首次解锁/领取时间与奖励快照，作为数据库与内存镜像共用的行模型。
 * Annotations: @Since, @Table, @Id, @Column.
 * 注解：@Since, @Table, @Id, @Column。
 * Main members: id, key, progress, status, unlockedAt, claimedAt, isUpgradeRecreated, migrations.
 * 主要成员：id、key、progress、status、unlockedAt、claimedAt、isUpgradeRecreated、migrations。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Since(11)
@Table("user_achievement")
data class UserAchievement(
    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,
    @Column("ach_key")
    val key: String = "",
    @Column("progress")
    val progress: Int = 0,
    @Column("status")
    val status: Int = 0,
    @Column("unlocked_at")
    val unlockedAt: Long = 0L,
    @Column("claimed_at")
    val claimedAt: Long = 0L,

    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {

    /**
     * is claimed: initialized to status == STATUS_CLAIMED; type Boolean get().
     * 判断已领取：初始值为 status == STATUS_CLAIMED；类型为 Boolean get()。
     */
    val isClaimed: Boolean get() = status == STATUS_CLAIMED

    /**
     * is claimable: initialized to status == STATUS_CLAIMABLE; type Boolean get().
     * 判断可领取：初始值为 status == STATUS_CLAIMABLE；类型为 Boolean get()。
     */
    val isClaimable: Boolean get() = status == STATUS_CLAIMABLE

    /**
     * Companion object — Data access / persistence.
     * 伴生对象 — 数据访问与持久化。
     * ORM entity for user achievement progress: stores the achievement key, current progress, state, first unlock/claim times and reward snapshot, shared by the database and in-memory mirror.
     * 用户成就进度 ORM 实体：记录成就 key、当前进度、状态、首次解锁/领取时间与奖励快照，作为数据库与内存镜像共用的行模型。
     * Main members: STATUS_ONGOING, STATUS_CLAIMABLE, STATUS_CLAIMED.
     * 主要成员：STATUS_ONGOING、STATUS_CLAIMABLE、STATUS_CLAIMED。
     */
    companion object {

        /**
         * status ongoing: immutable constant; initialized to 0.
         * 状态 ongoing：不可变常量；初始值为 0。
         */
        const val STATUS_ONGOING = 0

        /**
         * status claimable: immutable constant; initialized to 1.
         * 状态可领取：不可变常量；初始值为 1。
         */
        const val STATUS_CLAIMABLE = 1

        /**
         * status claimed: immutable constant; initialized to 2.
         * 状态已领取：不可变常量；初始值为 2。
         */
        const val STATUS_CLAIMED = 2
    }

    /**
     * Handles equals.
     * 判断是否相等目标。
     * - Branches into 10 conditional paths for the different states.
     * - 根据状态分为 10 个条件分支。
     * @param other other (Any?)
     * @param other other 参数（类型 Any?）
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as UserAchievement
        if (id != other.id) return false
        if (key != other.key) return false
        if (progress != other.progress) return false
        if (status != other.status) return false
        if (unlockedAt != other.unlockedAt) return false
        if (claimedAt != other.claimedAt) return false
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
        result = 31 * result + key.hashCode()
        result = 31 * result + progress
        result = 31 * result + status
        result = 31 * result + unlockedAt.hashCode()
        result = 31 * result + claimedAt.hashCode()
        result = 31 * result + isUpgradeRecreated.hashCode()
        result = 31 * result + (migrations?.contentHashCode() ?: 0)
        return result
    }
}
