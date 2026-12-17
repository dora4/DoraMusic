package site.doramusic.app.achievement.data

import dora.db.constraint.Id
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable
import dora.db.table.Since
import dora.db.table.Table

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

    val isClaimed: Boolean get() = status == STATUS_CLAIMED
    val isClaimable: Boolean get() = status == STATUS_CLAIMABLE

    companion object {
        const val STATUS_ONGOING = 0
        const val STATUS_CLAIMABLE = 1
        const val STATUS_CLAIMED = 2
    }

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
