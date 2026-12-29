/**
 * File: PlayMusicEvent.kt
 * 文件：PlayMusicEvent.kt
 * Package: site.doramusic.app.event
 * 包名：site.doramusic.app.event
 * Responsibility: Playback state and progress refresh event driving playback controls back in sync.
 * 职责：播放状态与进度刷新事件，驱动播放控件同步当前状态。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.event

/**
 * Event to refresh playback state and progress.
 * 刷新播放状态和进度事件。
 *
 * Playback state and progress refresh event driving playback controls back in sync.
 * 播放状态与进度刷新事件，驱动播放控件同步当前状态。
 * Main members: playState, pendingProgress.
 * 主要成员：playState、pendingProgress。
 */
class PlayMusicEvent(val playState: Int, val pendingProgress: Int) {
}