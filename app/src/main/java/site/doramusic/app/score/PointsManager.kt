/**
 * File: PointsManager.kt
 * 文件：PointsManager.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Note points manager: accumulates and queries total user notes and reads the points ledger.
 * 职责：音符积分管理器：累加/查询用户总音符并读取积分明细记录。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao

/**
 * PointsManager — Core logic / engine.
 * PointsManager — 核心逻辑 / 引擎。
 * Note points manager: accumulates and queries total user notes and reads the points ledger.
 * 音符积分管理器：累加/查询用户总音符并读取积分明细记录。
 * Main members: pointDao, recordDao, addPoints, record, userPoints, initialPoints, generatedId, newPoints.
 * 主要成员：pointDao、recordDao、addPoints、record、userPoints、initialPoints、generatedId、newPoints。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
object PointsManager {

    /**
     * point dao: used by getDao, selectOne, insertReturnId, update; type OrmDao<UserPoints>.
     * 音符 DAO：被 getDao、selectOne、insertReturnId、update 使用；类型为 OrmDao<UserPoints>。
     */
    private var pointDao: OrmDao<UserPoints> = DaoFactory.getDao(UserPoints::class.java)

    /**
     * record dao: used by getDao, insert, selectAll; type OrmDao<PointsRecord>.
     * 记录 DAO：被 getDao、insert、selectAll 使用；类型为 OrmDao<PointsRecord>。
     */
    private var recordDao: OrmDao<PointsRecord> = DaoFactory.getDao(PointsRecord::class.java)

    /**
     * Adds points.
     * 添加音符。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param type type discriminator
     * @param type 类型标识
     * @param points points collection
     * @param points 音符集合
     * @param extra extra (String?)
     * @param extra extra 参数（类型 String?）
     */
    @JvmOverloads
    fun addPoints(type: String, points: Int, extra: String? = null) {
        val record = PointsRecord(
            type = type,
            points = points,
            extra = extra
        )
        recordDao.insert(record)
        var userPoints = pointDao.selectOne()
        if (userPoints == null) {
            val initialPoints = UserPoints(totalPoints = 0)
            // When the row is needed right after insertion, use insertReturnId to write the id back into the original object
            // 插入后立即要使用的情况，必须用insertReturnId回填id到原对象
            val generatedId = pointDao.insertReturnId(initialPoints)
            userPoints = initialPoints.copy(
                id = generatedId,
                totalPoints = 0
            )
        }
        val newPoints = userPoints.totalPoints + points
        pointDao.update(userPoints.copy(totalPoints = newPoints))
    }

    /**
     * Returns total points.
     * 返回总计音符。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting int
     * @return 返回int
     */
    fun getTotalPoints(): Int {
        return pointDao.selectOne()?.totalPoints ?: 0
    }

    /**
     * Returns records.
     * 返回记录。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting list points record
     * @return 返回list<points record>
     */
    fun getRecords(): List<PointsRecord> {
        return recordDao.selectAll()
    }
}
