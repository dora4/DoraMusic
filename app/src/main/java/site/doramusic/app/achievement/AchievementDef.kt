package site.doramusic.app.achievement

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * 成就文本按 key 动态解析字符串资源。
 *
 * 成就名/描述只以 key 为准（ach_name_<key> / ach_desc_<key>），每次读取都走
 * [GlobalContext] 的当前 resources，因此切换系统语言后无需重新解析 JSON、
 * 也无需重建单例，只要界面重新绑定即可拿到新语言文案。
 * 资源缺失时回退到 JSON 中的原文，保证永不空串。
 */
object AchText {
    fun name(key: String, fallback: String): String = resolve("ach_name_$key", fallback)
    fun desc(key: String, fallback: String): String = resolve("ach_desc_$key", fallback)

    private fun resolve(resName: String, fallback: String): String = try {
        val ctx = GlobalContext.get()
        val id = ctx.resources.getIdentifier(resName, "string", ctx.packageName)
        if (id != 0) ctx.getString(id) else fallback
    } catch (t: Throwable) {
        fallback
    }
}

/**
 * 成就定义（不可变，来自 assets/achievements.json）。
 *
 * @param cat       listen / sign / gallery / explore / master
 * @param source    进度来源，对应评估器支持的 source（PLAY_MINUTES / SIGN_STREAK / EXPLORE_* …）
 * @param unit      进度单位：min / day / song / book / time
 * @param nameFallback  成就名原文（JSON），仅当字符串资源缺失时兜底
 * @param descFallback  成就描述原文（JSON），仅当字符串资源缺失时兜底
 * @param modeTag   达人双线标签（「🎧完整听完」/「⏭未听完」），其余为 null
 * @param hot       是否显示 HOT 角标，对应 JSON 的 "hot"（缺省 false）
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
    val isExplore: Boolean get() = cat == AchCat.EXPLORE

    /** 成就名：按 key 动态读资源，切换语言后自动生效 */
    val name: String get() = AchText.name(key, nameFallback)

    /** 成就描述：按 key 动态读资源，切换语言后自动生效 */
    val desc: String get() = AchText.desc(key, descFallback)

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

/** 分类常量与展示名 */
object AchCat {
    const val ALL = "all"
    const val LISTEN = "listen"
    const val SIGN = "sign"
    const val GALLERY = "gallery"
    const val EXPLORE = "explore"
    const val MASTER = "master"

    /** 除「全部」外的分类，顺序即页面 Tab 顺序。动态读取，切换语言后自动生效 */
    fun categories(): List<Pair<String, String>> = listOf(
        LISTEN to GlobalContext.get().getString(R.string.ach_cat_listen),
        SIGN to GlobalContext.get().getString(R.string.ach_cat_sign),
        GALLERY to GlobalContext.get().getString(R.string.ach_cat_gallery),
        EXPLORE to GlobalContext.get().getString(R.string.ach_cat_explore),
        MASTER to GlobalContext.get().getString(R.string.ach_cat_master),
    )

    /** 全部 Tab 短名。动态读取，切换语言后自动生效 */
    fun tabs(): List<Pair<String, String>> = listOf(
        ALL to GlobalContext.get().getString(R.string.ach_tab_all),
        LISTEN to GlobalContext.get().getString(R.string.ach_tab_listen),
        SIGN to GlobalContext.get().getString(R.string.ach_tab_sign),
        GALLERY to GlobalContext.get().getString(R.string.ach_tab_gallery),
        EXPLORE to GlobalContext.get().getString(R.string.ach_tab_explore),
        MASTER to GlobalContext.get().getString(R.string.ach_tab_master),
    )

    fun title(cat: String): String =
        categories().firstOrNull { it.first == cat }?.second
            ?: GlobalContext.get().getString(R.string.ach_list_all)
}
