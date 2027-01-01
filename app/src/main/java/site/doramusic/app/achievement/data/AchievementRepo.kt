/**
 * File: AchievementRepo.kt
 * 文件：AchievementRepo.kt
 * Package: site.doramusic.app.achievement.data
 * 包名：site.doramusic.app.achievement.data
 * Responsibility: Achievement state repository: accelerates reads with an in-memory mirror, persists through the dora.db UserAchievement table, and handles initial lookup, batch writes, claim-record repair and incremental patch merging.
 * 职责：成就状态仓库：以内存镜像加速读取、通过 dora.db 的 UserAchievement 表持久化，负责初始化查找、批量写入、领取记录修复与增量补丁合并。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.data

import android.content.Context
import dora.db.table.OrmTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.doramusic.app.achievement.AchievementRegistry
import java.util.concurrent.ConcurrentHashMap

/**
 * Achievement state store: in-memory mirror + dora.db persistence (UserAchievement)
 * 成就状态仓库：内存镜像 + dora.db 持久化（UserAchievement）
 * Difference: AchievementDataSource holds evaluation metric KVs (playback/check-in/gallery), this class manages per-achievement state.
 * 区分：AchievementDataSource 是评估指标 KV（播放/签到/图鉴），本类管理单条成就状态。
 *
 * Achievement state repository: accelerates reads with an in-memory mirror, persists through the dora.db UserAchievement table, and handles initial lookup, batch writes, claim-record repair and incremental patch merging.
 * 成就状态仓库：以内存镜像加速读取、通过 dora.db 的 UserAchievement 表持久化，负责初始化查找、批量写入、领取记录修复与增量补丁合并。
 * Main members: constructor, ds, mem, memGet, memPut, memValues, findOrCreate, find.
 * 主要成员：constructor、ds、mem、memGet、memPut、memValues、findOrCreate、find。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Reads or writes the local ORM/SQLite database.
 * 关键行为：通过协程/调度器执行，避免占用主线程；读写本地 ORM/SQLite 数据库。
 */
class AchievementRepo private constructor(private val ds: UserAchievementDaoSource) {

    /**
     * mem: used by readByKey, getValue, toList.
     * mem：被 readByKey、getValue、toList 使用。
     */
    private val mem = ConcurrentHashMap<String, UserAchievement>()

    /**
     * Handles mem get.
     * 处理mem 获取。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting user achievement, or null when unavailable
     * @return 返回用户成就，不可用时为 null
     */
    fun readFromMemory(key: String): UserAchievement? = mem[key]

    /**
     * Handles mem put.
     * 处理mem put。
     * @param key lookup key
     * @param key 查找键
     * @param ua parameter of type UserAchievement
     * @param ua 类型为 UserAchievement 的参数
     */
    fun writeToMemory(key: String, ua: UserAchievement) { mem[key] = ua }

    /**
     * Handles mem values.
     * 处理mem values。
     * @return the resulting collection user achievement
     * @return 返回collection<user achievement>
     */
    fun getMemoryValues(): Collection<UserAchievement> = mem.values

    /**
     * Finds or create.
     * 查找or 创建。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting user achievement
     * @return 返回用户成就
     */
    fun findOrCreate(key: String): UserAchievement =
        mem[key] ?: ds.readByKey(key)?.also { mem[key] = it } ?: UserAchievement(key = key).also { mem[key] = it }

    /**
     * Finds the target.
     * 查找目标。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting user achievement
     * @return 返回用户成就
     */
    fun find(key: String): UserAchievement = findOrCreate(key)

    /**
     * Loads all progress.
     * 加载全部进度。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @return the resulting fun
     * @return 返回函数
     */
    suspend fun loadAllSongPlaybackProgress() = withContext(Dispatchers.IO) {
        AchievementRegistry.all().forEach { def ->
            val row = ds.readByKey(def.key) ?: UserAchievement(key = def.key)
            val old = mem[def.key]
            mem[def.key] = if (old == null) row else merge(old, row)
        }
    }

    /**
     * Loads all progress blocking.
     * 加载全部进度 blocking。
     */
    fun loadAllSongPlaybackProgressBlocking() {
        AchievementRegistry.all().forEach { def ->
            val row = ds.readByKey(def.key) ?: UserAchievement(key = def.key)
            val old = mem[def.key]
            mem[def.key] = if (old == null) row else merge(old, row)
        }
    }

    /**
     * Updates the state.
     * 更新状态。
     * @param ua parameter of type UserAchievement
     * @param ua 类型为 UserAchievement 的参数
     */
    fun update(ua: UserAchievement) {
        mem[ua.key] = merge(mem[ua.key], ua)
        persist(mem.getValue(ua.key))
    }

    /**
     * Handles batch upsert.
     * 处理batch upsert。
     * @param rows rows to process
     * @param rows 待处理的数据行
     */
    fun batchUpsert(rows: List<UserAchievement>) {
        if (rows.isEmpty()) return
        val merged = HashMap<String, UserAchievement>(rows.size)
        rows.forEach { row ->
            merged[row.key] = merge(merged[row.key] ?: mem[row.key], row)
        }
        merged.forEach { (k, v) -> mem[k] = v }
        persistAll(merged.values.toList())
    }

    /**
     * Handles repair claims.
     * 处理repair claims。
     * @param now now (Long)
     * @param now now 参数（类型 Long）
     * @return the resulting int
     * @return 返回int
     */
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

    /**
     * Persists the target.
     * 持久化目标。
     * @param ua parameter of type UserAchievement
     * @param ua 类型为 UserAchievement 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun persist(ua: UserAchievement) = ds.save(ua)
    /**
     * Persists all.
     * 持久化全部。
     * @param rows rows to process
     * @param rows 待处理的数据行
     * @return the resulting fun
     * @return 返回函数
     */
    private fun persistAll(rows: List<UserAchievement>) = ds.batchSave(rows)

    /**
     * Companion object — Data access / persistence.
     * 伴生对象 — 数据访问与持久化。
     * Achievement state repository: accelerates reads with an in-memory mirror, persists through the dora.db UserAchievement table, and handles initial lookup, batch writes, claim-record repair and incremental patch merging.
     * 成就状态仓库：以内存镜像加速读取、通过 dora.db 的 UserAchievement 表持久化，负责初始化查找、批量写入、领取记录修复与增量补丁合并。
     * Main members: instance, get, merge, status, progress.
     * 主要成员：instance、get、merge、status、progress。
     * Key behavior: Guards shared state for multi-threaded access; Reads or writes the local ORM/SQLite database; Clamps values to safe bounds.
     * 关键行为：保护多线程访问下的共享状态；读写本地 ORM/SQLite 数据库；对数值做安全边界钳制。
     */
    companion object {
        /**
         * instance: volatile flag visible across threads; initialized to null; type AchievementRepo?.
         * 实例：跨线程可见的 volatile 标志；初始值为 null；类型为 AchievementRepo?。
         */
        // Memory visibility: makes this flag immediately visible to other threads
        // 内存可见性：使该标志对其他线程立即可见
        @Volatile
        private var instance: AchievementRepo? = null

        /**
         * Retrieves the value for the given key.
         * 获取给定键对应的值。
         * Notes:
         * 说明：
         * - Guards shared state for multi-threaded access.
         * - 保护多线程访问下的共享状态。
         * - Reads or writes the local ORM/SQLite database.
         * - 读写本地 ORM/SQLite 数据库。
         * @param app app (Context)
         * @param app 应用（Context）
         * @return the resulting achievement repository
         * @return 返回成就仓库
         */
        fun get(app: Context): AchievementRepo =
            instance ?: synchronized(this) {
                instance ?: AchievementRepo(UserAchievementDaoSource.get(app)).also { instance = it }
            }

        /**
         * Merges the target.
         * 合并目标。
         * Notes:
         * 说明：
         * - Reads or writes the local ORM/SQLite database.
         * - 读写本地 ORM/SQLite 数据库。
         * - Clamps values to safe bounds.
         * - 对数值做安全边界钳制。
         * - Branches into 4 conditional paths for the different states.
         * - 根据状态分为 4 个条件分支。
         * @param a parameter of type UserAchievement?
         * @param a 类型为 UserAchievement? 的参数
         * @param b parameter of type UserAchievement?
         * @param b 类型为 UserAchievement? 的参数
         * @return the resulting user achievement
         * @return 返回用户成就
         */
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
