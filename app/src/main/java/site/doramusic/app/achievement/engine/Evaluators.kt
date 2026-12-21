package site.doramusic.app.achievement.engine

import site.doramusic.app.achievement.ExploreCatalog
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.data.ExploreFlags

/**
 * 全部评估器。引擎按 [ProgressEvaluator.priority] 从大到小找第一个 supports 的。
 *
 * 约定：**进度要么来自 DataSource 的真实累计值，要么来自 payload 的增量语义，
 * 绝不用「当前这一条事件的裸值」当总进度**——否则单本图鉴会随最近一本跳动、布尔旗标会卡在 1。
 */
class PlayMinutesEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.totalPlayMinutes()

    companion object { const val SOURCE = "PLAY_MINUTES" }
}

class PlayCountEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.playCount()

    companion object { const val SOURCE = "PLAY_COUNT" }
}

/**
 * 累计播放歌曲数（JSON 里 master_play_* 的 source 是 PLAYED_SONGS）。
 * 与 [PlayCountEvaluator] 读同一个 ds.playCount()：SONG_STARTED 事件 source=PLAY_COUNT，
 * 但条目 def.source=PLAYED_SONGS，需要一个 supports("PLAYED_SONGS") 的评估器才能命中。
 */
class PlayedSongsEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.playCount()

    companion object { const val SOURCE = "PLAYED_SONGS" }
}

class SignStreakEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.signStreak()

    companion object { const val SOURCE = "SIGN_STREAK" }
}

class SignTotalDaysEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.signTotalDays()

    companion object { const val SOURCE = "SIGN_TOTAL_DAYS" }
}

class GalleryDoneEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.completedGalleryCount()

    companion object { const val SOURCE = "GALLERY_DONE_COUNT" }
}

/** 图鉴单本：一律取「全库单本最大值」，payload（bookId）不参与计算 */
class GalleryCounterEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 20
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.maxSingleGalleryCount()

    companion object { const val SOURCE = "GALLERY_SINGLE_MAX" }
}

class GachaCountEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == SOURCE
    override suspend fun eval(ctx: EvalContext): Int = ds.totalDrawCount()

    companion object { const val SOURCE = "GALLERY_DRAW_COUNT" }
}

class SongCounterEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = source == FULLY_PLAYED || source == SKIPPED
    override suspend fun eval(ctx: EvalContext): Int = when (ctx.def.source) {
        FULLY_PLAYED -> ds.fullyPlayedSongs()
        SKIPPED -> ds.skippedSongs()
        else -> 0
    }

    companion object {
        const val FULLY_PLAYED = "FULLY_PLAYED"
        const val SKIPPED = "SKIPPED"
    }
}

/**
 * 布尔型探索：用过 ≥1 次即达成（target=1 的条目）。
 * 判定与写入侧共用 [ExploreFlags]，避免两处集合漂移导致「写 count 读 flag」错位。
 */
class ExploreFlagEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 10
    override fun supports(source: String) = ExploreFlags.isFlag(source)
    override suspend fun eval(ctx: EvalContext): Int =
        if (ds.exploreFlag(ctx.def.source)) 1 else 0
}

/**
 * 计数型探索：主题/定时/收藏/背景 的多次阶梯（如 3、10、100 次）。
 * 判定与写入侧共用 [ExploreFlags]；priority(20) 高于 [ExploreFlagEvaluator]，
 * 保证计数型 source 优先走计数，不会被 flag 卡在 1。
 */
class ExploreCounterEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {
    override val priority: Int get() = 20
    override fun supports(source: String) = ExploreFlags.isCount(source)
    override suspend fun eval(ctx: EvalContext): Int = ds.exploreCount(ctx.def.source)
}

/** 兜底：注册表加了新 source 但没写评估器时，静默 0，不影响其它成就 */
class UnknownEvaluator : ProgressEvaluator {
    override val priority: Int get() = Int.MIN_VALUE
    override fun supports(source: String) = true
    override suspend fun eval(ctx: EvalContext): Int = 0
}

/** 默认评估器集合（顺序无所谓，引擎按 priority 排序） */
fun defaultEvaluators(ds: AchievementDataSource): List<ProgressEvaluator> = listOf(
    ExploreCounterEvaluator(ds),
    GalleryCounterEvaluator(ds),
    PlayMinutesEvaluator(ds),
    PlayCountEvaluator(ds),
    PlayedSongsEvaluator(ds),
    SignStreakEvaluator(ds),
    SignTotalDaysEvaluator(ds),
    GalleryDoneEvaluator(ds),
    GachaCountEvaluator(ds),
    SongCounterEvaluator(ds),
    ExploreFlagEvaluator(ds),
    UnknownEvaluator(),
)