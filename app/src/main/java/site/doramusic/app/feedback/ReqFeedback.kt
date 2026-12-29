/**
 * File: ReqFeedback.kt
 * 文件：ReqFeedback.kt
 * Package: site.doramusic.app.feedback
 * 包名：site.doramusic.app.feedback
 * Responsibility: User feedback request model carrying the message body, contact details and device info.
 * 职责：用户反馈请求模型，承载反馈正文、联系方式与设备信息字段。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.feedback

import com.google.gson.Gson
import site.doramusic.app.http.BaseReq

/**
 * ReqFeedback — Core logic / engine.
 * ReqFeedback — 核心逻辑 / 引擎。
 * User feedback request model carrying the message body, contact details and device info.
 * 用户反馈请求模型，承载反馈正文、联系方式与设备信息字段。
 * Main members: productName, feedbackType, feedbackContent, feedbackExtras.
 * 主要成员：productName、feedbackType、feedbackContent、feedbackExtras。
 * Key behavior: Parses or builds JSON payloads.
 * 关键行为：解析或构造 JSON 数据。
 */
data class ReqFeedback(val productName: String,
                       var feedbackType: Int = 0,
                       var feedbackContent: String,
                       var feedbackExtras: String = "") : BaseReq() {


    init {
        feedbackExtras = Gson().toJson(DeviceInfoProvider.collect())
        payload = sort()
    }
}