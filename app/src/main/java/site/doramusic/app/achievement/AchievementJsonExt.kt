/**
 * File: AchievementJsonExt.kt
 * 文件：AchievementJsonExt.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Kotlin extensions over org.json: default-valued optLong/optInt/optString helpers for JSONObject/JSONArray plus object iteration, used by achievement config parsing.
 * 职责：org.json 的 Kotlin 取值扩展：为 JSONObject/JSONArray 提供带默认值的 optLong/optInt/optString 与对象遍历，供成就配置解析使用。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import org.json.JSONArray
import org.json.JSONObject

/**
 * Value accessors for JSONObject / JSONArray.
 * JSONObject / JSONArray 的取值扩展。
 * Note: if your project already has the same-named extension (org.json helpers), delete this file; the signatures match.
 * 注：若你们工程里已有同名扩展（org.json 工具类），删掉本文件即可，函数签名一致。
 *
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * @param key lookup key
 * @param key 查找键
 * @param def def (Long)
 * @param def def 参数（类型 Long）
 * @return the resulting long
 * @return 返回长按
 */
internal fun JSONObject.optLongDef(key: String, def: Long = 0L): Long =
    if (has(key) && !isNull(key)) optLong(key) else def

/**
 * Handles opt int def.
 * 处理opt int def。
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * @param key lookup key
 * @param key 查找键
 * @param def def (Int)
 * @param def def 参数（类型 Int）
 * @return the resulting int
 * @return 返回int
 */
internal fun JSONObject.optIntDef(key: String, def: Int = 0): Int =
    if (has(key) && !isNull(key)) optInt(key) else def

/**
 * Handles opt string def.
 * 处理opt string def。
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * @param key lookup key
 * @param key 查找键
 * @param def def (String)
 * @param def def 参数（类型 String）
 * @return the resulting string
 * @return 返回string
 */
internal fun JSONObject.optStringDef(key: String, def: String = ""): String =
    if (has(key) && !isNull(key)) optString(key) else def

/**
 * Handles opt string or null.
 * 处理opt string or 空值。
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * @param key lookup key
 * @param key 查找键
 * @return the resulting string, or null when unavailable
 * @return 返回string，不可用时为 null
 */
internal fun JSONObject.optStringOrNull(key: String): String? =
    if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotEmpty() } else null

/**
 * Handles for each obj.
 * 处理为 each obj。
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * @param block block ((JSONObject) -> Unit)
 * @param block 阻塞（(JSONObject) -> Unit）
 */
internal fun JSONArray.forEachObj(block: (JSONObject) -> Unit) {
    for (i in 0 until length()) {
        val o = optJSONObject(i) ?: continue
        block(o)
    }
}
