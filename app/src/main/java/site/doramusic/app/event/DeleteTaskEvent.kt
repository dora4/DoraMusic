/**
 * File: DeleteTaskEvent.kt
 * 文件：DeleteTaskEvent.kt
 * Package: site.doramusic.app.event
 * 包名：site.doramusic.app.event
 * Responsibility: Download task deletion event, telling the download service and UI to remove the task.
 * 职责：下载任务删除事件，通知下载服务与界面移除对应任务。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.event

import site.doramusic.app.model.IPFSMusic

/**
 * DeleteTaskEvent — Event definition.
 * DeleteTaskEvent — 事件定义。
 * Download task deletion event, telling the download service and UI to remove the task.
 * 下载任务删除事件，通知下载服务与界面移除对应任务。
 * Main members: music.
 * 主要成员：music。
 */
class DeleteTaskEvent(var music: IPFSMusic) {
}
