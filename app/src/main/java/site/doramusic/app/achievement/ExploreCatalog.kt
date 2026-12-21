package site.doramusic.app.achievement

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * 探索类 source 清单。
 *
 * 探索分两类，必须分开处理，否则计数型成就永远到不了目标：
 * 1. 布尔型：做过即 1（如 EXPLORE_EQ_ADJUST）
 * 2. 计数型：需要真实次数/分钟（如 EXPLORE_COUNT_THEME_CHANGE 3 次、NIGHT_MINUTES 30 分钟）
 *    这些 source 由 ExploreCounterEvaluator（priority=20）处理，DataSource 走计数器而非旗标。
 */
object ExploreCatalog {

    const val PREFIX = "EXPLORE_"

    /** 计数型（需要持久化数值） */
    const val COUNT_THEME_CHANGE = "EXPLORE_COUNT_THEME_CHANGE"
    const val COUNT_NIGHT_MINUTES = "EXPLORE_COUNT_NIGHT_MINUTES"
    const val COUNT_FAV_SONG = "EXPLORE_COUNT_FAV_SONG"

    val COUNT_SOURCES: Set<String> = setOf(COUNT_THEME_CHANGE, COUNT_NIGHT_MINUTES, COUNT_FAV_SONG)

    /** 布尔型旗标 → 展示名资源 ID（合并卡文案用） */
    val FLAGS: List<Pair<String, Int>> = listOf(
        "EXPLORE_EQ_ADJUST" to R.string.ach_explore_eq,
        "EXPLORE_SHAKE_SWITCH" to R.string.ach_explore_shake,
        "EXPLORE_TIMER_PAUSE" to R.string.ach_explore_timer,
        "EXPLORE_PLAYLIST_LOCATE" to R.string.ach_explore_locate,
        "EXPLORE_SEEK_DRAG" to R.string.ach_explore_seek,
        "EXPLORE_PLAY_MODE_SWITCH" to R.string.ach_explore_playmode,
        "EXPLORE_VOLUME_ADJUST" to R.string.ach_explore_volume,
        "EXPLORE_MEDIA_SCAN" to R.string.ach_explore_scan,
        "EXPLORE_COVER_BG_CHANGE" to R.string.ach_explore_bg,
        "EXPLORE_DARK_MODE_ON" to R.string.ach_explore_dark,
        "EXPLORE_SHARE_SONG" to R.string.ach_explore_share,
        "EXPLORE_FEEDBACK" to R.string.ach_explore_feedback,
        "EXPLORE_CHECK_UPDATE" to R.string.ach_explore_version,
    )

    private val FLAG_KEYS: Set<String> = FLAGS.map { it.first }.toSet()

    fun isSource(source: String): Boolean = source.startsWith(PREFIX)

    fun isCount(source: String): Boolean = COUNT_SOURCES.contains(source)

    fun isFlag(source: String): Boolean = FLAG_KEYS.contains(source)

    fun label(source: String): String {
        val ctx = GlobalContext.get()
        val flagRes = FLAGS.firstOrNull { it.first == source }?.second
        if (flagRes != null) return ctx.getString(flagRes)
        return when (source) {
            COUNT_THEME_CHANGE -> ctx.getString(R.string.ach_explore_count_theme)
            COUNT_NIGHT_MINUTES -> ctx.getString(R.string.ach_explore_count_night)
            COUNT_FAV_SONG -> ctx.getString(R.string.ach_explore_count_fav)
            else -> ctx.getString(R.string.ach_merge_name)
        }
    }
}
