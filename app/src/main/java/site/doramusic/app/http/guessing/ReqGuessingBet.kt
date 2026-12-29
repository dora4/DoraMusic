/**
 * File: ReqGuessingBet.kt
 * 文件：ReqGuessingBet.kt
 * Package: site.doramusic.app.http.guessing
 * 包名：site.doramusic.app.http.guessing
 * Responsibility: Quiz bet request model carrying quiz id, option and amount and converting to a request body.
 * 职责：竞猜下注请求模型，携带竞猜 ID、选项与金额并转换为请求体。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http.guessing

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * ReqGuessingBet — Network / protocol.
 * ReqGuessingBet — 网络与协议。
 * Quiz bet request model carrying quiz id, option and amount and converting to a request body.
 * 竞猜下注请求模型，携带竞猜 ID、选项与金额并转换为请求体。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: token, guessingId, itemId, score, toRequestBody.
 * 主要成员：token、guessingId、itemId、score、toRequestBody。
 * Key behavior: Parses or builds JSON payloads.
 * 关键行为：解析或构造 JSON 数据。
 */
data class ReqGuessingBet(

    @SerializedName("token")
    val token: String,

    @SerializedName("guessingId")
    val guessingId: Long,

    @SerializedName("itemId")
    val itemId: Long,

    @SerializedName("score")
    val score: Long
) {

    /**
     * Handles to request body.
     * 转换为请求 body。
     * Notes:
     * 说明：
     * - Parses or builds JSON payloads.
     * - 解析或构造 JSON 数据。
     * @return the resulting request body
     * @return 返回请求 body
     */
    fun toRequestBody() : RequestBody {
        return Gson().toJson(this).toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
    }
}