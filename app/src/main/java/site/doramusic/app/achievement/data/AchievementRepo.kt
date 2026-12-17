package site.doramusic.app.achievement.data

import android.content.Context
import dora.db.table.OrmTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.doramusic.app.achievement.AchievementRegistry
import java.util.concurrent.ConcurrentHashMap

/**
 * 成就状态仓库：内存镜像 + dora.db 持久化（UserAchievement）
 * 区分：AchievementDataSource 是评估指标 KV（播放/签到/图鉴），本类管理单条成就状态。
 */
class AchievementRepo private constructor(private val ds: UserAchievementDaoSource) {

    private val mem = ConcurrentHashMap<String, UserAchievement>()

    fun memGet(key: String): UserAchievement? = mem[key]
    fun memPut(key: String, ua: UserAchievement) { mem[key] = ua }
    fun memValues(): Collection<UserAchievement> = mem.values

    fun findOrCreate(key: String): UserAchievement =
        mem[key] ?: ds.readByKey(key)?.also { mem[key] = it } ?: UserAchievement(key = key).also { mem[key] = it }

    fun find(key: String): UserAchievement = findOrCreate(key)

    suspend fun loadAllProgress() = withContext(Dispatchers.IO) {
        AchievementRegistry.all().forEach { def ->
            val row = ds.readByKey(def.key) ?: UserAchievement(key = def.key)
            val old = mem[def.key]
            mem[def.key] = if (old == null) row else merge(old, row)
        }
    }

    fun loadAllProgressBlocking() {
        AchievementRegistry.all().forEach { def ->
            val row = ds.readByKey(def.key) ?: UserAchievement(key = def.key)
            val old = mem[def.key]
            mem[def.key] = if (old == null) row else merge(old, row)
        }
    }

    fun update(ua: UserAchievement) {
        mem[ua.key] = merge(mem[ua.key], ua)
        persist(mem.getValue(ua.key))
    }

    fun batchUpsert(rows: List<UserAchievement>) {
        if (rows.isEmpty()) return
        val merged = HashMap<String, UserAchievement>(rows.size)
        rows.forEach { row ->
            merged[row.key] = merge(merged[row.key] ?: mem[row.key], row)
        }
        merged.forEach { (k, v) -> mem[k] = v }
        persistAll(merged.values.toList())
    }

    fun repairClaims(now: Long = System.currentTimeMillis()): Int {
        var fixed = 0
        mem.values.toList().forEach { ua ->
            var target: UserAchievement? = null
            if (ua.status == UserAchievement.STATUS_CLAIMABLE && ua.unlockedAt == 0L) {
                target = ua.copy(unlockedAt = now)
            } else if (ua.isClaimed && ua.claimedAt == 0L) {
                target = ua.copy(claimedAt = now)
            }
            target?.let { mem[it.key] = it; persist(it); fixed++ }
        }
        return fixed
    }

    private fun persist(ua: UserAchievement) = ds.save(ua)
    private fun persistAll(rows: List<UserAchievement>) = ds.batchSave(rows)

    companion object {
        @Volatile
        private var instance: AchievementRepo? = null

        fun get(app: Context): AchievementRepo =
            instance ?: synchronized(this) {
                instance ?: AchievementRepo(UserAchievementDaoSource.get(app)).also { instance = it }
            }

        internal fun merge(a: UserAchievement?, b: UserAchievement?): UserAchievement {
            if (a == null) return b ?: UserAchievement()
            if (b == null) return a
            val status = maxOf(a.status, b.status)
            val progress = maxOf(a.progress, b.progress)
            return UserAchievement(
                id = if (a.id != OrmTable.ID_UNASSIGNED) a.id else b.id,
                key = if (a.key.isNotEmpty()) a.key else b.key,
                progress = progress,
                status = status,
                unlockedAt = maxOf(a.unlockedAt, b.unlockedAt),
                claimedAt = maxOf(a.claimedAt, b.claimedAt),
            )
        }
    }
}
