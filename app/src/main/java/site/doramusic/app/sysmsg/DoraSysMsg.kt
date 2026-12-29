/**
 * File: DoraSysMsg.kt
 * 文件：DoraSysMsg.kt
 * Package: site.doramusic.app.sysmsg
 * 包名：site.doramusic.app.sysmsg
 * Responsibility: System announcement message model carrying title, content and timestamp.
 * 职责：系统公告消息数据模型，承载公告标题、内容与时间等字段。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sysmsg

import com.google.gson.annotations.SerializedName

/**
 * System message.
 * 系统消息。
 *
 * System announcement message model carrying title, content and timestamp.
 * 系统公告消息数据模型，承载公告标题、内容与时间等字段。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: id, productName, title, content, visible.
 * 主要成员：id、productName、title、content、visible。
 */
data class DoraSysMsg(

    @SerializedName("id")
    val id: Long,

    @SerializedName("productName")
    val productName: String,

    @SerializedName("title")
    val title: String,

    @SerializedName("content")
    val content: String,

    @SerializedName("visible")
    val visible: Int
)