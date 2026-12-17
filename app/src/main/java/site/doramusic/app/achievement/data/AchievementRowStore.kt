package site.doramusic.app.achievement.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import site.doramusic.app.conf.AppConfig
import androidx.core.content.edit

/**
 * 成就状态行（UserAchievement）的持久化。你们用 dora.db 的话，把本文件换成 DAO 即可：
 * - readRows()            → dao.all().associateBy { it.key }
 * - writeRow(row)         → dao.upsert(row)
 * - writeRows(rows)       → dao.batchUpsert(rows)
 *
 * 这里用 SharedPreferences + JSON 落库，保证本模块独立可编译。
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
    }.getOrDefault(emptyMap())
}

fun AchievementDataSource.writeRow(row: UserAchievement) {
    val rows = readRows().toMutableMap()
    rows[row.key] = row
    writeRows(rows.values.toList())
}

fun AchievementDataSource.writeRows(rows: List<UserAchievement>) {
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

private fun AchievementDataSource.rowsSp(): SharedPreferences =
    appContext.getSharedPreferences(AppConfig.SP_ROWS, Context.MODE_PRIVATE)
