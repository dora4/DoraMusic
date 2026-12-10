package site.doramusic.app.score

import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao

object PointsManager {

    private var pointDao: OrmDao<UserPoints> = DaoFactory.getDao(UserPoints::class.java)
    private var recordDao: OrmDao<PointsRecord> = DaoFactory.getDao(PointsRecord::class.java)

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

    fun getTotalPoints(): Int {
        return pointDao.selectOne()?.totalPoints ?: 0
    }

    fun getRecords(): List<PointsRecord> {
        return recordDao.selectAll()
    }
}
