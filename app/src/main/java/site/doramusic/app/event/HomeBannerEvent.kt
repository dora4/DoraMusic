/**
 * File: HomeBannerEvent.kt
 * 文件：HomeBannerEvent.kt
 * Package: site.doramusic.app.event
 * 包名：site.doramusic.app.event
 * Responsibility: Home banner show/hide event controlling banner visibility.
 * 职责：首页横幅显示/隐藏事件，控制首页 Banner 的可见性。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.event

/**
 * Show or hide the home banner.
 * 显示和隐藏首页banner。
 *
 * Home banner show/hide event controlling banner visibility.
 * 首页横幅显示/隐藏事件，控制首页 Banner 的可见性。
 * Main members: isHidden.
 * 主要成员：isHidden。
 */
class HomeBannerEvent(val isHidden: Boolean) {
}