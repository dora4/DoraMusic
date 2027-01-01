/**
 * File: AchievementDef.kt
 * 文件：AchievementDef.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Achievement definitions and text resolution: immutable definition model parsed from assets/achievements.json, category and tab metadata, and helpers that resolve string resources by key (ach_name_<key>/ach_desc_<key>).
 * 职责：成就定义与文本解析：from assets/achievements.json 的不可变成就定义模型、分类与 Tab 元数据，以及按 key 动态解析字符串资源（ach_name_<key>/ach_desc_<key>）的工具。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import dora.util.GlobalContext
import dora.util.LogUtils
import site.doramusic.app.R

/**
 * Achievement text resolves string resources dynamically by key.
 * 成就文本按 key 动态解析字符串资源。
 *
 * Achievement name/description is key-based only (ach_name_<key> / ach_desc_<key>), resolved on every read via
 * 成就名/描述只以 key 为准（ach_name_<key> / ach_desc_<key>），每次读取都走
 * the current resources of [GlobalContext], so switching the system language needs no JSON re-parsing,
 * [GlobalContext] 的当前 resources，因此切换系统语言后无需重新解析 JSON、
 * No singleton rebuild is needed either; rebinding the UI yields the new language strings.
 * 也无需重建单例，只要界面重新绑定即可拿到新语言文案。
 * Falls back to the raw text in JSON when the resource is missing, never producing an empty string.
 * 资源缺失时回退到 JSON 中的原文，保证永不空串。
 *
 * Achievement definitions and text resolution: immutable definition model parsed from assets/achievements.json, category and tab metadata, and helpers that resolve string resources by key (ach_name_<key>/ach_desc_<key>).
 * 成就定义与文本解析：from assets/achievements.json 的不可变成就定义模型、分类与 Tab 元数据，以及按 key 动态解析字符串资源（ach_name_<key>/ach_desc_<key>）的工具。
 * Main members: name, desc, resolve, ctx, id.
 * 主要成员：name、desc、resolve、ctx、id。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行。
 */
object AchText {

    /**
     * Handles name.
     * 处理名称。
     * @param key lookup key
     * @param key 查找键
     * @param fallback fallback (String)
     * @param fallback fallback 参数（类型 String）
     * @return the resulting string
     * @return 返回string
     */
    fun name(key: String, fallback: String): String = resolve("ach_name_$key", fallback)

    /**
     * Handles desc.
     * 处理描述。
     * @param key lookup key
     * @param key 查找键
     * @param fallback fallback (String)
     * @param fallback fallback 参数（类型 String）
     * @return the resulting string
     * @return 返回string
     */
    fun desc(key: String, fallback: String): String = resolve("ach_desc_$key", fallback)

    /**
     * Resolves the target.
     * 解析目标。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param resName resource name (String)
     * @param resName res 名称（String）
     * @param fallback fallback (String)
     * @param fallback fallback 参数（类型 String）
     * @return the resulting string
     * @return 返回string
     */
    private fun resolve(resName: String, fallback: String): String = try {
        val ctx = GlobalContext.get()
        val id = ctx.resources.getIdentifier(resName, "string", ctx.packageName)
        if (id != 0) ctx.getString(id) else fallback
    } catch (t: Throwable) {
        // Resource lookup is a nice-to-have: fall back to the JSON text when the resource cannot be resolved
        // 资源查找属于可选优化：解析失败时退回展示 JSON 原文
        LogUtils.w("AchievementDef", "resolve string resource failed: $resName", t)
        fallback
    }
}

/**
 * Achievement definition (immutable, sourced from assets/achievements.json).
 * 成就定义（不可变，来自 assets/achievements.json）。
 *
 * @param cat       listen / sign / gallery / explore / master
 * 分类：listen / sign / gallery / explore / master
 * @param source    progress source, matching an evaluator-supported source (PLAY_MINUTES / SIGN_STREAK / EXPLORE_* ...)
 * @param source    进度来源，对应评估器支持的 source（PLAY_MINUTES / SIGN_STREAK / EXPLORE_* …）
 * @param unit      progress unit: min / day / song / book / time
 * @param unit      进度单位：min / day / song / book / time
 * @param nameFallback  raw achievement name (JSON), used only when the string resource is missing
 * @param nameFallback  成就名原文（JSON），仅当字符串资源缺失时兜底
 * @param descFallback  raw achievement description (JSON), used only when the string resource is missing
 * @param descFallback  成就描述原文（JSON），仅当字符串资源缺失时兜底
 * @param modeTag   dual-track label for creators ("🎧 Full listen" / "⏭ Not finished"), otherwise null
 * @param modeTag   达人双线标签（「🎧完整听完」/「⏭未听完」），其余为 null
 * @param hot       whether to show the HOT badge, matches "hot" in JSON (default false)
 * @param hot       是否显示 HOT 角标，对应 JSON 的 "hot"（缺省 false）
 *
 * Achievement definitions and text resolution: immutable definition model parsed from assets/achievements.json, category and tab metadata, and helpers that resolve string resources by key (ach_name_<key>/ach_desc_<key>).
 * 成就定义与文本解析：from assets/achievements.json 的不可变成就定义模型、分类与 Tab 元数据，以及按 key 动态解析字符串资源（ach_name_<key>/ach_desc_<key>）的工具。
 * Main members: key, cat, nameFallback, descFallback, target, unit, reward, points.
 * 主要成员：key、cat、nameFallback、descFallback、target、unit、reward、points。
 */
data class AchievementDef(
    val key: String,
    val cat: String,
    val nameFallback: String,
    val descFallback: String,
    val target: Long,
    val unit: String,
    val reward: Int,
    val points: Int,
    val rarity: Rarity,
    val source: String,
    val icon: String,
    val hot: Boolean = false,
) {
    /**
     * is explore: initialized to cat == AchCat.EXPLORE; type Boolean get().
     * 判断探索：初始值为 cat == AchCat.EXPLORE；类型为 Boolean get()。
     */
    val isExplore: Boolean get() = cat == AchCat.EXPLORE

    /** Achievement name: resolved dynamically by key, effective after a language switch */
    /** 成就名：按 key 动态读资源，切换语言后自动生效 */
    val name: String get() = AchText.name(key, nameFallback)

    /** Achievement description: resolved dynamically by key, effective after a language switch */
    /** 成就描述：按 key 动态读资源，切换语言后自动生效 */
    val desc: String get() = AchText.desc(key, descFallback)

    /** Display unit: stored in min, the UI shows the localized "minute" */
    /** 展示用单位：存储用 min，界面显示对应语言的「分钟」 */
    val unitLabel: String
        get() = when (unit) {
            "min" -> GlobalContext.get().getString(R.string.ach_unit_min)
            "day" -> GlobalContext.get().getString(R.string.ach_unit_day)
            "song" -> GlobalContext.get().getString(R.string.ach_unit_song)
            "book" -> GlobalContext.get().getString(R.string.ach_unit_book)
            "time" -> GlobalContext.get().getString(R.string.ach_unit_time)
            else -> unit
        }
}

/**
 * Category constants and display names
 * 分类常量与显示名称
 * Achievement definitions and text resolution: immutable definition model parsed from assets/achievements.json, category and tab metadata, and helpers that resolve string resources by key (ach_name_<key>/ach_desc_<key>).
 * 成就定义与文本解析：from assets/achievements.json 的不可变成就定义模型、分类与 Tab 元数据，以及按 key 动态解析字符串资源（ach_name_<key>/ach_desc_<key>）的工具。
 * Main members: ALL, LISTEN, SIGN, GALLERY, EXPLORE, MASTER, categories, tabs.
 * 主要成员：ALL、LISTEN、SIGN、GALLERY、EXPLORE、MASTER、categories、tabs。
 */
object AchCat {

    /**
     * all: used by get, getString; immutable constant; initialized to "all".
     * 全部：被 get、getString 使用；不可变常量；初始值为 "all"。
     */
    const val ALL = "all"

    /**
     * listen: used by get, getString; immutable constant; initialized to "listen".
     * listen：被 get、getString 使用；不可变常量；初始值为 "listen"。
     */
    const val LISTEN = "listen"

    /**
     * sign: used by get, getString; immutable constant; initialized to "sign".
     * 签名：被 get、getString 使用；不可变常量；初始值为 "sign"。
     */
    const val SIGN = "sign"

    /**
     * gallery: used by get, getString; immutable constant; initialized to "gallery".
     * 图鉴：被 get、getString 使用；不可变常量；初始值为 "gallery"。
     */
    const val GALLERY = "gallery"

    /**
     * explore: used by get, getString; immutable constant; initialized to "explore".
     * 探索：被 get、getString 使用；不可变常量；初始值为 "explore"。
     */
    const val EXPLORE = "explore"

    /**
     * master: used by get, getString; immutable constant; initialized to "master".
     * master：被 get、getString 使用；不可变常量；初始值为 "master"。
     */
    const val MASTER = "master"

    /**
     * Categories other than "All", in page tab order. Read dynamically, effective after a language switch
     * 除“全部”外的分类，按页面标签顺序排列；动态读取，切换语言后生效
     * @return the resulting list pair string string
     * @return 返回list<pair<string,string>>
     */
    fun categories(): List<Pair<String, String>> = listOf(
        LISTEN to GlobalContext.get().getString(R.string.ach_cat_listen),
        SIGN to GlobalContext.get().getString(R.string.ach_cat_sign),
        GALLERY to GlobalContext.get().getString(R.string.ach_cat_gallery),
        EXPLORE to GlobalContext.get().getString(R.string.ach_cat_explore),
        MASTER to GlobalContext.get().getString(R.string.ach_cat_master),
    )

    /**
     * All tab short names. Read dynamically, effective after switching language
     * “全部”标签的简称；动态读取，切换语言后生效
     * @return the resulting list pair string string
     * @return 返回list<pair<string,string>>
     */
    fun tabs(): List<Pair<String, String>> = listOf(
        ALL to GlobalContext.get().getString(R.string.ach_tab_all),
        LISTEN to GlobalContext.get().getString(R.string.ach_tab_listen),
        SIGN to GlobalContext.get().getString(R.string.ach_tab_sign),
        GALLERY to GlobalContext.get().getString(R.string.ach_tab_gallery),
        EXPLORE to GlobalContext.get().getString(R.string.ach_tab_explore),
        MASTER to GlobalContext.get().getString(R.string.ach_tab_master),
    )

    /**
     * Handles title.
     * 处理标题。
     * @param cat cat (String)
     * @param cat cat 参数（类型 String）
     * @return the resulting string
     * @return 返回string
     */
    fun title(cat: String): String =
        categories().firstOrNull { it.first == cat }?.second
            ?: GlobalContext.get().getString(R.string.ach_list_all)
}
