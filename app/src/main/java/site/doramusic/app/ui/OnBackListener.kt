/**
 * File: OnBackListener.kt
 * 文件：OnBackListener.kt
 * Package: site.doramusic.app.ui
 * 包名：site.doramusic.app.ui
 * Responsibility: Listener interface for going back to the previous page from the main screen, defining the onBack callback.
 * 职责：主界面返回上一页监听器接口，定义 onBack 回调。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui

/**
 * Listener for going back to the previous page from the main screen.
 * 在主界面中，返回上一页的监听器。
 *
 * Listener interface for going back to the previous page from the main screen, defining the onBack callback.
 * 主界面返回上一页监听器接口，定义 onBack 回调。
 * Main members: onBack.
 * 主要成员：onBack。
 */
interface OnBackListener {

    /**
     * Go back to the previous page.
     * 返回上一页。
     */
    fun onBack()
}