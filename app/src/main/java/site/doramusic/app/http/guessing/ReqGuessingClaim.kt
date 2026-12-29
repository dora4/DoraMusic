/**
 * File: ReqGuessingClaim.kt
 * 文件：ReqGuessingClaim.kt
 * Package: site.doramusic.app.http.guessing
 * 包名：site.doramusic.app.http.guessing
 * Responsibility: Quiz reward claim request model selecting the reward to claim and building the body.
 * 职责：竞猜奖励领取请求模型，指定待领取奖励并生成请求体。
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
 * ReqGuessingClaim — Network / protocol.
 * ReqGuessingClaim — 网络与协议。
 * Quiz reward claim request model selecting the reward to claim and building the body.
 * 竞猜奖励领取请求模型，指定待领取奖励并生成请求体。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: guessingId, token, toRequestBody.
 * 主要成员：guessingId、token、toRequestBody。
 * Key behavior: Parses or builds JSON payloads.
 * 关键行为：解析或构造 JSON 数据。
 */
data class ReqGuessingClaim(

    @SerializedName("guessingId")
    val guessingId: Long,

    @SerializedName("token")
    val token: String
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