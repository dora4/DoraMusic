package site.doramusic.app.achievement

import android.content.Context
import dora.db.dao.DaoFactory
import dora.util.SPUtils
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.score.GalleryCard

/**
 * 旧版本升级上来的历史数据回填。
 *
 * 旧版把「图鉴是否集齐」写在 SP 完成标记、把「每本已抽张数」写在 GalleryCard 数据库，
 * 但那时还没有成就系统，成就专用 KV（KEY_GALLERY_DONE / KEY_GALLERY_BOOK_MAX）恒为 0，
 * 导致 AchievementEngine.resync() 评估不到，图鉴本数类成就永远补不齐。
 *
 * 本对象在打开成就中心时先把真实业务数据回填进成就 KV（全部只增不减、幂等），
 * 再由引擎 resync() 评估解锁。一次性标记避免每次进页面都查库。
 */
object AchievementBackfill {

    /** 每本图鉴集齐所需张数，与 DrawCardActivity 的完成判定一致 */
    private const val GALLERY_COMPLETE_CARDS = 54

    /** 一次性回填标记（只做一次，避免重复查库；失败时不写标记，下次可重试） */
    private const val KEY_BACKFILLED = "ach_backfilled_v1"

    /** 全部图鉴 id（含本期未上线的，历史库里可能存在） */
    private val ALL_GALLERIES = listOf(
        AppConfig.GALLERY_RAIN_FOREST,
        AppConfig.GALLERY_GLACIER,
        AppConfig.GALLERY_DESERT,
        AppConfig.GALLERY_CITY,
        AppConfig.GALLERY_COUNTRYSIDE,
        AppConfig.GALLERY_PLATEAU,
        AppConfig.GALLERY_BEACH,
        AppConfig.GALLERY_MOUNTAIN,
        AppConfig.GALLERY_UNDERSEA,
        AppConfig.GALLERY_HIGHWAY,
    )

    /**
     * 在 IO 线程调用：从图鉴数据库 + SP 完成标记统计真实历史值，回填成就 KV。
     * 任何一步异常都吞掉且不写一次性标记，保证下次还能重试；绝不影响页面打开。
     */
    fun backfillIfNeeded(context: Context) {
        val app = context.applicationContext
        if (SPUtils.readBoolean(app, KEY_BACKFILLED, false)) return
        runCatching {
            val ds = AchievementDataSource.get(app)
            val cards = DaoFactory.getDao(GalleryCard::class.java).selectAll()
            // 按本统计已抽（is_drawn=true）张数
            val drawnByGallery = cards
                .filter { it.isDrawn }
                .groupingBy { it.galleryId }
                .eachCount()

            var completedBooks = 0
            ALL_GALLERIES.forEach { id ->
                val drawn = drawnByGallery[id] ?: 0
                // 单本最大张数：图鉴新星/大师类成就取「任意一本」的最大值
                ds.backfillSingleGallery(id, drawn)
                // 集齐判定：抽满 54 张，或历史 SP 完成标记为 true（双来源取或，防数据迁移丢失）
                val markedDone = SPUtils.readBoolean(app, id, false)
                if (drawn >= GALLERY_COMPLETE_CARDS || markedDone) completedBooks++
            }
            // 已集齐图鉴本数
            ds.backfillGalleryDone(completedBooks)
            // 全部成功才落下一次性标记
            SPUtils.writeBoolean(app, KEY_BACKFILLED, true)
        }
    }
}
