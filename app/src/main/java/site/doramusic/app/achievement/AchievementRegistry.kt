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
 * 成就注册表：assets/achievements.json 常驻内存。
 *
 * - 线程安全：双检 + Mutex，重复 [ensureLoaded] 只解析一次
 * - 扩展：新增成就只改 JSON；未知 source 由 UnknownEvaluator 静默跳过
 * - [eventIndex] 让引擎按 source → key 做 O(1) 分发
 */
object AchievementRegistry {

    private const val ASSET_NAME = "achievements.json"
    private const val DEFAULT_THRESHOLDS = "0,50,150,300,600,1000,1500,2100,3000,4000"

    private val defs = CopyOnWriteArrayList<AchievementDef>()
    private val byKey = ConcurrentHashMap<String, AchievementDef>()
    private val eventIndex = ConcurrentHashMap<String, MutableSet<String>>()
    private val mutex = Mutex()

    @Volatile private var loaded = false
    @Volatile private var thresholds: IntArray = DEFAULT_THRESHOLDS.split(",").map { it.toInt() }.toIntArray()

    suspend fun ensureLoaded(context: Context) {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val text = withContext(Dispatchers.IO) {
                context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
            }
            parse(text)
            loaded = true
        }
    }

    /** Debug / 单测用：直接喂 JSON，不读 assets（不置 loaded，避免影响正式加载） */
    fun loadForTest(json: String) {
        if (byKey.isNotEmpty()) return
        parse(json)
        loaded = true
    }

    private fun parse(json: String) {
        val root = JSONObject(json)
        root.optJSONArray("items")?.forEachObj { o ->
            val d = AchievementDef(
                key = o.optStringDef("key"),
                cat = o.optStringDef("cat"),
                name = o.optStringDef("name"),
                desc = o.optStringDef("desc"),
                target = o.optLongDef("target", 1L).coerceAtLeast(1L),
                unit = o.optStringDef("unit", "次"),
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

    /** 供 Debug 自检用；线上不调用 */
    fun resetForTest() {
        defs.clear(); byKey.clear(); eventIndex.clear(); loaded = false
        thresholds = DEFAULT_THRESHOLDS.split(",").map { it.toInt() }.toIntArray()
    }

    fun all(): List<AchievementDef> = defs
    fun count(): Int = defs.size
    fun byCategory(cat: String): List<AchievementDef> = defs.filter { it.cat == cat }
    operator fun get(key: String): AchievementDef? = byKey[key]
    fun contains(key: String): Boolean = byKey.containsKey(key)

    /** 引擎分发用：某 source 变化会影响哪些成就 */
    fun keysAffectedBySource(source: String): Set<String> = eventIndex[source] ?: emptySet()

    fun totalReward(): Int = defs.sumOf { it.reward }
    fun totalPoints(): Int = defs.sumOf { it.points }

    fun thresholds(): IntArray = thresholds.copyOf()

    /** 成就点 → 等级（1..10） */
    fun levelOf(points: Int): Int {
        var lv = 1
        for (i in thresholds.indices) if (points >= thresholds[i]) lv = i + 1
        return lv.coerceIn(1, thresholds.size)
    }

    /** 该等级的起点点数 */
    fun thresholdOf(level: Int): Int =
        thresholds.getOrNull((level - 1).coerceIn(0, thresholds.lastIndex)) ?: 0

    /** 该等级的上限（下一级门槛）；Lv10 传 Int.MAX_VALUE */
    fun nextThresholdOf(level: Int): Int =
        thresholds.getOrNull(level) ?: Int.MAX_VALUE
}
