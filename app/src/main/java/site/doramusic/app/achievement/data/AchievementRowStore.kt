/**
 * File: AchievementRowStore.kt
 * 文件：AchievementRowStore.kt
 * Package: site.doramusic.app.achievement.data
 * 包名：site.doramusic.app.achievement.data
 * Responsibility: Low-level storage adapter for achievement rows: wraps reading UserAchievement rows from the database and SP, single and batch writes, and SP backup key names so storage differences stay hidden.
 * 职责：成就持久化行的底层读写适配：封装从数据库与 SP 读取 UserAchievement 行、单条/批量写回以及 SP 备份键名，屏蔽存储介质差异。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import site.doramusic.app.conf.AppConfig
import androidx.core.content.edit
import dora.util.LogUtils

/**
 * Persistence of achievement state rows (UserAchievement). If you use dora.db, just swap this file for a DAO:
 * 成就状态行（UserAchievement）的持久化。你们用 dora.db 的话，把本文件换成 DAO 即可：
 * - readRows()            → dao.all().associateBy { it.key }
 * - writeRow(row)         → dao.upsert(row)
 * - writeRows(rows)       → dao.batchUpsert(rows)
 *
 * Persists with SharedPreferences + JSON so this module compiles standalone.
 * 这里用 SharedPreferences + JSON 落库，保证本模块独立可编译。
 */

/**
 * Reads rows.
 * 读取数据行。
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * - Clamps values to safe bounds.
 * - 对数值做安全边界钳制。
 * @return the resulting map string user achievement
 * @return 返回map<string,用户 achievement>
 */
fun AchievementDataSource.readRows(): Map<String, UserAchievement> {
    val raw = rowsSp().getString(AppConfig.KEY_ROWS, null) ?: return emptyMap()
    return runCatching {
        val arr = JSONArray(raw)
        val map = HashMap<String, UserAchievement>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val ua = UserAchievement(
                id = o.optLong("id"),
                key = o.optString("key"),
                progress = o.optInt("progress"),
                status = o.optInt("status"),
                unlockedAt = o.optLong("unlockedAt"),
                claimedAt = o.optLong("claimedAt"),
            )
            if (ua.key.isNotEmpty()) map[ua.key] = ua
        }
        map
    }.onFailure {
        // Corrupted saved rows are treated as empty; log the parse error so the bad payload can be diagnosed
        // 损坏的存档按空数据兜底；记录解析错误以便定位坏数据
        LogUtils.e("AchievementRowStore", "parse saved achievement rows failed", it)
    }.getOrDefault(emptyMap())
}

/**
 * Writes row.
 * 写入数据行。
 * @param row row (UserAchievement)
 * @param row 数据行（UserAchievement）
 */
fun AchievementDataSource.writeRow(row: UserAchievement) {
    val rows = readRows().toMutableMap()
    rows[row.key] = row
    writeRows(rows.values.toList())
}

/**
 * Writes rows.
 * 写入数据行。
 * Notes:
 * 说明：
 * - Parses or builds JSON payloads.
 * - 解析或构造 JSON 数据。
 * @param rows rows to process
 * @param rows 待处理的数据行
 */
fun AchievementDataSource.writeRows(rows: List<UserAchievement>) {
    // upsert semantics: overwrite only the keys passed in, other rows must be preserved (otherwise each batch flush wipes historical rows)
    // upsert 语义：只覆盖传入的 key，其它行必须保留（否则每次批量落库都会把历史的行冲掉）
    val all = readRows().toMutableMap()
    rows.forEach { all[it.key] = it }
    val arr = JSONArray()
    all.values.forEach { ua ->
        arr.put(JSONObject().apply {
            put("id", ua.id)
            put("key", ua.key)
            put("progress", ua.progress)
            put("status", ua.status)
            put("unlockedAt", ua.unlockedAt)
            put("claimedAt", ua.claimedAt)
        })
    }
    rowsSp().edit { putString(AppConfig.KEY_ROWS, arr.toString()) }
}

/**
 * Handles rows shared preferences.
 * 处理数据行偏好设置。
 * Notes:
 * 说明：
 * - Reads or writes persisted preferences.
 * - 读写本地持久化偏好设置。
 * @return the resulting shared preferences
 * @return 返回shared preferences
 */
private fun AchievementDataSource.rowsSp(): SharedPreferences =
    appContext.getSharedPreferences(AppConfig.SP_ROWS, Context.MODE_PRIVATE)
