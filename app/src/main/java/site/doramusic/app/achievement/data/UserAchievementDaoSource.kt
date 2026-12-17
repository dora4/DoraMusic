package site.doramusic.app.achievement.data

import android.content.Context
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.db.table.OrmTable

class UserAchievementDaoSource private constructor() {

    private val dao: OrmDao<UserAchievement> = DaoFactory.getDao(UserAchievement::class.java)

    fun readAll(): List<UserAchievement> = dao.selectAll()

    fun readByKey(key: String): UserAchievement? {
        return dao.selectOne(WhereBuilder.create().addWhereEqualTo("ach_key", key))
    }

    fun save(row: UserAchievement) {
        if (row.id != OrmTable.ID_UNASSIGNED) {
            dao.update(row)
        } else {
            dao.insert(row)
        }
    }

    fun batchSave(list: List<UserAchievement>) {
        list.forEach { save(it) }
    }

    companion object {
        @Volatile
        private var instance: UserAchievementDaoSource? = null

        fun get(@Suppress("UNUSED_PARAMETER") app: Context): UserAchievementDaoSource =
            instance ?: synchronized(this) {
                instance ?: UserAchievementDaoSource().also { instance = it }
            }
    }
}
