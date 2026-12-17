package site.doramusic.app.achievement

/**
 * 成就定义（不可变，来自 assets/achievements.json）。
 *
 * @param cat       listen / sign / gallery / explore / master
 * @param source    进度来源，对应评估器支持的 source（PLAY_MINUTES / SIGN_STREAK / EXPLORE_* …）
 * @param unit      进度单位：min / 天 / 首 / 张 / 本 / 次
 * @param modeTag   达人双线标签（「🎧完整听完」/「⏭未听完」），其余为 null
 * @param hot       是否显示 HOT 角标，对应 JSON 的 "hot"（缺省 false）
 */
data class AchievementDef(
    val key: String,
    val cat: String,
    val name: String,
    val desc: String,
    val target: Long,
    val unit: String,
    val reward: Int,
    val points: Int,
    val rarity: Rarity,
    val source: String,
    val icon: String,
    val modeTag: String? = null,
    val hot: Boolean = false,
) {
    val isExplore: Boolean get() = cat == AchCat.EXPLORE

    /** 展示用单位：存储用 min，界面显示「分钟」 */
    val unitLabel: String
        get() = when (unit) {
            "min" -> "分钟"
            "day" -> "天"
            "song" -> "首"
            "book" -> "本"
            "time" -> "次"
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

    val TABS: List<Pair<String, String>> = listOf(
        ALL to "全部",
        LISTEN to "聆听",
        SIGN to "坚持",
        GALLERY to "图鉴",
        EXPLORE to "探索",
        MASTER to "达人",
    )

    /** 除「全部」外的分类与标题，顺序即页面 Tab 顺序 */
    val CATEGORIES: List<Pair<String, String>> = listOf(
        LISTEN to "聆听之路",
        SIGN to "每日坚持",
        GALLERY to "收藏图鉴",
        EXPLORE to "探索发现",
        MASTER to "音乐达人",
    )

    fun title(cat: String): String =
        CATEGORIES.firstOrNull { it.first == cat }?.second ?: "全部成就"
}