/**
 * File: IMenuDrawer.kt
 * 文件：IMenuDrawer.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Side drawer open/close capability interface, decoupling the main screen from child views.
 * 职责：侧边栏开合能力接口，供主界面与子视图解耦调用。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.layout

/**
 * IMenuDrawer — Core logic / engine.
 * IMenuDrawer — 核心逻辑 / 引擎。
 * Side drawer open/close capability interface, decoupling the main screen from child views.
 * 侧边栏开合能力接口，供主界面与子视图解耦调用。
 * Main members: openDrawer, closeDrawer.
 * 主要成员：openDrawer、closeDrawer。
 */
interface IMenuDrawer {

    /**
     * Open the sidebar.
     * 打开侧边栏。
     */
    fun openDrawer()

    /**
     * Close the sidebar.
     * 关闭侧边栏。
     */
    fun closeDrawer()
}