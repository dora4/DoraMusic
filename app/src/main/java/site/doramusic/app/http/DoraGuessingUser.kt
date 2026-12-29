/**
 * File: DoraGuessingUser.kt
 * 文件：DoraGuessingUser.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Quiz user profile model with nickname and user id.
 * 职责：竞猜用户资料模型，包含昵称与用户标识。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * DoraGuessingUser — Data model.
 * DoraGuessingUser — 数据模型。
 * Quiz user profile model with nickname and user id.
 * 竞猜用户资料模型，包含昵称与用户标识。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: userId, nickname.
 * 主要成员：userId、nickname。
 */
data class DoraGuessingUser(

    @SerializedName("userId")
    val userId: String = "",

    @SerializedName("nickname")
    val nickname: String? = null
)