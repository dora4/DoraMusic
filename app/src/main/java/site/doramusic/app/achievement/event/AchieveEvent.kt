package site.doramusic.app.achievement.event

/**
 * 业务侧唯一需要调用的入口：`AchieveEvent.ofSource("PLAY_MINUTES")` 或直接传枚举。
 *
 * payload 约定（评估器按需读取，不读也能跑）：
 * - PLAY_MINUTES      长时间累计（Int 分钟），也可不传，评估器自己查 DataSource
 * - SONG_STARTED      播放开始（无 payload）
 * - SIGN_STREAK       Int 连续天数
 * - SIGN_TOTAL_DAYS   Int 累计天数
 * - GALLERY_DRAW_COUNT / GALLERY_DONE_COUNT  图鉴事件（payload = bookId，可空）
 * - GALLERY_SINGLE_MAX                        （payload 忽略，一律以 DataSource 里各书最大值为准）
 * - FULLY_PLAYED / SKIPPED                    计数 +1
 * - EXPLORE           payload = 具体 EXPLORE_* source（布尔或计数）
 */
enum class AchieveEvent(val source: String) {
    PLAY_MINUTES("PLAY_MINUTES"),
    SONG_STARTED("PLAY_COUNT"),
    SIGN_STREAK("SIGN_STREAK"),
    SIGN_TOTAL_DAYS("SIGN_TOTAL_DAYS"),
    GALLERY_DRAW_COUNT("GALLERY_DRAW_COUNT"),
    GALLERY_DONE_COUNT("GALLERY_DONE_COUNT"),
    GALLERY_SINGLE_MAX("GALLERY_SINGLE_MAX"),
    FULLY_PLAYED("FULLY_PLAYED"),
    SKIPPED("SKIPPED"),
    EXPLORE("EXPLORE"),
    ;

    companion object {
        /**
         * 字符串 → 事件；未知 source 直接构造一个「裸事件」，靠 source 分发仍能命中注册表。
         * EXPLORE_* 前缀统一归到 [EXPLORE]，payload 保留原 source。
         */
        fun ofSource(source: String, payload: Any? = null): AchieveEventPayload {
            val normalized = if (source.startsWith("EXPLORE_")) EXPLORE.source else source
            val event = entries.firstOrNull { it.source == normalized }
            val realPayload = if (normalized == EXPLORE.source) source else payload
            return AchieveEventPayload(event, source, realPayload)
        }
    }
}

/** 事件 + 实际 source + payload；[event] 为 null 表示注册表里没有对应枚举（交给 UnknownEvaluator） */
data class AchieveEventPayload(
    val event: AchieveEvent?,
    val source: String,
    val payload: Any? = null,
)
