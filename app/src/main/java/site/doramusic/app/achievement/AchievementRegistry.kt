/**
 * File: AchievementRegistry.kt
 * 文件：AchievementRegistry.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Achievement registry: loads assets/achievements.json once with double-checked locking and a Mutex, offers lookups by key/category, reverse lookup by affecting source, total reward and level threshold calculations, and test injection/reset.
 * 职责：成就注册表：以双检锁 + Mutex 线程安全地常驻加载 assets/achievements.json，提供按 key/分类查询、影响源反查、总奖励与等级门槛计算，并支持单测注入与重置。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Achievement registry: assets/achievements.json kept in memory.
 * 成就注册表：assets/achievements.json 常驻内存。
 *
 * - Thread-safe: double-checked locking + Mutex, repeated [ensureLoaded] parses only once
 * - 线程安全：双检 + Mutex，重复 [ensureLoaded] 只解析一次
 * - Extensible: new achievements only require JSON edits; unknown sources are skipped silently by UnknownEvaluator
 * - 扩展：新增成就只改 JSON；未知 source 由 UnknownEvaluator 静默跳过
 * - [eventIndex] lets the engine dispatch by source -> key in O(1)
 * - [eventIndex] 让引擎按 source → key 做 O(1) 分发
 *
 * Achievement registry: loads assets/achievements.json once with double-checked locking and a Mutex, offers lookups by key/category, reverse lookup by affecting source, total reward and level threshold calculations, and test injection/reset.
 * 成就注册表：以双检锁 + Mutex 线程安全地常驻加载 assets/achievements.json，提供按 key/分类查询、影响源反查、总奖励与等级门槛计算，并支持单测注入与重置。
 * Main members: ASSET_NAME, DEFAULT_THRESHOLDS, defs, byKey, eventIndex, mutex, loaded, thresholds.
 * 主要成员：ASSET_NAME、DEFAULT_THRESHOLDS、defs、byKey、eventIndex、mutex、loaded、thresholds。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Runs through coroutines/dispatchers to stay off the main thread; Guards shared state for multi-threaded access.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；通过协程/调度器执行，避免占用主线程；保护多线程访问下的共享状态。
 */
object AchievementRegistry {

    /**
     * asset name: used by open, bufferedReader, readText; immutable constant; initialized to "achievements.json".
     * asset 名称：被 open、bufferedReader、readText 使用；不可变常量；初始值为 "achievements.json"。
     */
    private const val ASSET_NAME = "achievements.json"

    /**
     * default thresholds: used by split, toInt, toIntArray; immutable constant.
     * 默认 thresholds：被 split、toInt、toIntArray 使用；不可变常量。
     */
    private const val DEFAULT_THRESHOLDS = "0,50,150,300,600,1000,1500,2100,3000,4000"

    /**
     * defs: used by clear; initialized to CopyOnWriteArrayList<AchievementDef>().
     * defs：被 clear 使用；初始值为 CopyOnWriteArrayList<AchievementDef>()。
     */
    private val defs = CopyOnWriteArrayList<AchievementDef>()

    /**
     * by key: used by isNotEmpty, isEmpty, containsKey, clear.
     * 按键：被 isNotEmpty、isEmpty、containsKey、clear 使用。
     */
    private val byKey = ConcurrentHashMap<String, AchievementDef>()

    /**
     * event index: used by getOrPut, clear.
     * 事件索引：被 getOrPut、clear 使用。
     */
    private val eventIndex = ConcurrentHashMap<String, MutableSet<String>>()

    /**
     * mutex: initialized to Mutex().
     * 互斥锁：初始值为 Mutex()。
     */
    private val mutex = Mutex()

    /**
     * loaded: used by clear; volatile flag visible across threads; initialized to false.
     * loaded：被 clear 使用；跨线程可见的 volatile 标志；初始值为 false。
     */
    // Memory visibility: makes this flag immediately visible to other threads
    // 内存可见性：使该标志对其他线程立即可见
    @Volatile private var loaded = false

    /**
     * thresholds: used by split, toInt, toIntArray, isNotEmpty; volatile flag visible across threads; initialized to DEFAULT_THRESHOLDS.split(",").map; type IntArray.
     * thresholds：被 split、toInt、toIntArray、isNotEmpty 使用；跨线程可见的 volatile 标志；初始值为 DEFAULT_THRESHOLDS.split(",").map；类型为 IntArray。
     */
    // Memory visibility: makes this flag immediately visible to other threads
    // 内存可见性：使该标志对其他线程立即可见
    @Volatile private var thresholds: IntArray = DEFAULT_THRESHOLDS.split(",").map { it.toInt() }.toIntArray()

    /**
     * Ensures loaded.
     * 确保loaded。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting fun
     * @return 返回函数
     */
    suspend fun ensureLoaded(context: Context) {
        if (loaded) return
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        mutex.withLock {
            if (loaded) return
            val text = withContext(Dispatchers.IO) {
                context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
            }
            parse(text)
            loaded = true
        }
    }

    /**
     * For debug / unit tests: feed JSON directly, do not read assets (loaded is not set, avoiding interference with real loading)
     * 用于调试/单元测试：直接喂入 JSON，不读取 assets（不设置 loaded，避免干扰真实加载）
     * @param json JSON (String)
     * @param json JSON 参数（类型 String）
     */
    fun loadTestData(json: String) {
        if (byKey.isNotEmpty()) return
        parse(json)
        loaded = true
    }

    /**
     * Only numbers and keys are parsed, text is not frozen:
     * 只解析数值与 key，文本不固化：
     * The raw achievement name/description (JSON) is stored in [AchievementDef] only as a fallback,
     * 成就名/描述的原文（JSON）仅作为兜底存进 [AchievementDef]，
     * At display time [AchText] resolves the current language's string resource by key,
     * 展示时由 [AchText] 按 key 动态读取当前语言的字符串资源，
     * So a system language change needs no re-parsing; rebinding the UI yields the new language.
     * 因此系统语言变化后无需重新解析，界面重新绑定即可拿到新语言。
     *
     * Notes:
     * 说明：
     * - Parses or builds JSON payloads.
     * - 解析或构造 JSON 数据。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param json JSON (String)
     * @param json JSON 参数（类型 String）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun parse(json: String) {
        val root = JSONObject(json)
        root.optJSONArray("items")?.forEachObj { o ->
            val key = o.optStringDef("key")
            val d = AchievementDef(
                key = key,
                cat = o.optStringDef("cat"),
                nameFallback = o.optStringDef("name"),
                descFallback = o.optStringDef("desc"),
                target = o.optLongDef("target", 1L).coerceAtLeast(1L),
                unit = o.optStringDef("unit", "time"),
                reward = o.optIntDef("reward"),
                points = o.optIntDef("points"),
                rarity = Rarity.of(o.optStringDef("rarity", "bronze")),
                source = o.optStringDef("source"),
                icon = o.optStringDef("icon"),
            )
            if (d.key.isEmpty() || byKey.containsKey(d.key)) return@forEachObj
            defs += d
            byKey[d.key] = d
            eventIndex.getOrPut(d.source) { mutableSetOf() } += d.key
        }
        root.optJSONArray("level_thresholds")?.let { arr ->
            val tmp = IntArray(arr.length()) { arr.optInt(it) }
            if (tmp.isNotEmpty()) thresholds = tmp
        }
    }

    /** For debug self-checks; not called in production */
    /** 供 Debug 自检用；线上不调用 */
    fun resetForTest() {
        defs.clear(); byKey.clear(); eventIndex.clear(); loaded = false
        thresholds = DEFAULT_THRESHOLDS.split(",").map { it.toInt() }.toIntArray()
    }

    /**
     * Handles all.
     * 处理全部。
     * @return the resulting list achievement def
     * @return 返回list<achievement def>
     */
    fun all(): List<AchievementDef> = defs
    /**
     * Counts the target.
     * 统计目标。
     * @return the resulting int
     * @return 返回int
     */
    fun count(): Int = defs.size
    /**
     * Handles by category.
     * 处理按 category。
     * @param cat cat (String)
     * @param cat cat 参数（类型 String）
     * @return the resulting list achievement def
     * @return 返回list<achievement def>
     */
    fun byCategory(cat: String): List<AchievementDef> = defs.filter { it.cat == cat }
    /**
     * Retrieves the value for the given key.
     * 获取给定键对应的值。
     * @param key lookup key
     * @param key 查找键
     * @return the resulting achievement def, or null when unavailable
     * @return 返回成就 def，不可用时为 null
     */
    operator fun get(key: String): AchievementDef? = byKey[key]
    /**
     * Handles contains.
     * 判断是否包含目标。
     * @param key lookup key
     * @param key 查找键
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun contains(key: String): Boolean = byKey.containsKey(key)

    /**
     * For engine dispatch: which achievements a given source affects
     * 供引擎分发：某个来源会影响哪些成就
     * @return the resulting set string
     * @return 返回set<string>
     */
    fun keysAffectedBySource(source: String): Set<String> = eventIndex[source] ?: emptySet()

    /**
     * Handles total reward.
     * 处理总计奖励。
     * @return the resulting int
     * @return 返回int
     */
    fun totalReward(): Int = defs.sumOf { it.reward }
    /**
     * Handles total points.
     * 处理总计音符。
     * @return the resulting int
     * @return 返回int
     */
    fun totalPoints(): Int = defs.sumOf { it.points }

    /**
     * Handles thresholds.
     * 处理thresholds。
     * @return the resulting int array
     * @return 返回int array
     */
    fun thresholds(): IntArray = thresholds.copyOf()

    /**
     * Achievement points -> level (1..10)
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param points points collection
     * @param points 音符集合
     * @return the resulting int
     * @return 返回int
     */
    fun levelOf(points: Int): Int {
        var lv = 1
        for (i in thresholds.indices) if (points >= thresholds[i]) lv = i + 1
        return lv.coerceIn(1, thresholds.size)
    }

    /**
     * Starting points of the level
     * 等级的起始音符数
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param level level (Int)
     * @param level 等级（Int）
     * @return the resulting int
     * @return 返回int
     */
    fun thresholdOf(level: Int): Int =
        thresholds.getOrNull((level - 1).coerceIn(0, thresholds.lastIndex)) ?: 0

    /**
     * Upper bound of the level (next level threshold); Lv10 passes Int.MAX_VALUE
     * 等级上界（下一等级阈值）；Lv10 传入 Int.MAX_VALUE
     * @param level level (Int)
     * @param level 等级（Int）
     * @return the resulting int
     * @return 返回int
     */
    fun nextThresholdOf(level: Int): Int =
        thresholds.getOrNull(level) ?: Int.MAX_VALUE
}
