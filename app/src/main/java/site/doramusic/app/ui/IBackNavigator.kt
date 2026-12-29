/**
 * File: IBackNavigator.kt
 * 文件：IBackNavigator.kt
 * Package: site.doramusic.app.ui
 * 包名：site.doramusic.app.ui
 * Responsibility: UI back navigation interface: registers and unregisters back listeners and centralizes the main screen back-key logic.
 * 职责：界面返回导航接口：支持注册与注销返回监听器，统一处理主界面返回键逻辑。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui

/**
 * UI result callback interface.
 * 界面返回接口。
 *
 * UI back navigation interface: registers and unregisters back listeners and centralizes the main screen back-key logic.
 * 界面返回导航接口：支持注册与注销返回监听器，统一处理主界面返回键逻辑。
 * Main members: registerBackListener, unregisterBackListener.
 * 主要成员：registerBackListener、unregisterBackListener。
 */
interface IBackNavigator {

    /**
     * Listener registered with the UI.
     * 注册界面返回的监听器。
     *
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun registerBackListener(listener: OnBackListener)

    /**
     * Unregister the listener returned by the UI.
     * 取消注册界面返回的监听器。
     *
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun unregisterBackListener(listener: OnBackListener)
}