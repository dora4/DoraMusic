/**
 * File: DoraAppInfo.kt
 * 文件：DoraAppInfo.kt
 * Package: site.doramusic.app.upgrade
 * 包名：site.doramusic.app.upgrade
 * Responsibility: Version info model returned by the server, with version name, release notes and download URL.
 * 职责：服务端返回的应用版本信息模型，包含版本号、更新说明与下载地址。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.upgrade

import com.google.gson.annotations.SerializedName

/**
 * DoraAppInfo — Data model.
 * DoraAppInfo — 数据模型。
 * Version info model returned by the server, with version name, release notes and download URL.
 * 服务端返回的应用版本信息模型，包含版本号、更新说明与下载地址。
 * Annotations: @SerializedName, @SerializedNam.
 * 注解：@SerializedName, @SerializedNam。
 * Main members: id, productName, appPlatform, versionCode, versionName, updateLog, downloadUrl, forceUpdate.
 * 主要成员：id、productName、appPlatform、versionCode、versionName、updateLog、downloadUrl、forceUpdate。
 */
data class DoraAppInfo(
    @SerializedName("id")
    val id: Long,
    @SerializedName("productName")
    val productName: String,
    @SerializedName("appPlatform")
    val appPlatform: Int,
    @SerializedName("versionCode")
    val versionCode: Int,
    @SerializedName("versionName")
    val versionName: String,
    @SerializedName("updateLog")
    val updateLog: String,
    @SerializedName("downloadUrl")
    val downloadUrl: String,
    @SerializedName("forceUpdate")
    val forceUpdate: Boolean
)
