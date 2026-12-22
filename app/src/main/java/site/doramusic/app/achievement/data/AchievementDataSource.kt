package site.doramusic.app.achievement.data

import android.content.Context
import android.content.SharedPreferences
import android.preference.PreferenceManager
import androidx.core.content.edit
import dora.util.SPUtils
import site.doramusic.app.conf.AppConfig

/**
 * 成就进度数据源。
 *
 * 存储约定：进度 KV 统一走 [dora.util.SPUtils]，与业务侧（MusicTimer / CheckInManager /
 * 图鉴 / 抽卡 等）共用同一份 SP 文件（[PreferenceManager.getDefaultSharedPreferences]，
 * 即 <包名>_preferences.xml），避免「key 同名但文件不同」导致评估器恒读到 0。
 */
class AchievementDataSource private constructor(
    private val store: Store,
    internal val appContext: Context,
) {

    // ---------- 只读（评估器用） ----------

    fun totalPlayMinutes(): Int = store.getInt(AppConfig.KEY_TOTAL_PLAY_MINUTES, 0)
    fun playCount(): Int = store.getInt(AppConfig.KEY_PLAY_COUNT, 0)
    fun signStreak(): Int = store.getInt(AppConfig.KEY_SIGN_STREAK, 0)
    fun signTotalDays(): Int = store.getInt(AppConfig.KEY_SIGN_TOTAL, 0)
    fun fullyPlayedSongs(): Int = store.getInt(AppConfig.KEY_FULLY_PLAYED, 0)
    fun skippedSongs(): Int = store.getInt(AppConfig.KEY_SKIPPED, 0)
    fun totalDrawCount(): Int = store.getInt(AppConfig.KEY_DRAW_COUNT, 0)
    fun completedGalleryCount(): Int = store.getInt(AppConfig.KEY_GALLERY_DONE, 0)

    /** 某本图鉴当前已集齐张数（取历史最大值，不随切本回落） */
    fun singleGalleryCount(id: Any?): Int {
        val book = normalizeBookId(id) ?: return 0
        return store.getInt(AppConfig.KEY_GALLERY_BOOK_MAX + book, 0)
    }

    /** 全库单本最大值：图鉴新星/大师要求「任意一本」，所以取 max 而不是当前本 */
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

    fun exploreFlag(source: String): Boolean = store.getBoolean(flagKey(source), false)

    fun exploreCount(source: String): Int = store.getInt(countKey(source), 0)

    // ---------- 写入（业务侧/引擎侧用） ----------

    fun addPlayMinutes(minutes: Int) {
        if (minutes <= 0) return
        store.putInt(AppConfig.KEY_TOTAL_PLAY_MINUTES, totalPlayMinutes() + minutes)
    }

    fun onSongStarted() = store.putInt(AppConfig.KEY_PLAY_COUNT, playCount() + 1)

    fun onFullyPlayed() = store.putInt(AppConfig.KEY_FULLY_PLAYED, fullyPlayedSongs() + 1)

    fun onSkipped() = store.putInt(AppConfig.KEY_SKIPPED, skippedSongs() + 1)

    fun onDraw(count: Int = 1) {
        if (count <= 0) return
        store.putInt(AppConfig.KEY_DRAW_COUNT, totalDrawCount() + count)
    }

    /** 签到：连续天数由 CheckInManager 判定后传入，累计天数自增 */
    fun onSign(streak: Int, totalDays: Int) {
        store.putInt(AppConfig.KEY_SIGN_STREAK, streak.coerceAtLeast(0))
        store.putInt(AppConfig.KEY_SIGN_TOTAL, totalDays.coerceAtLeast(0))
    }

    fun onGalleryCompleted(count: Int = 1) {
        store.putInt(AppConfig.KEY_GALLERY_DONE, (completedGalleryCount() + count).coerceAtLeast(0))
    }

    /** 某本图鉴进度：只写不回退（历史最大值） */
    fun setSingleGalleryCount(id: Any?, count: Int) {
        val book = normalizeBookId(id) ?: return
        val key = AppConfig.KEY_GALLERY_BOOK_MAX + book
        if (count > store.getInt(key, 0)) store.putInt(key, count)
    }

    // ---------- 历史回填（旧版升级上来，业务数据已在但成就 KV 未建立） ----------

    /**
     * 回填「已集齐图鉴本数」，取历史最大值：旧版本完成图鉴时只写了 SP 完成标记和数据库，
     * 没有写成就 KV，升级后需要一个幂等的入口把真实本数补进来。只增不减，重复调用安全。
     */
    fun backfillGalleryDone(count: Int) {
        if (count <= 0) return
        if (count > completedGalleryCount()) store.putInt(AppConfig.KEY_GALLERY_DONE, count)
    }

    /** 回填「某本已集齐张数」，复用 [setSingleGalleryCount] 的只增不减语义 */
    fun backfillSingleGallery(id: Any?, count: Int) = setSingleGalleryCount(id, count)

    /** 回填「抽卡累计次数」，取历史最大值，只增不减 */
    fun backfillDrawCount(count: Int) {
        if (count <= 0) return
        if (count > totalDrawCount()) store.putInt(AppConfig.KEY_DRAW_COUNT, count)
    }

    /**
     * 布尔型探索（用过 ≥1 次即达成）：flag 置 true，并留一份 count=1 便于 UI 展示。
     * 重复调用无副作用（不会把 count 越加越高）。
     */
    fun markExplore(source: String) {
        store.putBoolean(flagKey(source), true)
        if (store.getInt(countKey(source), 0) < 1) store.putInt(countKey(source), 1)
    }

    /**
     * 计数型探索（需要累计到 10/100 次才达成）：theme/sleep/fav/bg 按真实次数累加。
     */
    fun addExploreCount(source: String, delta: Int = 1) {
        if (delta <= 0) return
        val key = countKey(source)
        store.putInt(key, store.getInt(key, 0) + delta)
    }

    /**
     * 统一入口：
     * - source 在 [ExploreFlags.COUNTS] 中 → 计数型，累加（用于 10/100 次的阶梯成就）；
     * - 其余 EXPLORE_* → 布尔型，做过一次即达成（flag=true, count=1）。
     */
    fun onExplore(source: String, delta: Int = 1) {
        if (ExploreFlags.isCount(source)) addExploreCount(source, delta) else markExplore(source)
    }

    // ---------- 内部 ----------

    private fun flagKey(source: String) = AppConfig.KEY_EXPLORE_FLAG + source
    private fun countKey(source: String) = AppConfig.KEY_EXPLORE_COUNT + source

    companion object {

        @Volatile private var instance: AchievementDataSource? = null

        fun get(context: Context): AchievementDataSource =
            instance ?: synchronized(this) {
                instance ?: AchievementDataSource(
                    SpUtilsStore(context.applicationContext),
                    context.applicationContext,
                ).also { instance = it }
            }

        internal fun forTest(store: Store, ctx: Context): AchievementDataSource =
            AchievementDataSource(store, ctx)

        /** bookId 可能是 Int / Long / String，统一成字符串 */
        internal fun normalizeBookId(id: Any?): String? = when (id) {
            null -> null
            is Number -> id.toLong().toString()
            is String -> id.takeIf { it.isNotBlank() }
            else -> id.toString().takeIf { it.isNotBlank() }
        }
    }
}

/**
 * 探索 source 判定（避免 data 层依赖 ExploreCatalog 造成包循环）。
 *
 * 分两类，必须与 achievements.json 的 target 对齐：
 * - [COUNTS] 里的：需要累计次数（target 10 / 100），走 addExploreCount 累加；
 * - 不在这里的 EXPLORE_*：用一次即达成（target 1），走 markExplore 置 flag。
 *
 * 若把"用一次即达成"的 source 误放进 COUNTS，会被当计次、不影响达成（1 次也算）；
 * 但若把"需要 10/100 次"的 source 漏出 COUNTS，会被当 flag 卡在 1，永远解锁不了高阶。
 *
 * 注意：评估器（ExploreFlagEvaluator / ExploreCounterEvaluator）与写入侧（onExplore）
 * 都以本对象为唯一判定来源，避免两处集合漂移导致「写 count 读 flag」错位。
 */
internal object ExploreFlags {

    /** 需要累计次数的探索 source（对应 JSON 里 target≥10 的阶梯成就） */
    private val COUNTS = setOf(
        "EXPLORE_THEME",       // 焕然一新1 / 五彩缤纷10 / 变色龙100
        "EXPLORE_SLEEP",       // 安然入梦1 / 高枕无忧3 / 睡眠大师10
        "EXPLORE_FAVORITE",    // 一见钟情1 / 爱不释手10 / 琳琅满目100
        "EXPLORE_BG",          // 换上新装1 / 变装舞会10 / 百变小樱100
    )

    /** 计数型：需要累计到 10/100 次 */
    fun isCount(source: String) = source in COUNTS

    /** 布尔型：EXPLORE_ 前缀且不在 COUNTS 里 → 用过一次即达成 */
    fun isFlag(source: String) = source.startsWith("EXPLORE_") && source !in COUNTS
}

/** 极简 KV 抽象：换成 SPUtils 时只改这里 */
interface Store {

    fun getInt(key: String, def: Int): Int

    fun putInt(key: String, value: Int)

    fun getBoolean(key: String, def: Boolean): Boolean

    fun putBoolean(key: String, value: Boolean)

    fun keys(): Set<String>
}

/**
 * 委托 [dora.util.SPUtils] 的实现：和业务侧共用同一份 SP 文件，
 * 保证 MusicTimer 写 KEY_TOTAL_PLAY_MINUTES 后，[AchievementDataSource.totalPlayMinutes]
 * 立刻能读到，成就评估不再恒为 0。
 *
 * SPUtils 内部用 [PreferenceManager.getDefaultSharedPreferences]，文件名是
 * `<包名>_preferences.xml`；这里直接拿同一个实例，不硬编码文件名。
 */
class SpUtilsStore(context: Context) : Store {

    private val appCtx: Context = context.applicationContext

    /** 与 SPUtils 内部 sPreferences 是同一个实例；[keys] 遍历与读写都走它 */
    private val sp: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(appCtx)

    override fun getInt(key: String, def: Int): Int =
        SPUtils.readInteger(appCtx, key, def)

    override fun putInt(key: String, value: Int) {
        SPUtils.writeInteger(appCtx, key, value)
    }

    override fun getBoolean(key: String, def: Boolean): Boolean =
        SPUtils.readBoolean(appCtx, key, def)

    override fun putBoolean(key: String, value: Boolean) {
        SPUtils.writeBoolean(appCtx, key, value)
    }

    override fun keys(): Set<String> = sp.all.keys

    companion object {
        /** 仅供日志/调试：默认 SP 文件名 */
        fun defaultSpName(ctx: Context): String = ctx.packageName + "_preferences"
    }
}

/**
 * 独立模块 / 单测用：不依赖 dora，读写 [AppConfig.SP_ACHIEVEMENT] 独立文件。
 * 主工程不再使用（与 MusicTimer 等业务侧不在同一份 SP，会导致评估恒为 0）。
 */
class PrefsStore(context: Context) : Store {

    private val sp: SharedPreferences = context.getSharedPreferences(
        AppConfig.SP_ACHIEVEMENT, Context.MODE_PRIVATE
    )

    override fun getInt(key: String, def: Int) = sp.getInt(key, def)
    override fun putInt(key: String, value: Int) = sp.edit { putInt(key, value) }
    override fun getBoolean(key: String, def: Boolean) = sp.getBoolean(key, def)
    override fun putBoolean(key: String, value: Boolean) = sp.edit { putBoolean(key, value) }
    override fun keys(): Set<String> = sp.all.keys
}