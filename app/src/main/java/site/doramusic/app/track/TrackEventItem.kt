/**
 * File: TrackEventItem.kt
 * 文件：TrackEventItem.kt
 * Package: site.doramusic.app.track
 * 包名：site.doramusic.app.track
 * Responsibility: Single analytics event item model describing the event name and attached parameters.
 * 职责：单条埋点事件项模型，描述事件名与附属参数。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.track

/**
 * TrackEventItem — Data model.
 * TrackEventItem — 数据模型。
 * Single analytics event item model describing the event name and attached parameters.
 * 单条埋点事件项模型，描述事件名与附属参数。
 * Main members: eventName, eventTime, extraData.
 * 主要成员：eventName、eventTime、extraData。
 */
data class TrackEventItem(
    val eventName: String? = null,
    val eventTime: Long? = null,
    val extraData: Map<String, Any?>? = null
)