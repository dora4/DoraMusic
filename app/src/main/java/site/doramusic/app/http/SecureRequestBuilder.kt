/**
 * File: SecureRequestBuilder.kt
 * 文件：SecureRequestBuilder.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Secure request builder: defines the SecureMode encryption modes, generates random keys and wraps business requests into secure bodies per mode.
 * 职责：安全请求构造器：定义 SecureMode 加密模式、生成随机密钥，并按模式把业务请求封装为安全请求体。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import dora.util.CryptoUtils
import java.security.SecureRandom

/**
 * SecureRequestBuilder — Network / protocol.
 * SecureRequestBuilder — 网络与协议。
 * Secure request builder: defines the SecureMode encryption modes, generates random keys and wraps business requests into secure bodies per mode.
 * 安全请求构造器：定义 SecureMode 加密模式、生成随机密钥，并按模式把业务请求封装为安全请求体。
 * Main members: AES_KEY_LENGTH, RSA_PUBLIC, getRandomKey, sb, random, build, aesKey.
 * 主要成员：AES_KEY_LENGTH、RSA_PUBLIC、getRandomKey、sb、random、build、aesKey。
 */
object SecureRequestBuilder {

    /**
     * aes key length: immutable constant; initialized to 16.
     * aes 键长度：不可变常量；初始值为 16。
     */
    const val AES_KEY_LENGTH = 16

    /**
     * rsa public: used by encryptByPublic; immutable constant.
     * rsa public：被 encryptByPublic 使用；不可变常量。
     */
    const val RSA_PUBLIC = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA0SGScqloAM1pJQ2ERUE+\n" +
            "xP/Dy+UY8e8a5HtLfVCQgpheQ64MHro1XuIhW4lTxw31EFurOqvZEHive9kJ4xy9\n" +
            "Ghw1hbrUfxKCig+g6naD13idePYHJ29M2LMw9JRzAwalDVl7RplEOxL25+cqJKjA\n" +
            "2Z6pwNrkLXaNYl6zPxW+TMD8tGQ0krWpt5+K5qiuTogJCTmmgDbUzcB0wQh0Hxcv\n" +
            "Uwo7GjjFN6dVXHHtJ1smrrFvKFDetGclDLJtsrgYGXUiyOKyTnEsKn/W31fPzL4s\n" +
            "kdJSpbqjU5ZpXvQewDx75A8MK5JUnBf8y9UOTKyUj0JmYdEyOD41rVCzgSTf4J3j\n" +
            "3wIDAQAB"

    /**
     * SecureMode — Network / protocol.
     * SecureMode — 网络与协议。
     * Secure request builder: defines the SecureMode encryption modes, generates random keys and wraps business requests into secure bodies per mode.
     * 安全请求构造器：定义 SecureMode 加密模式、生成随机密钥，并按模式把业务请求封装为安全请求体。
     */
    enum class SecureMode {
        NONE,
        ENC,
        /**
         * enum_entry — Network / protocol.
         * enum_entry — 网络与协议。
         * Secure request builder: defines the SecureMode encryption modes, generates random keys and wraps business requests into secure bodies per mode.
         * 安全请求构造器：定义 SecureMode 加密模式、生成随机密钥，并按模式把业务请求封装为安全请求体。
         */
        ENC_SIGN
    }

    /**
     * Returns random key.
     * 返回随机键。
     * @return the resulting string
     * @return 返回string
     */
    @JvmStatic
    fun getRandomKey(): String {
        val sb = StringBuilder(AES_KEY_LENGTH)
        val random = SecureRandom()
        repeat(AES_KEY_LENGTH) {
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (random.nextInt(3)) {
                0 -> {
                    // 0-9
                    sb.append(random.nextInt(10))
                }
                1 -> {
                    // A-Z
                    sb.append((random.nextInt(26) + 'A'.code).toChar())
                }
                2 -> {
                    // a-z
                    sb.append((random.nextInt(26) + 'a'.code).toChar())
                }
            }
        }
        return sb.toString()
    }

    /**
     * Builds the target.
     * 构造目标。
     * @param req req (BaseReq)
     * @param req req 参数（类型 BaseReq）
     * @param mode the play mode to apply
     * @param mode 要应用的播放模式
     * @return the resulting req body, or null when unavailable
     * @return 返回req body，不可用时为 null
     */
    @JvmStatic
    fun build(
        req: BaseReq,
        mode: SecureMode
    ): ReqBody? {
        return when (mode) {
            SecureMode.NONE -> {
                ReqBody(
                    mode = "NONE",
                    data = req.payload
                )
            }
            SecureMode.ENC -> {
                val aesKey = getRandomKey()
                ReqBody(
                    mode = "ENC",
                    key = CryptoUtils.encryptByPublic(RSA_PUBLIC, aesKey),
                    data = CryptoUtils.encryptAES(aesKey, req.payload)
                )
            }
            SecureMode.ENC_SIGN -> {
                null
            }
        }
    }
}