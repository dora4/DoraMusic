/**
 * File: IPFSUtils.kt
 * 文件：IPFSUtils.kt
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: IPFS upload helper: builds the UCAN authorization, uploads files to Web3.Storage and returns the content CID.
 * 职责：IPFS 上传工具：构造 UCAN 授权并上传文件到 Web3.Storage，返回内容 CID。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import site.doramusic.app.util.UCANUtils.generateEd25519KeyPair
import site.doramusic.app.util.UCANUtils.generateUCAN
import java.io.File
import java.io.IOException

/**
 * IPFSUtils — Network / protocol.
 * IPFSUtils — 网络与协议。
 * IPFS upload helper: builds the UCAN authorization, uploads files to Web3.Storage and returns the content CID.
 * IPFS 上传工具：构造 UCAN 授权并上传文件到 Web3.Storage，返回内容 CID。
 * Main members: uploadToWeb3Storage, client, requestBody, keyPair, privateKeyBytes, ucanToken, request, onFailure.
 * 主要成员：uploadToWeb3Storage、client、requestBody、keyPair、privateKeyBytes、ucanToken、request、onFailure。
 * Key behavior: Publishes an event to subscribers; Performs network or WebSocket I/O.
 * 关键行为：向订阅方发布事件；执行网络或 WebSocket 读写。
 */
object IPFSUtils {

    /**
     * Upload to decentralized IPFS storage and return the cid.
     * 上传到IPFS去中心化存储，并返回cid。
     *
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Performs network or WebSocket I/O.
     * - 执行网络或 WebSocket 读写。
     * @param file the target file
     * @param file 目标文件
     * @param onSuccess on success ((String) -> Unit, onError: (String) -> Unit)
     * @param onSuccess on 成功（(String) -> Unit, onError: (String) -> Unit）
     */
    fun uploadToWeb3Storage(file: File, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        val client = OkHttpClient()
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody("application/octet-stream".toMediaTypeOrNull()))
            .build()
        val keyPair = generateEd25519KeyPair()
        val privateKeyBytes: ByteArray = (keyPair.private as Ed25519PrivateKeyParameters).encoded
        val ucanToken = generateUCAN(privateKeyBytes, "did:key:z6MkmibVdapVvfV41EK7VVtCnYnQ1xmxFh5ihnhLGK55Ak8o", "did:web:web3.storage")
        val request = Request.Builder()
            .url("https://api.web3.storage/upload")
            .addHeader("Authorization", "Bearer $ucanToken")
            .post(requestBody)
            .build()
        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                onError(e.message ?: "Upload failed")
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    // Example JSON response:
                    // 返回 JSON 示例：
                    // {
                    //   "cid": "bafybeifg6d..."
                    // }
                    val cid = Regex("\"cid\"\\s*:\\s*\"(.*?)\"").find(responseBody ?: "")?.groupValues?.get(1)
                    if (cid != null) {
                        onSuccess(cid)
                    } else {
                        onError("CID not found in response")
                    }
                } else {
                    onError("Upload failed: ${response.code}")
                }
            }
        })
    }
}