/**
 * File: AchieveEvent.kt
 * 文件：AchieveEvent.kt
 * Package: site.doramusic.app.achievement.event
 * 包名：site.doramusic.app.achievement.event
 * Responsibility: The only achievement event factory for business code: builds events from a source string or enum, builds a bare event for unknown sources so registry dispatch still matches, and normalizes EXPLORE_* prefixes.
 * 职责：业务侧唯一成就事件构造入口：支持按 source 字符串或枚举创建事件，未知 source 也构造裸事件以保证注册表分发仍能命中，并对 EXPLORE_* 做前缀处理。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.event

/**
 * The only entry business code needs: `AchieveEvent.ofSource("PLAY_MINUTES")` or passing the enum directly.
 * 业务侧唯一需要调用的入口：`AchieveEvent.ofSource("PLAY_MINUTES")` 或直接传枚举。
 *
 * Payload conventions (evaluators read them as needed and still work without):
 * payload 约定（评估器按需读取，不读也能跑）：
 * - PLAY_MINUTES      long-term total (Int minutes); may be omitted, the evaluator reads DataSource itself
 * - PLAY_MINUTES      长时间累计（Int 分钟），也可不传，评估器自己查 DataSource
 * - SONG_STARTED      playback started (no payload)
 * - SONG_STARTED      播放开始（无 payload）
 * - SIGN_STREAK       Int streak length in days
 * - SIGN_STREAK       Int 连续天数
 * - SIGN_TOTAL_DAYS   Int total days
 * - SIGN_TOTAL_DAYS   Int 累计天数
 * - GALLERY_DRAW_COUNT / GALLERY_DONE_COUNT  gallery events (payload = bookId, nullable)
 * - GALLERY_DRAW_COUNT / GALLERY_DONE_COUNT  图鉴事件（payload = bookId，可空）
 * - GALLERY_SINGLE_MAX                        (payload ignored; always uses each book's maximum in DataSource)
 * - GALLERY_SINGLE_MAX                        （payload 忽略，一律以 DataSource 里各书最大值为准）
 * - FULLY_PLAYED / SKIPPED                    counter +1
 * - FULLY_PLAYED / SKIPPED                    计数 +1
 * - EXPLORE           payload = the concrete EXPLORE_* source (boolean or counter)
 * - EXPLORE           payload = 具体 EXPLORE_* source（布尔或计数）
 *
 * The only achievement event factory for business code: builds events from a source string or enum, builds a bare event for unknown sources so registry dispatch still matches, and normalizes EXPLORE_* prefixes.
 * 业务侧唯一成就事件构造入口：支持按 source 字符串或枚举创建事件，未知 source 也构造裸事件以保证注册表分发仍能命中，并对 EXPLORE_* 做前缀处理。
 * Main members: source, ofSource, normalized, event, realPayload.
 * 主要成员：source、ofSource、normalized、event、realPayload。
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

    /**
     * Companion object — Event definition.
     * 伴生对象 — 事件定义。
     * The only achievement event factory for business code: builds events from a source string or enum, builds a bare event for unknown sources so registry dispatch still matches, and normalizes EXPLORE_* prefixes.
     * 业务侧唯一成就事件构造入口：支持按 source 字符串或枚举创建事件，未知 source 也构造裸事件以保证注册表分发仍能命中，并对 EXPLORE_* 做前缀处理。
     * Main members: ofSource, normalized, event, realPayload.
     * 主要成员：ofSource、normalized、event、realPayload。
     */
    companion object {
        /**
         * String -> event; an unknown source builds a bare event, and dispatch by source still hits the registry.
         * 字符串 → 事件；未知 source 直接构造一个「裸事件」，靠 source 分发仍能命中注册表。
         * EXPLORE_* prefixes are normalized to [EXPLORE], with the original source kept in the payload.
         * EXPLORE_* 前缀统一归到 [EXPLORE]，payload 保留原 source。
         *
         * @return the resulting achieve event payload
         * @return 返回achieve 事件载荷
         */
        fun ofSource(source: String, payload: Any? = null): AchieveEventPayload {
            val normalized = if (source.startsWith("EXPLORE_")) EXPLORE.source else source
            val event = entries.firstOrNull { it.source == normalized }
            val realPayload = if (normalized == EXPLORE.source) source else payload
            return AchieveEventPayload(event, source, realPayload)
        }
    }
}

/**
 * Event + actual source + payload; a null [event] means the registry has no matching enum (handled by UnknownEvaluator)
 * 事件 + 实际来源 + 载荷；[event] 为空表示注册表中没有匹配的枚举（由 UnknownEvaluator 处理）
 * The only achievement event factory for business code: builds events from a source string or enum, builds a bare event for unknown sources so registry dispatch still matches, and normalizes EXPLORE_* prefixes.
 * 业务侧唯一成就事件构造入口：支持按 source 字符串或枚举创建事件，未知 source 也构造裸事件以保证注册表分发仍能命中，并对 EXPLORE_* 做前缀处理。
 * Main members: event, source, payload.
 * 主要成员：event、source、payload。
 */
data class AchieveEventPayload(
    val event: AchieveEvent?,
    val source: String,
    val payload: Any? = null,
)
