/**
 * File: GuestSession.kt
 * 文件：GuestSession.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Guest session model: stores the guest token and expiry so features like quizzes work without registration.
 * 职责：游客会话模型：保存游客令牌与有效期，供竞猜等无需注册的功能免登录访问。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * GuestSession — Data model.
 * GuestSession — 数据模型。
 * Guest session model: stores the guest token and expiry so features like quizzes work without registration.
 * 游客会话模型：保存游客令牌与有效期，供竞猜等无需注册的功能免登录访问。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: token, userId.
 * 主要成员：token、userId。
 */
data class GuestSession(

    @SerializedName("token")
    val token: String,

    @SerializedName("userId")
    val userId: String
)