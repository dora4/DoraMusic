/**
 * File: DeleteResponseEvent.kt
 * 文件：DeleteResponseEvent.kt
 * Package: site.doramusic.app.event
 * 包名：site.doramusic.app.event
 * Responsibility: Server response event for delete operations, notifying the UI of the result.
 * 职责：删除操作服务端响应事件，用于通知 UI 更新删除结果。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.event

import site.doramusic.app.model.IPFSMusic

/**
 * DeleteResponseEvent — Event definition.
 * DeleteResponseEvent — 事件定义。
 * Server response event for delete operations, notifying the UI of the result.
 * 删除操作服务端响应事件，用于通知 UI 更新删除结果。
 * Main members: isDelete, music.
 * 主要成员：isDelete、music。
 */
class DeleteResponseEvent(var isDelete: Boolean, var music: IPFSMusic) {
}
