/**
 * File: DoraConfig.kt
 * 文件：DoraConfig.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Server-driven dynamic configuration model controlling feature switches and display parameters.
 * 职责：服务端下发的动态配置模型，控制功能开关与展示参数。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * DoraConfig — Data model.
 * DoraConfig — 数据模型。
 * Server-driven dynamic configuration model controlling feature switches and display parameters.
 * 服务端下发的动态配置模型，控制功能开关与展示参数。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: id, productName, configName, configValue, configDesc, visible.
 * 主要成员：id、productName、configName、configValue、configDesc、visible。
 */
data class DoraConfig(
    @SerializedName("id")
    val id: Long,

    @SerializedName("productName")
    val productName: String,

    @SerializedName("configName")
    val configName: String,

    @SerializedName("configValue")
    val configValue: String,

    @SerializedName("configDesc")
    val configDesc: String,

    @SerializedName("visible")
    val visible: Int
)
