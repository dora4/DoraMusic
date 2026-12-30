/**
 * File: UserAchievementDaoSource.kt
 * 文件：UserAchievementDaoSource.kt
 * Package: site.doramusic.app.achievement.data
 * 包名：site.doramusic.app.achievement.data
 * Responsibility: DAO access wrapper for UserAchievement: full reads, lookup by key, single and batch saves, used by AchievementRepo and the row store.
 * 职责：UserAchievement 的 DAO 访问封装：提供全量读取、按 key 查询、单条与批量保存，供 AchievementRepo 与行存储调用。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.data

import android.content.Context
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.db.table.OrmTable

/**
 * UserAchievementDaoSource — Data access / persistence.
 * UserAchievementDaoSource — 数据访问与持久化。
 * DAO access wrapper for UserAchievement: full reads, lookup by key, single and batch saves, used by AchievementRepo and the row store.
 * UserAchievement 的 DAO 访问封装：提供全量读取、按 key 查询、单条与批量保存，供 AchievementRepo 与行存储调用。
 * Main members: constructor, dao, readAll, readByKey, save, batchSave, instance, get.
 * 主要成员：constructor、dao、readAll、readByKey、save、batchSave、instance、get。
 * Key behavior: Guards shared state for multi-threaded access; Reads or writes the local ORM/SQLite database.
 * 关键行为：保护多线程访问下的共享状态；读写本地 ORM/SQLite 数据库。
 */
class UserAchievementDaoSource private constructor() {

    /**
     * dao: used by getDao, selectAll, selectOne, create; type OrmDao<UserAchievement>.
     * DAO：被 getDao、selectAll、selectOne、create 使用；类型为 OrmDao<UserAchievement>。
     */
    private val dao: OrmDao<UserAchievement> = DaoFactory.getDao(UserAchievement::class.java)

    /**
     * Reads all.
     * 读取全部。
     * @return the resulting list user achievement
     * @return 返回list<user achievement>
     */
    fun readAll(): List<UserAchievement> = dao.selectAll()

    /**
     * Reads by key.
     * 读取按键。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting user achievement, or null when unavailable
     * @return 返回用户成就，不可用时为 null
     */
    fun readByKey(key: String): UserAchievement? {
        return dao.selectOne(WhereBuilder.create().addWhereEqualTo("ach_key", key))
    }

    /**
     * Saves the current state.
     * 保存当前状态。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param row row (UserAchievement)
     * @param row 数据行（UserAchievement）
     */
    fun save(row: UserAchievement) {
        if (row.id != OrmTable.ID_UNASSIGNED) {
            dao.update(row)
        } else {
            dao.insert(row)
        }
    }

    /**
     * Handles batch save.
     * 处理batch 保存。
     * @param list list (List<UserAchievement>)
     * @param list 列表（List<UserAchievement>）
     */
    fun batchSave(list: List<UserAchievement>) {
        list.forEach { save(it) }
    }

    /**
     * Companion object — Data access / persistence.
     * 伴生对象 — 数据访问与持久化。
     * DAO access wrapper for UserAchievement: full reads, lookup by key, single and batch saves, used by AchievementRepo and the row store.
     * UserAchievement 的 DAO 访问封装：提供全量读取、按 key 查询、单条与批量保存，供 AchievementRepo 与行存储调用。
     * Main members: instance, get.
     * 主要成员：instance、get。
     * Key behavior: Guards shared state for multi-threaded access; Reads or writes the local ORM/SQLite database.
     * 关键行为：保护多线程访问下的共享状态；读写本地 ORM/SQLite 数据库。
     */
    companion object {
        /**
         * instance: volatile flag visible across threads; initialized to null; type UserAchievementDaoSource?.
         * 实例：跨线程可见的 volatile 标志；初始值为 null；类型为 UserAchievementDaoSource?。
         */
        // Memory visibility: makes this flag immediately visible to other threads
        // 内存可见性：使该标志对其他线程立即可见
        @Volatile
        private var instance: UserAchievementDaoSource? = null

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
         * @return the resulting user achievement dao source
         * @return 返回用户成就 DAO 数据源
         */
        fun get(@Suppress("UNUSED_PARAMETER") app: Context): UserAchievementDaoSource =
            instance ?: synchronized(this) {
                instance ?: UserAchievementDaoSource().also { instance = it }
            }
    }
}
