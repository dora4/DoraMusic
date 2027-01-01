/**
 * File: ReqBody.kt
 * 文件：ReqBody.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Final HTTP request body model: assembles encrypted/signed fields per SecureMode and converts to an OkHttp RequestBody.
 * 职责：最终 HTTP 请求体模型：按 SecureMode 组装加密/签名字段并转换为 OkHttp RequestBody。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Final request data entity.
 * 请求数据最终实体。
 *
 * @see SecureRequestBuilder.SecureMode
 *
 * Final HTTP request body model: assembles encrypted/signed fields per SecureMode and converts to an OkHttp RequestBody.
 * 最终 HTTP 请求体模型：按 SecureMode 组装加密/签名字段并转换为 OkHttp RequestBody。
 * Main members: mode, key, data, sign, toRequestBody.
 * 主要成员：mode、key、data、sign、toRequestBody。
 * Key behavior: Parses or builds JSON payloads.
 * 关键行为：解析或构造 JSON 数据。
 */
data class ReqBody(

    /**
     * Specifies the security mode name, e.g. ENC.
     * 指定安全模式的名称，如ENC。
     */
    val mode: String = "",

    /**
     * AES key encrypted with the RSA public key.
     * RSA公钥加密后的AES Key。
     */
    val key: String = "",

    /**
     * Data being transferred, may be encrypted with a dynamic AES key.
     * 传输的数据，可使用动态AES Key进行加密。
     */
    val data: String = "",

    /**
     * Client signature, required only in ENC_SIGN mode.
     * 客户端签名，ENC_SIGN模式下，才需要传这个参数。
     */
    val sign: String = "",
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