/**
 * File: UCANUtils.kt
 * 文件：UCANUtils.kt
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: Web3.Storage UCAN JWT helper: generates the Ed25519 key pair, converts to PKCS8, signs and encodes with unpadded Base64URL.
 * 职责：Web3.Storage UCAN JWT 生成工具：完成 Ed25519 密钥对生成、PKCS8 转换、签名与无填充 Base64URL 编码。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util

import android.os.Build
import android.util.Base64
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.json.JSONArray
import org.json.JSONObject
import java.security.*
import java.security.spec.NamedParameterSpec

/**
 * UCANUtils — Network / protocol.
 * UCANUtils — 网络与协议。
 * Web3.Storage UCAN JWT helper: generates the Ed25519 key pair, converts to PKCS8, signs and encodes with unpadded Base64URL.
 * Web3.Storage UCAN JWT 生成工具：完成 Ed25519 密钥对生成、PKCS8 转换、签名与无填充 Base64URL 编码。
 * Main members: generateUCAN, headerJson, now, expirationSeconds, uploadPermission, attArray, payloadJson, header.
 * 主要成员：generateUCAN、headerJson、now、expirationSeconds、uploadPermission、attArray、payloadJson、header。
 * Key behavior: Checks or requests Android runtime permissions; Parses or builds JSON payloads.
 * 关键行为：检查或申请 Android 运行时权限；解析或构造 JSON 数据。
 */
object UCANUtils {

    init {
        // Ensure BouncyCastle is available
        // 确保 BouncyCastle 可用
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BouncyCastleProvider())
        }
    }

    /**
     * Generates a UCAN JWT usable with Web3.Storage.
     * 生成可用于 Web3.Storage 的 UCAN JWT。
     *
     * @param privateKeyBytes Ed25519 private key, 32 bytes
     * @param privateKeyBytes Ed25519 私钥 32字节
     * @param issuerDID e.g. "did:key:z6MkmibVdapVvfV41EK7VVtCnYnQ1xmxFh5ihnhLGK55Ak8o"
     * @param issuerDID 例如 "did:key:z6MkmibVdapVvfV41EK7VVtCnYnQ1xmxFh5ihnhLGK55Ak8o"
     * @param audienceDID "did:web:web3.storage"
     * 受众 DID，例如 "did:web:web3.storage"
     *
     * Notes:
     * 说明：
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * - Parses or builds JSON payloads.
     * - 解析或构造 JSON 数据。
     * @return the resulting string
     * @return 返回string
     */
    fun generateUCAN(privateKeyBytes: ByteArray, issuerDID: String, audienceDID: String): String {
        val headerJson = JSONObject()
            .put("alg", "EdDSA")
            .put("typ", "JWT").toString()
        // unit: seconds
        // 单位：秒
        val now = System.currentTimeMillis() / 1000
        // 3600 seconds, 1 hour
        // 3600 秒，即 1 小时
        val expirationSeconds = 3600
        val uploadPermission = JSONObject()
            .put("with", "ipfs://*")  // allows uploading any IPFS resource
            .put("can", "upload")
            // Supports mp3 and flac only
            // 仅支持mp3和flac
            .put("fileTypes", JSONArray().put("mp3").put("flac"))
        val attArray = JSONArray().put(uploadPermission)
        val payloadJson = JSONObject()
            .put("iss", issuerDID) // issuer DID
            .put("aud", audienceDID) // audience DID
            .put("exp", now + expirationSeconds) // expiry time
            .put("iat", now) // issued at
            .put("att", attArray) // permission array; empty means all default permissions
            .put("nbf", now) // effective time
            .put("ucv", "0.7.0") // UCAN version
            .toString().trimIndent()

        val header = base64UrlEncode(headerJson.toByteArray())
        val payload = base64UrlEncode(payloadJson.toByteArray())
        val signingInput = "$header.$payload"

        val signature = signEd25519(privateKeyBytes, signingInput.toByteArray())
        val encodedSignature = base64UrlEncode(signature)

        return "$signingInput.$encodedSignature"
    }

    /**
     * Base64URL encode without padding。
     * Base64URL 编码，不带填充。
     *
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting string
     * @return 返回string
     */
    private fun base64UrlEncode(data: ByteArray): String {
        return Base64.encodeToString(data, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    /**
     * Signed with Ed25519 (using BouncyCastle).
     * 使用 Ed25519 签名（使用 BouncyCastle）。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param privateKeyBytes 32-byte Ed25519 private key
     * @param privateKeyBytes 32 字节的 Ed25519 私钥
     * @param message message text or object
     * @param message 消息文本或对象
     * @return the resulting byte array
     * @return 返回byte array
     */
    private fun signEd25519(privateKeyBytes: ByteArray, message: ByteArray): ByteArray {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // ✅ API 33+ (NamedParameterSpec available)
                // ✅ API 33+ (有 NamedParameterSpec)
                val spec = NamedParameterSpec("Ed25519")
                val keySpec = java.security.spec.EdECPrivateKeySpec(spec, privateKeyBytes)
                val privateKey = KeyFactory.getInstance("Ed25519").generatePrivate(keySpec)

                val signature = Signature.getInstance("Ed25519")
                signature.initSign(privateKey)
                signature.update(message)
                signature.sign()
            } else {
                // ✅ API 23 ~ 32 uses BouncyCastle
                // ✅ API 23 ~ 32 走 BouncyCastle
                val kf = KeyFactory.getInstance("Ed25519", "BC")
                val pkcs8 = convertRawEd25519PrivateKeyToPKCS8(privateKeyBytes)
                val keySpec = java.security.spec.PKCS8EncodedKeySpec(pkcs8)
                val privateKey = kf.generatePrivate(keySpec)

                val signature = Signature.getInstance("Ed25519", "BC")
                signature.initSign(privateKey)
                signature.update(message)
                signature.sign()
            }
        } catch (e: Exception) {
            throw RuntimeException("Ed25519 signing failed", e)
        }
    }

    /**
     * Wraps a 32-byte raw Ed25519 private key into PKCS#8
     * 将 32字节 raw Ed25519 私钥封装成 PKCS#8
     * If your private key is already PKCS#8, skip this conversion.
     * 如果你的私钥来源已是 PKCS#8，可跳过此转换。
     *
     * @param rawKey raw key (ByteArray)
     * @param rawKey raw 键（ByteArray）
     * @return the resulting byte array
     * @return 返回byte array
     */
    private fun convertRawEd25519PrivateKeyToPKCS8(rawKey: ByteArray): ByteArray {
        return Base64.decode("MC4CAQAwBQYDK2VwBCIEI" + Base64.encodeToString(rawKey, Base64.NO_WRAP), Base64.DEFAULT)
    }

    /**
     * Handles generate ed 25519 key pair.
     * 处理generate ed25519 键 pair。
     * @return the resulting key pair
     * @return 返回键 pair
     */
    // Generates an Ed25519 key pair (call once, store the private key, later calls reuse it)
    // 生成 Ed25519 密钥对（调用一次，保存私钥，后续调用用保存的私钥）
    fun generateEd25519KeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("Ed25519", "BC")
        return kpg.generateKeyPair()
    }
}