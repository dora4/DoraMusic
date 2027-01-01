/**
 * File: AchievementBackfill.kt
 * 文件：AchievementBackfill.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Backfills achievement history when upgrading from older versions: migrates gallery completion flags and drawn-card counts previously kept in SP and GalleryCard into the unified achievement progress store, exactly once.
 * 职责：旧版本升级时的成就历史数据回填：将早期保存在 SP 完成标记与 GalleryCard 中的图鉴集齐/抽卡张数迁移到统一的成就进度存储，且只执行一次。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import android.content.Context
import dora.db.dao.DaoFactory
import dora.util.LogUtils
import dora.util.SPUtils
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.score.GalleryCard

/**
 * Backfill of historical data carried over from older versions.
 * 旧版本升级上来的历史数据回填。
 *
 * Older versions stored the gallery completion flag in SP and per-book drawn counts in the GalleryCard database,
 * 旧版把「图鉴是否集齐」写在 SP 完成标记、把「每本已抽张数」写在 GalleryCard 数据库，
 * but there was no achievement system back then, so the achievement-specific KVs (KEY_GALLERY_DONE / KEY_GALLERY_BOOK_MAX) are always 0,
 * 但那时还没有成就系统，成就专用 KV（KEY_GALLERY_DONE / KEY_GALLERY_BOOK_MAX）恒为 0，
 * causing AchievementEngine.resync() to miss them, so gallery-count achievements can never be completed.
 * 导致 AchievementEngine.resync() 评估不到，图鉴本数类成就永远补不齐。
 *
 * When the achievement center opens, this object backfills real business data into the achievement KVs (monotonic, idempotent),
 * 本对象在打开成就中心时先把真实业务数据回填进成就 KV（全部只增不减、幂等），
 * then the engine's resync() evaluates unlocks. A one-shot marker avoids querying the DB on every page entry.
 * 再由引擎 resync() 评估解锁。一次性标记避免每次进页面都查库。
 *
 * Backfills achievement history when upgrading from older versions: migrates gallery completion flags and drawn-card counts previously kept in SP and GalleryCard into the unified achievement progress store, exactly once.
 * 旧版本升级时的成就历史数据回填：将早期保存在 SP 完成标记与 GalleryCard 中的图鉴集齐/抽卡张数迁移到统一的成就进度存储，且只执行一次。
 * Main members: GALLERY_COMPLETE_CARDS, KEY_BACKFILLED, ALL_GALLERIES, backfillIfNeeded, app, ds, cards, drawnByGallery.
 * 主要成员：GALLERY_COMPLETE_CARDS、KEY_BACKFILLED、ALL_GALLERIES、backfillIfNeeded、app、ds、cards、drawnByGallery。
 * Key behavior: Reads or writes persisted preferences; Reads or writes the local ORM/SQLite database; Clamps values to safe bounds.
 * 关键行为：读写本地持久化偏好设置；读写本地 ORM/SQLite 数据库；对数值做安全边界钳制。
 */
object AchievementBackfill {

    /** Cards needed to complete each gallery book, consistent with DrawCardActivity's completion check */
    /** 每本图鉴集齐所需张数，与 DrawCardActivity 的完成判定一致 */
    private const val GALLERY_COMPLETE_CARDS = 54

    /** One-shot backfill flag (done once, avoids repeat DB queries; not written on failure so it can retry) */
    /** 一次性回填标记（只做一次，避免重复查库；失败时不写标记，下次可重试） */
    private const val KEY_BACKFILLED = "ach_backfilled_v1"

    /** All gallery ids (including ones not yet released this season but possibly present in historical data) */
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
     * Call on the IO thread: computes the real historical value from the gallery database + SP completion flags and backfills the achievement KV.
     * 在 IO 线程调用：从图鉴数据库 + SP 完成标记统计真实历史值，回填成就 KV。
     * Every step swallows exceptions without writing the one-shot marker, so the next attempt can retry; page opening is never affected.
     * 任何一步异常都吞掉且不写一次性标记，保证下次还能重试；绝不影响页面打开。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun backfillGalleryDataIfNeeded(context: Context) {
        val app = context.applicationContext
        if (SPUtils.readBoolean(app, KEY_BACKFILLED, false)) return
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching {
            val ds = AchievementDataSource.get(app)
            val cards = DaoFactory.getDao(GalleryCard::class.java).selectAll()
            // Counts cards drawn in this book (is_drawn=true)
            // 按本统计已抽（is_drawn=true）张数
            val drawnByGallery = cards
                .filter { it.isDrawn }
                .groupingBy { it.galleryId }
                .eachCount()

            var completedBooks = 0
            ALL_GALLERIES.forEach { id ->
                val drawn = drawnByGallery[id] ?: 0
                // Max cards in one book: gallery novice/master achievements take the maximum over any book
                // 单本最大张数：图鉴新星/大师类成就取「任意一本」的最大值
                ds.backfillSingleGalleryData(id, drawn)
                // Completion check: 54 cards drawn, or the legacy SP completion flag is true (OR of both sources, guarding against lost migration data)
                // 集齐判定：抽满 54 张，或历史 SP 完成标记为 true（双来源取或，防数据迁移丢失）
                val markedDone = SPUtils.readBoolean(app, id, false)
                if (drawn >= GALLERY_COMPLETE_CARDS || markedDone) completedBooks++
            }
            // Completed gallery book count
            // 已集齐图鉴本数
            ds.backfillGalleryDataWhenDone(completedBooks)
            // Write the one-shot marker only when everything succeeds
            // 全部成功才落下一次性标记
            SPUtils.writeBoolean(app, KEY_BACKFILLED, true)
        }.onFailure {
            // Leave the marker unset so the backfill is retried on the next launch
            // 不写入标记，使回填在下次启动时重试
            LogUtils.e("AchievementBackfill", "backfill gallery achievement data failed", it)
        }
    }
}
