package site.doramusic.app.achievement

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

    /** 布尔型旗标 → 展示名（合并卡文案用） */
    val FLAGS: List<Pair<String, String>> = listOf(
        "EXPLORE_EQ_ADJUST" to "均衡器调节",
        "EXPLORE_SHAKE_SWITCH" to "摇一摇",
        "EXPLORE_TIMER_PAUSE" to "定时暂停",
        "EXPLORE_PLAYLIST_LOCATE" to "播放列表定位",
        "EXPLORE_SEEK_DRAG" to "进度拖拽",
        "EXPLORE_PLAY_MODE_SWITCH" to "播放模式切换",
        "EXPLORE_VOLUME_ADJUST" to "音量调节",
        "EXPLORE_MEDIA_SCAN" to "扫描歌曲",
        "EXPLORE_COVER_BG_CHANGE" to "播放器背景",
        "EXPLORE_DARK_MODE_ON" to "深色模式",
        "EXPLORE_SHARE_SONG" to "分享歌曲",
        "EXPLORE_FEEDBACK" to "帮助反馈",
        "EXPLORE_CHECK_UPDATE" to "检测更新",
    )

    private val FLAG_KEYS: Set<String> = FLAGS.map { it.first }.toSet()

    fun isSource(source: String): Boolean = source.startsWith(PREFIX)

    fun isCount(source: String): Boolean = COUNT_SOURCES.contains(source)

    fun isFlag(source: String): Boolean = FLAG_KEYS.contains(source)

    fun label(source: String): String =
        FLAGS.firstOrNull { it.first == source }?.second ?: when (source) {
            COUNT_THEME_CHANGE -> "换装达人"
            COUNT_NIGHT_MINUTES -> "夜猫子"
            COUNT_FAV_SONG -> "音乐收藏家"
            else -> "探索发现"
        }
}
