/**
 * File: Evaluators.kt
 * 文件：Evaluators.kt
 * Package: site.doramusic.app.achievement.engine
 * 包名：site.doramusic.app.achievement.engine
 * Responsibility: All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 职责：全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.engine

import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.data.ExploreFlags

/**
 * All evaluators. The engine picks the first supporting one by [ProgressEvaluator.priority] descending.
 * 全部评估器。引擎按 [ProgressEvaluator.priority] 从大到小找第一个 supports 的。
 *
 * Convention: **progress comes either from DataSource's real cumulative value or from the payload's delta semantics,
 * 约定：**进度要么来自 DataSource 的真实累计值，要么来自 payload 的增量语义，
 * Never use the raw value of a single event as total progress** — otherwise per-book gallery progress jumps with the latest book and boolean flags stick at 1.
 * 绝不用「当前这一条事件的裸值」当总进度**——否则单本图鉴会随最近一本跳动、布尔旗标会卡在 1。
 *
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class PlayMinutesEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.totalPlayMinutes()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "PLAY_MINUTES".
     * 数据源：不可变常量；初始值为 "PLAY_MINUTES"。
     */
    companion object { const val SOURCE = "PLAY_MINUTES" }
}

/**
 * PlayCountEvaluator — Core logic / engine.
 * PlayCountEvaluator — 核心逻辑 / 引擎。
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class PlayCountEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.playCount()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "PLAY_COUNT".
     * 数据源：不可变常量；初始值为 "PLAY_COUNT"。
     */
    companion object { const val SOURCE = "PLAY_COUNT" }
}

/**
 * Cumulative played song count (master_play_* in JSON uses source PLAYED_SONGS).
 * 累计播放歌曲数（JSON 里 master_play_* 的 source 是 PLAYED_SONGS）。
 * Reads the same ds.playCount() as [PlayCountEvaluator]: SONG_STARTED event source=PLAY_COUNT,
 * 与 [PlayCountEvaluator] 读同一个 ds.playCount()：SONG_STARTED 事件 source=PLAY_COUNT，
 * but the entry has def.source=PLAYED_SONGS and needs an evaluator whose supports() accepts it to match.
 * 但条目 def.source=PLAYED_SONGS，需要一个 supports("PLAYED_SONGS") 的评估器才能命中。
 *
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class PlayedSongsEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.playCount()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "PLAYED_SONGS".
     * 数据源：不可变常量；初始值为 "PLAYED_SONGS"。
     */
    companion object { const val SOURCE = "PLAYED_SONGS" }
}

/**
 * SignStreakEvaluator — Core logic / engine.
 * SignStreakEvaluator — 核心逻辑 / 引擎。
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class SignStreakEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.signStreak()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "SIGN_STREAK".
     * 数据源：不可变常量；初始值为 "SIGN_STREAK"。
     */
    companion object { const val SOURCE = "SIGN_STREAK" }
}

/**
 * SignTotalDaysEvaluator — Core logic / engine.
 * SignTotalDaysEvaluator — 核心逻辑 / 引擎。
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class SignTotalDaysEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.signTotalDays()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "SIGN_TOTAL_DAYS".
     * 数据源：不可变常量；初始值为 "SIGN_TOTAL_DAYS"。
     */
    companion object { const val SOURCE = "SIGN_TOTAL_DAYS" }
}

/**
 * GalleryDoneEvaluator — Core logic / engine.
 * GalleryDoneEvaluator — 核心逻辑 / 引擎。
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class GalleryDoneEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.completedGalleryCount()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "GALLERY_DONE_COUNT".
     * 数据源：不可变常量；初始值为 "GALLERY_DONE_COUNT"。
     */
    companion object { const val SOURCE = "GALLERY_DONE_COUNT" }
}

/**
 * Single gallery book: always uses the maximum over all books; the payload (bookId) is ignored
 * 单图鉴册：始终取所有图鉴册中的最大值，忽略载荷（bookId）
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class GalleryCounterEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 20; type Int get().
     * 优先级：初始值为 20；类型为 Int get()。
     */
    override val priority: Int get() = 20

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.maxSingleGalleryCount()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "GALLERY_SINGLE_MAX".
     * 数据源：不可变常量；初始值为 "GALLERY_SINGLE_MAX"。
     */
    companion object { const val SOURCE = "GALLERY_SINGLE_MAX" }
}

/**
 * GachaCountEvaluator — Core logic / engine.
 * GachaCountEvaluator — 核心逻辑 / 引擎。
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, SOURCE.
 * 主要成员：ds、priority、supports、eval、SOURCE。
 */
class GachaCountEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == SOURCE

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.totalDrawCount()

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: SOURCE.
     * 主要成员：SOURCE。
     */

    /**
     * source: immutable constant; initialized to "GALLERY_DRAW_COUNT".
     * 数据源：不可变常量；初始值为 "GALLERY_DRAW_COUNT"。
     */
    companion object { const val SOURCE = "GALLERY_DRAW_COUNT" }
}

/**
 * SongCounterEvaluator — Core logic / engine.
 * SongCounterEvaluator — 核心逻辑 / 引擎。
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval, FULLY_PLAYED, SKIPPED.
 * 主要成员：ds、priority、supports、eval、FULLY_PLAYED、SKIPPED。
 */
class SongCounterEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = source == FULLY_PLAYED || source == SKIPPED

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = when (ctx.def.source) {
        FULLY_PLAYED -> ds.fullyPlayedSongs()
        SKIPPED -> ds.skippedSongs()
        else -> 0
    }

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
     * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
     * Main members: FULLY_PLAYED, SKIPPED.
     * 主要成员：FULLY_PLAYED、SKIPPED。
     */
    companion object {

        /**
         * fully played: immutable constant; initialized to "FULLY_PLAYED".
         * fully played：不可变常量；初始值为 "FULLY_PLAYED"。
         */
        const val FULLY_PLAYED = "FULLY_PLAYED"

        /**
         * skipped: immutable constant; initialized to "SKIPPED".
         * skipped：不可变常量；初始值为 "SKIPPED"。
         */
        const val SKIPPED = "SKIPPED"
    }
}

/**
 * Boolean exploration: achieved after >= 1 use (entries with target=1).
 * 布尔型探索：用过 ≥1 次即达成（target=1 的条目）。
 * Evaluation and writing share [ExploreFlags], avoiding a write-count/read-flag mismatch when the sets drift apart.
 * 判定与写入侧共用 [ExploreFlags]，避免两处集合漂移导致「写 count 读 flag」错位。
 *
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval.
 * 主要成员：ds、priority、supports、eval。
 */
class ExploreFlagEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 10; type Int get().
     * 优先级：初始值为 10；类型为 Int get()。
     */
    override val priority: Int get() = 10

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = ExploreFlags.isFlag(source)

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int =
        if (ds.exploreFlag(ctx.def.source)) 1 else 0
}

/**
 * Counter exploration: multi-step tiers for theme/timer/favorite/background (e.g. 3, 10, 100 times).
 * 计数型探索：主题/定时/收藏/背景 的多次阶梯（如 3、10、100 次）。
 * Evaluation and writing share [ExploreFlags]; priority(20) is higher than [ExploreFlagEvaluator],
 * 判定与写入侧共用 [ExploreFlags]；priority(20) 高于 [ExploreFlagEvaluator]，
 * Ensures counter sources use counting first and are never stuck at 1 as flags.
 * 保证计数型 source 优先走计数，不会被 flag 卡在 1。
 *
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: ds, priority, supports, eval.
 * 主要成员：ds、priority、supports、eval。
 */
class ExploreCounterEvaluator(private val ds: AchievementDataSource) : ProgressEvaluator {

    /**
     * priority: initialized to 20; type Int get().
     * 优先级：初始值为 20；类型为 Int get()。
     */
    override val priority: Int get() = 20

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = ExploreFlags.isCount(source)

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = ds.exploreCount(ctx.def.source)
}

/**
 * Fallback: when the registry adds a new source without an evaluator, silently 0 without affecting other achievements
 * 兜底：注册表新增来源但未注册评估器时静默返回 0，不影响其他成就
 * All progress evaluators (play minutes, play count, fully played, skipped, gallery, check-in, exploration and more): sorted by ProgressEvaluator.priority, each supports() check chooses the evaluator and eval() computes the current value.
 * 全部进度评估器集合（播放分钟/播放次数/听完歌曲/跳过歌曲/图鉴/签到/探索等）：按 ProgressEvaluator.priority 从高到低匹配 supports 并计算当前进度值。
 * Main members: priority, supports, eval.
 * 主要成员：priority、supports、eval。
 */
class UnknownEvaluator : ProgressEvaluator {

    /**
     * priority: initialized to Int.MIN_VALUE; type Int get().
     * 优先级：初始值为 Int.MIN_VALUE；类型为 Int get()。
     */
    override val priority: Int get() = Int.MIN_VALUE

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    override fun supports(source: String) = true

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    override suspend fun eval(ctx: EvalContext): Int = 0
}

/**
 * Default evaluator set (order irrelevant; the engine sorts by priority)
 * 默认评估器集合（顺序无关，引擎会按优先级排序）
 * @param ds parameter of type AchievementDataSource
 * @param ds 类型为 AchievementDataSource 的参数
 * @return the resulting list progress evaluator
 * @return 返回list<progress evaluator>
 */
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