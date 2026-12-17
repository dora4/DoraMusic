package site.doramusic.app.achievement

import org.json.JSONArray
import org.json.JSONObject

/**
 * JSONObject / JSONArray 的取值扩展。
 * 注：若你们工程里已有同名扩展（org.json 工具类），删掉本文件即可，函数签名一致。
 */
internal fun JSONObject.optLongDef(key: String, def: Long = 0L): Long =
    if (has(key) && !isNull(key)) optLong(key) else def

internal fun JSONObject.optIntDef(key: String, def: Int = 0): Int =
    if (has(key) && !isNull(key)) optInt(key) else def

internal fun JSONObject.optStringDef(key: String, def: String = ""): String =
    if (has(key) && !isNull(key)) optString(key) else def

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotEmpty() } else null

internal fun JSONArray.forEachObj(block: (JSONObject) -> Unit) {
    for (i in 0 until length()) {
        val o = optJSONObject(i) ?: continue
        block(o)
    }
}
