/**
 * File: BaseReq.kt
 * 文件：BaseReq.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Request base class: provides localized content per system language, parameter ordering and similar shared helpers for Req* models.
 * 职责：请求基类：提供按系统语言本地化内容、参数排序等通用能力，供各类 Req* 模型继承。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.Gson
import dora.util.GlobalContext
import dora.util.LanguageUtils
import java.lang.reflect.Modifier
import java.util.Locale

/**
 * BaseReq — Data model.
 * BaseReq — 数据模型。
 * Request base class: provides localized content per system language, parameter ordering and similar shared helpers for Req* models.
 * 请求基类：提供按系统语言本地化内容、参数排序等通用能力，供各类 Req* 模型继承。
 * Main members: lang, payload, timestamp, sort, map, clazz.
 * 主要成员：lang、payload、timestamp、sort、map、clazz。
 * Key behavior: Parses or builds JSON payloads.
 * 关键行为：解析或构造 JSON 数据。
 */
abstract class BaseReq {

    /**
     * Returns localized content for each language.
     * 根据不同的语种返回本地化的内容。
     */
    var lang: String = ""

    /**
     * Data carrier.
     * 数据载体。
     */
    var payload: String = ""

    /**
     * Rejects replayed requests with forged signatures captured from traffic, and expired signatures.
     * 防抓包伪造签名重复请求，签名过期，拒绝请求。
     */
    var timestamp: String = ""

    init {
        lang = LanguageUtils.getLangTag(GlobalContext.get()).ifEmpty { Locale.getDefault().language }
        timestamp = (System.currentTimeMillis() / 1000).toString()
    }

    /**
     * Sorts the data, ensures uniqueness and returns the sorted JSON string.
     * 对数据进行排序，保证唯一性，返回排序后的JSON字符串。
     *
     * Notes:
     * 说明：
     * - Parses or builds JSON payloads.
     * - 解析或构造 JSON 数据。
     * @return the resulting string
     * @return 返回string
     */
    fun sort(): String {
        val map = sortedMapOf<String, Any?>()
        var clazz: Class<*>? = this.javaClass
        while (clazz != null && clazz != BaseReq::class.java) {
            clazz.declaredFields
                .filter { field ->
                    !field.isSynthetic &&
                            !Modifier.isStatic(field.modifiers)
                }
                .forEach { field ->
                    field.isAccessible = true
                    map[field.name] = field[this]
                }
            clazz = clazz.superclass
        }
        map["lang"] = lang
        map["payload"] = payload
        map["timestamp"] = timestamp
        return Gson().toJson(map)
    }
}
