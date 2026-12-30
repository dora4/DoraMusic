/**
 * File: ReqTrackEvent.kt
 * 文件：ReqTrackEvent.kt
 * Package: site.doramusic.app.track
 * 包名：site.doramusic.app.track
 * Responsibility: Analytics report request model wrapping event code, timestamp and the parameter map.
 * 职责：埋点上报请求模型：封装事件码、时间戳与参数字典。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.track

import site.doramusic.app.http.BaseReq

/**
 * ReqTrackEvent — Event definition.
 * ReqTrackEvent — 事件定义。
 * Analytics report request model wrapping event code, timestamp and the parameter map.
 * 埋点上报请求模型：封装事件码、时间戳与参数字典。
 * Main members: productName, deviceId, events.
 * 主要成员：productName、deviceId、events。
 */
data class ReqTrackEvent(

    val productName: String,
    val deviceId: String,
    val events: List<TrackEventItem>) : BaseReq() {

    init {
        payload = sort()
    }
}