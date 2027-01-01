/**
 * File: AchievementDataSource.kt
 * 文件：AchievementDataSource.kt
 * Package: site.doramusic.app.achievement.data
 * 包名：site.doramusic.app.achievement.data
 * Responsibility: Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
 * 职责：成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.data

import android.content.Context
import android.content.SharedPreferences
import android.preference.PreferenceManager
import androidx.core.content.edit
import dora.util.SPUtils
import site.doramusic.app.conf.AppConfig

/**
 * Achievement progress data source.
 * 成就进度数据源。
 *
 * Storage convention: progress KVs all go through [dora.util.SPUtils], sharing with business code (MusicTimer / CheckInManager /
 * 存储约定：进度 KV 统一走 [dora.util.SPUtils]，与业务侧（MusicTimer / CheckInManager /
 * gallery / gacha etc.) share the same SP file ([PreferenceManager.getDefaultSharedPreferences],
 * 图鉴 / 抽卡 等）共用同一份 SP 文件（[PreferenceManager.getDefaultSharedPreferences]，
 * i.e. <package>_preferences.xml), avoiding evaluators always reading 0 when keys share a name but live in different files.
 * 即 <包名>_preferences.xml），避免「key 同名但文件不同」导致评估器恒读到 0。
 *
 * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
 * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
 * Main members: constructor, store, appContext, totalPlayMinutes, playCount, signStreak, signTotalDays, fullyPlayedSongs.
 * 主要成员：constructor、store、appContext、totalPlayMinutes、playCount、signStreak、signTotalDays、fullyPlayedSongs。
 */
class AchievementDataSource private constructor(
    private val store: Store,
    internal val appContext: Context,
) {

    // ---------- read-only (for evaluators) ----------
    // ---------- 只读（评估器用） ----------

    /**
     * Handles total play minutes.
     * 处理总计播放 minutes。
     * @return the resulting int
     * @return 返回int
     */
    fun totalPlayMinutes(): Int = store.getInt(AppConfig.KEY_TOTAL_PLAY_MINUTES, 0)

    /**
     * Plays count.
     * 播放数量。
     * @return the resulting int
     * @return 返回int
     */
    fun playCount(): Int = store.getInt(AppConfig.KEY_PLAY_COUNT, 0)

    /**
     * Handles sign streak.
     * 处理签名连续。
     * @return the resulting int
     * @return 返回int
     */
    fun signStreak(): Int = store.getInt(AppConfig.KEY_SIGN_STREAK, 0)

    /**
     * Handles sign total days.
     * 处理签名总计 days。
     * @return the resulting int
     * @return 返回int
     */
    fun signTotalDays(): Int = store.getInt(AppConfig.KEY_SIGN_TOTAL, 0)

    /**
     * Handles fully played songs.
     * 处理fully played songs。
     * @return the resulting int
     * @return 返回int
     */
    fun fullyPlayedSongs(): Int = store.getInt(AppConfig.KEY_FULLY_PLAYED, 0)

    /**
     * Handles skipped songs.
     * 处理skipped songs。
     * @return the resulting int
     * @return 返回int
     */
    fun skippedSongs(): Int = store.getInt(AppConfig.KEY_SKIPPED, 0)

    /**
     * Handles total draw count.
     * 处理总计抽卡数量。
     * @return the resulting int
     * @return 返回int
     */
    fun totalDrawCount(): Int = store.getInt(AppConfig.KEY_DRAW_COUNT, 0)

    /**
     * Handles completed gallery count.
     * 处理已完成图鉴数量。
     * @return the resulting int
     * @return 返回int
     */
    fun completedGalleryCount(): Int = store.getInt(AppConfig.KEY_GALLERY_DONE, 0)

    /**
     * Completed card count for a gallery book (historical maximum, never decreases when switching books)
     * 某图鉴册的已完成卡片数（历史最大值，切换图鉴册不会减少）
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @return the resulting int
     * @return 返回int
     */
    fun singleGalleryCount(id: Any?): Int {
        val book = normalizeBookId(id) ?: return 0
        return store.getInt(AppConfig.KEY_GALLERY_BOOK_MAX + book, 0)
    }

    /**
     * Maximum over all books: gallery novice/master require "any book", so the max is used rather than the current book
     * 所有图鉴册中的最大值：图鉴新手/大师成就要求“任意一册”，因此取最大值而非当前册
     * @return the resulting int
     * @return 返回int
     */
    fun maxSingleGalleryCount(): Int {
        var max = 0
        store.keys().forEach { k ->
            if (k.startsWith(AppConfig.KEY_GALLERY_BOOK_MAX)) {
                val v = store.getInt(k, 0)
                if (v > max) max = v
            }
        }
        return max
    }

    /**
     * Handles explore flag.
     * 处理探索标记。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun exploreFlag(source: String): Boolean = store.getBoolean(flagKey(source), false)

    /**
     * Handles explore count.
     * 处理探索数量。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting int
     * @return 返回int
     */
    fun exploreCount(source: String): Int = store.getInt(countKey(source), 0)

    // ---------- write (for business/engine side) ----------
    // ---------- 写入（业务侧/引擎侧用） ----------

    /**
     * Adds play minutes.
     * 添加播放 minutes。
     * @param minutes minutes collection
     * @param minutes minutes集合
     */
    fun addPlayMinutes(minutes: Int) {
        if (minutes <= 0) return
        store.putInt(AppConfig.KEY_TOTAL_PLAY_MINUTES, totalPlayMinutes() + minutes)
    }

    /**
     * Callback for song started.
     * 歌曲 started的回调。
     */
    fun onSongStarted() = store.putInt(AppConfig.KEY_PLAY_COUNT, playCount() + 1)

    /**
     * Callback for fully played.
     * fully played的回调。
     */
    fun onFullyPlayed() = store.putInt(AppConfig.KEY_FULLY_PLAYED, fullyPlayedSongs() + 1)

    /**
     * Callback for skipped.
     * skipped的回调。
     */
    fun onSkipped() = store.putInt(AppConfig.KEY_SKIPPED, skippedSongs() + 1)

    /**
     * Callback for draw.
     * 抽卡的回调。
     * @param count number of items
     * @param count 条目数量
     */
    fun onDraw(count: Int = 1) {
        if (count <= 0) return
        store.putInt(AppConfig.KEY_DRAW_COUNT, totalDrawCount() + count)
    }

    /**
     * Check-in: the streak length is determined by CheckInManager and passed in; the total day count increments
     * 签到：连续天数由 CheckInManager 判定后传入；累计天数递增
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param streak streak (Int)
     * @param streak 连续（Int）
     * @param totalDays total days collection
     * @param totalDays 总计 days集合
     */
    fun onSign(streak: Int, totalDays: Int) {
        store.putInt(AppConfig.KEY_SIGN_STREAK, streak.coerceAtLeast(0))
        store.putInt(AppConfig.KEY_SIGN_TOTAL, totalDays.coerceAtLeast(0))
    }

    /**
     * Callback for gallery completed.
     * 图鉴已完成的回调。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param count number of items
     * @param count 条目数量
     */
    fun onGalleryCompleted(count: Int = 1) {
        store.putInt(AppConfig.KEY_GALLERY_DONE, (completedGalleryCount() + count).coerceAtLeast(0))
    }

    /**
     * Gallery book progress: monotonic writes (historical maximum)
     * 图鉴册进度：单调写入（历史最大值）
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @param count number of items
     * @param count 条目数量
     */
    fun setSingleGalleryCountThreshold(id: Any?, count: Int) {
        val book = normalizeBookId(id) ?: return
        val key = AppConfig.KEY_GALLERY_BOOK_MAX + book
        if (count > store.getInt(key, 0)) store.putInt(key, count)
    }

    // ---------- historical backfill (upgraded from old versions where business data exists but achievement KVs were never created) ----------
    // ---------- 历史回填（旧版升级上来，业务数据已在但成就 KV 未建立） ----------

    /**
     * Backfills "completed gallery book count" using the historical maximum: older versions only wrote the SP completion flag and the database,
     * 回填「已集齐图鉴本数」，取历史最大值：旧版本完成图鉴时只写了 SP 完成标记和数据库，
     * The achievement KV was never written, so an idempotent entry is needed to backfill the real count. Monotonic and safe to repeat.
     * 没有写成就 KV，升级后需要一个幂等的入口把真实本数补进来。只增不减，重复调用安全。
     *
     * @param count number of items
     * @param count 条目数量
     */
    fun backfillGalleryDataWhenDone(count: Int) {
        if (count <= 0) return
        if (count > completedGalleryCount()) store.putInt(AppConfig.KEY_GALLERY_DONE, count)
    }

    /**
     * Backfills "completed cards for a book", reusing [setSingleGalleryCount]'s monotonic semantics
     * 回填“某图鉴册已完成卡片数”，复用 [setSingleGalleryCount] 的单调语义
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @param count number of items
     * @param count 条目数量
     */
    fun backfillSingleGalleryData(id: Any?, count: Int) = setSingleGalleryCountThreshold(id, count)

    /**
     * Backfills "total gacha draws" using the historical maximum, monotonic
     * 用历史最大值回填“累计抽卡次数”，保持单调
     * @param count number of items
     * @param count 条目数量
     */
    fun backfillDrawCountValue(count: Int) {
        if (count <= 0) return
        if (count > totalDrawCount()) store.putInt(AppConfig.KEY_DRAW_COUNT, count)
    }

    /**
     * Boolean exploration (achieved after >= 1 use): flag set to true, with count=1 kept for UI display.
     * 布尔型探索（用过 ≥1 次即达成）：flag 置 true，并留一份 count=1 便于 UI 展示。
     * Repeated calls are side-effect free (count never keeps growing).
     * 重复调用无副作用（不会把 count 越加越高）。
     *
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     */
    fun markExplore(source: String) {
        store.putBoolean(flagKey(source), true)
        if (store.getInt(countKey(source), 0) < 1) store.putInt(countKey(source), 1)
    }

    /**
     * Counter exploration (needs 10/100 accumulated uses): theme/sleep/fav/bg accumulate by real counts.
     * 计数型探索（需要累计到 10/100 次才达成）：theme/sleep/fav/bg 按真实次数累加。
     *
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @param delta delta (Int)
     * @param delta delta 参数（类型 Int）
     */
    fun addExploreCount(source: String, delta: Int = 1) {
        if (delta <= 0) return
        val key = countKey(source)
        store.putInt(key, store.getInt(key, 0) + delta)
    }

    /**
     * Unified entry:
     * 统一入口：
     * - source in [ExploreFlags.COUNTS] -> counter type, accumulate (for 10/100-step achievements);
     * - source 在 [ExploreFlags.COUNTS] 中 → 计数型，累加（用于 10/100 次的阶梯成就）；
     * - Other EXPLORE_* -> boolean type, achieved once performed (flag=true, count=1).
     * - 其余 EXPLORE_* → 布尔型，做过一次即达成（flag=true, count=1）。
     *
     * @param delta delta (Int)
     * @param delta delta 参数（类型 Int）
     */
    fun onExplore(source: String, delta: Int = 1) {
        if (ExploreFlags.isCount(source)) addExploreCount(source, delta) else markExplore(source)
    }

    // ---------- internal ----------
    // ---------- 内部 ----------

    /**
     * Handles flag key.
     * 处理标记键。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    private fun flagKey(source: String) = AppConfig.KEY_EXPLORE_FLAG + source
    /**
     * Counts key.
     * 统计键。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return the resulting fun
     * @return 返回函数
     */
    private fun countKey(source: String) = AppConfig.KEY_EXPLORE_COUNT + source

    /**
     * Companion object — Data access / persistence.
     * 伴生对象 — 数据访问与持久化。
     * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
     * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
     * Main members: instance, get, forTest, normalizeBookId.
     * 主要成员：instance、get、forTest、normalizeBookId。
     * Key behavior: Guards shared state for multi-threaded access.
     * 关键行为：保护多线程访问下的共享状态。
     */
    companion object {

        /**
         * instance: volatile flag visible across threads; initialized to null; type AchievementDataSource?.
         * 实例：跨线程可见的 volatile 标志；初始值为 null；类型为 AchievementDataSource?。
         */
        // Memory visibility: makes this flag immediately visible to other threads
        // 内存可见性：使该标志对其他线程立即可见
        @Volatile private var instance: AchievementDataSource? = null

        /**
         * Retrieves the value for the given key.
         * 获取给定键对应的值。
         * Notes:
         * 说明：
         * - Guards shared state for multi-threaded access.
         * - 保护多线程访问下的共享状态。
         * @param context Android Context used to reach resources and services
         * @param context Android 上下文，用于访问资源与系统服务
         * @return the resulting achievement data source
         * @return 返回成就数据数据源
         */
        fun get(context: Context): AchievementDataSource =
            instance ?: synchronized(this) {
                instance ?: AchievementDataSource(
                    SpUtilsStore(context.applicationContext),
                    context.applicationContext,
                ).also { instance = it }
            }

        /**
         * Handles for test.
         * 处理为 test。
         * @param store store (Store)
         * @param store 存储（Store）
         * @param ctx ctx (Context)
         * @param ctx ctx 参数（类型 Context）
         * @return the resulting achievement data source
         * @return 返回成就数据数据源
         */
        internal fun forTest(store: Store, ctx: Context): AchievementDataSource =
            AchievementDataSource(store, ctx)

        /**
         * bookId may be Int / Long / String, normalized to a string
         * bookId 可为 Int / Long / String，统一规范化为字符串
         * @param id identifier of the target record
         * @param id 目标记录的标识符
         * @return the resulting string, or null when unavailable
         * @return 返回string，不可用时为 null
         */
        internal fun normalizeBookId(id: Any?): String? = when (id) {
            null -> null
            is Number -> id.toLong().toString()
            is String -> id.takeIf { it.isNotBlank() }
            else -> id.toString().takeIf { it.isNotBlank() }
        }
    }
}

/**
 * Exploration source resolution (avoids the data layer depending on ExploreCatalog and creating a package cycle).
 * 探索 source 判定（避免 data 层依赖 ExploreCatalog 造成包循环）。
 *
 * Two categories, must align with target in achievements.json:
 * 分两类，必须与 achievements.json 的 target 对齐：
 * - Items in [COUNTS]: need an accumulated count (target 10 / 100), incremented via addExploreCount;
 * - [COUNTS] 里的：需要累计次数（target 10 / 100），走 addExploreCount 累加；
 * - EXPLORE_* not listed here: achieved on first use (target 1), calling markExplore to set the flag.
 * - 不在这里的 EXPLORE_*：用一次即达成（target 1），走 markExplore 置 flag。
 *
 * If a "one use is enough" source is mistakenly put in COUNTS it is treated as a counter, which still unlocks (1 counts);
 * 若把"用一次即达成"的 source 误放进 COUNTS，会被当计次、不影响达成（1 次也算）；
 * but if a "10/100 times" source is left out of COUNTS it is treated as a flag stuck at 1 and higher tiers can never unlock.
 * 但若把"需要 10/100 次"的 source 漏出 COUNTS，会被当 flag 卡在 1，永远解锁不了高阶。
 *
 * Note: the evaluators (ExploreFlagEvaluator / ExploreCounterEvaluator) and the write side (onExplore)
 * 注意：评估器（ExploreFlagEvaluator / ExploreCounterEvaluator）与写入侧（onExplore）
 * All use this object as the single source of truth, avoiding a write-count/read-flag mismatch when sets drift.
 * 都以本对象为唯一判定来源，避免两处集合漂移导致「写 count 读 flag」错位。
 *
 * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
 * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
 * Main members: COUNTS, isCount, isFlag.
 * 主要成员：COUNTS、isCount、isFlag。
 */
internal object ExploreFlags {

    /** Exploration sources needing accumulated counts (tier achievements with target>=10 in JSON) */
    /** 需要累计次数的探索 source（对应 JSON 里 target≥10 的阶梯成就） */
    private val COUNTS = setOf(
        "EXPLORE_THEME",       // Fresh Look 1 / Colorful 10 / Chameleon 100
        "EXPLORE_SLEEP",       // Sweet Dreams 1 / Restful Sleep 3 / Sleep Master 10
        "EXPLORE_FAVORITE",    // Love at First Sight 1 / Can't Put Down 10 / Dazzling 100
        "EXPLORE_BG",          // New Look 1 / Masquerade 10 / Kaleidoscope 100
    )

    /**
     * Counter type: needs 10/100 accumulated uses
     * 计数型：需要累计使用 10/100 次
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     */
    fun isCount(source: String) = source in COUNTS

    /**
     * Boolean type: EXPLORE_ prefix and not in COUNTS -> one use suffices
     * 布尔类型：EXPLORE_ 前缀且不在 COUNTS 中 -> 单次使用即可
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     */
    fun isFlag(source: String) = source.startsWith("EXPLORE_") && source !in COUNTS
}

/**
 * Minimal KV abstraction: switch to SPUtils by changing only this
 * 极简键值存储抽象：只需改这里即可切换到 SPUtils
 * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
 * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
 * Main members: getInt, putInt, getBoolean, putBoolean, keys.
 * 主要成员：getInt、putInt、getBoolean、putBoolean、keys。
 */
interface Store {

    /**
     * Returns int.
     * 返回int。
     * @param key lookup key
     * @param key 查找键
     * @param def def (Int)
     * @param def def 参数（类型 Int）
     * @return the resulting int
     * @return 返回int
     */
    fun getInt(key: String, def: Int): Int

    /**
     * Handles put int.
     * 处理put int。
     * @param key lookup key
     * @param key 查找键
     * @param value new value
     * @param value 新值
     */
    fun putInt(key: String, value: Int)

    /**
     * Returns boolean.
     * 返回boolean。
     * @param key lookup key
     * @param key 查找键
     * @param def def (Boolean)
     * @param def def 参数（类型 Boolean）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun getBoolean(key: String, def: Boolean): Boolean

    /**
     * Handles put boolean.
     * 处理put boolean。
     * @param key lookup key
     * @param key 查找键
     * @param value new value
     * @param value 新值
     */
    fun putBoolean(key: String, value: Boolean)

    /**
     * Handles keys.
     * 处理keys。
     * @return the resulting set string
     * @return 返回set<string>
     */
    fun keys(): Set<String>
}

/**
 * Delegates to [dora.util.SPUtils]: shares the same SP file with business code,
 * 委托 [dora.util.SPUtils] 的实现：和业务侧共用同一份 SP 文件，
 * Ensures that once MusicTimer writes KEY_TOTAL_PLAY_MINUTES, [AchievementDataSource.totalPlayMinutes]
 * 保证 MusicTimer 写 KEY_TOTAL_PLAY_MINUTES 后，[AchievementDataSource.totalPlayMinutes]
 * is readable immediately, so achievement evaluation no longer always yields 0.
 * 立刻能读到，成就评估不再恒为 0。
 *
 * SPUtils uses [PreferenceManager.getDefaultSharedPreferences] internally, and the file name is
 * SPUtils 内部用 [PreferenceManager.getDefaultSharedPreferences]，文件名是
 * `<package>_preferences.xml`; this takes the very same instance instead of hard-coding the file name.
 * `<包名>_preferences.xml`；这里直接拿同一个实例，不硬编码文件名。
 *
 * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
 * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
 * Main members: appCtx, sp, getInt, putInt, getBoolean, putBoolean, keys, defaultSpName.
 * 主要成员：appCtx、sp、getInt、putInt、getBoolean、putBoolean、keys、defaultSpName。
 * Key behavior: Reads or writes persisted preferences.
 * 关键行为：读写本地持久化偏好设置。
 */
class SpUtilsStore(context: Context) : Store {

    /**
     * app ctx: used by getDefaultSharedPreferences, readInteger, writeInteger, readBoolean; initialized to context.applicationContext; type Context.
     * 应用 ctx：被 getDefaultSharedPreferences、readInteger、writeInteger、readBoolean 使用；初始值为 context.applicationContext；类型为 Context。
     */
    private val appCtx: Context = context.applicationContext

    /** Same instance as SPUtils' internal sPreferences; [keys] traversal, reads and writes all go through it */
    /** 与 SPUtils 内部 sPreferences 是同一个实例；[keys] 遍历与读写都走它 */
    private val sp: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(appCtx)

    /**
     * Returns int.
     * 返回int。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param key lookup key
     * @param key 查找键
     * @param def def (Int)
     * @param def def 参数（类型 Int）
     * @return the resulting int
     * @return 返回int
     */
    override fun getInt(key: String, def: Int): Int =
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.readInteger(appCtx, key, def)

    /**
     * Handles put int.
     * 处理put int。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param key lookup key
     * @param key 查找键
     * @param value new value
     * @param value 新值
     * @return the resulting fun
     * @return 返回函数
     */
    override fun putInt(key: String, value: Int) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeInteger(appCtx, key, value)
    }

    /**
     * Returns boolean.
     * 返回boolean。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param key lookup key
     * @param key 查找键
     * @param def def (Boolean)
     * @param def def 参数（类型 Boolean）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    override fun getBoolean(key: String, def: Boolean): Boolean =
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.readBoolean(appCtx, key, def)

    /**
     * Handles put boolean.
     * 处理put boolean。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param key lookup key
     * @param key 查找键
     * @param value new value
     * @param value 新值
     * @return the resulting fun
     * @return 返回函数
     */
    override fun putBoolean(key: String, value: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(appCtx, key, value)
    }

    /**
     * Handles keys.
     * 处理keys。
     * @return the resulting set string
     * @return 返回set<string>
     */
    override fun keys(): Set<String> = sp.all.keys

    /**
     * Companion object — Data access / persistence.
     * 伴生对象 — 数据访问与持久化。
     * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
     * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
     * Main members: defaultSpName.
     * 主要成员：defaultSpName。
     */
    companion object {
        /**
         * For logging/debug only: the default SP file name
         * 仅用于日志/调试：默认 SP 文件名
         * @param ctx ctx (Context)
         * @param ctx ctx 参数（类型 Context）
         * @return the resulting string
         * @return 返回string
         */
        fun defaultSpName(ctx: Context): String = ctx.packageName + "_preferences"
    }
}

/**
 * For standalone modules / unit tests: no dora dependency, reads and writes the separate [AppConfig.SP_ACHIEVEMENT] file.
 * 独立模块 / 单测用：不依赖 dora，读写 [AppConfig.SP_ACHIEVEMENT] 独立文件。
 * No longer used by the main app (it uses a different SP than business code such as MusicTimer, which would always evaluate to 0).
 * 主工程不再使用（与 MusicTimer 等业务侧不在同一份 SP，会导致评估恒为 0）。
 *
 * Achievement progress data source: reads and writes cumulative minutes, play counts, check-in streak/total days, gacha and gallery progress and exploration flags/counters through SPUtils, and defines exploration badge constants plus memory/SP storage abstractions.
 * 成就进度数据源：统一通过 SPUtils 读写累计播放分钟、播放次数、签到连续/总天数、抽卡与图鉴进度、探索型 flag/计数，并定义探索徽标常量与内存/SP 两种存储抽象。
 * Main members: sp, getInt, putInt, getBoolean, putBoolean, keys.
 * 主要成员：sp、getInt、putInt、getBoolean、putBoolean、keys。
 * Key behavior: Reads or writes persisted preferences.
 * 关键行为：读写本地持久化偏好设置。
 */
class PrefsStore(context: Context) : Store {

    /**
     * shared preferences: used by getSharedPreferences, getInt, getBoolean; type SharedPreferences.
     * 偏好设置：被 getSharedPreferences、getInt、getBoolean 使用；类型为 SharedPreferences。
     */
    private val sp: SharedPreferences = context.getSharedPreferences(
        AppConfig.SP_ACHIEVEMENT, Context.MODE_PRIVATE
    )

    /**
     * Returns int.
     * 返回int。
     * @param key lookup key
     * @param key 查找键
     * @param def def (Int)
     * @param def def 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun getInt(key: String, def: Int) = sp.getInt(key, def)
    /**
     * Handles put int.
     * 处理put int。
     * @param key lookup key
     * @param key 查找键
     * @param value new value
     * @param value 新值
     * @return the resulting fun
     * @return 返回函数
     */
    override fun putInt(key: String, value: Int) = sp.edit { putInt(key, value) }
    /**
     * Returns boolean.
     * 返回boolean。
     * @param key lookup key
     * @param key 查找键
     * @param def def (Boolean)
     * @param def def 参数（类型 Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun getBoolean(key: String, def: Boolean) = sp.getBoolean(key, def)
    /**
     * Handles put boolean.
     * 处理put boolean。
     * @param key lookup key
     * @param key 查找键
     * @param value new value
     * @param value 新值
     * @return the resulting fun
     * @return 返回函数
     */
    override fun putBoolean(key: String, value: Boolean) = sp.edit { putBoolean(key, value) }
    /**
     * Handles keys.
     * 处理keys。
     * @return the resulting set string
     * @return 返回set<string>
     */
    override fun keys(): Set<String> = sp.all.keys
}