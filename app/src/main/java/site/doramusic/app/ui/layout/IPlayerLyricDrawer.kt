/**
 * File: IPlayerLyricDrawer.kt
 * 文件：IPlayerLyricDrawer.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Open/close capability interface for the player/lyrics drawer, used for swiping the player up.
 * 职责：播放控制与歌词抽屉的开合能力接口，用于上滑展开播放器。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.layout

/**
 * Provides the ability to open a swipeable playback control and lyrics screen.
 * 提供一种可以打开可滑动的播放控制与歌词界面的能力。
 *
 * Open/close capability interface for the player/lyrics drawer, used for swiping the player up.
 * 播放控制与歌词抽屉的开合能力接口，用于上滑展开播放器。
 * Main members: showDrawer, hideDrawer.
 * 主要成员：showDrawer、hideDrawer。
 */
interface IPlayerLyricDrawer {

    /**
     * Open the bottom drawer.
     * 打开底部抽屉界面。
     */
    fun showDrawer()

    /**
     * Close the bottom drawer.
     * 关闭底部抽屉界面。
     */
    fun hideDrawer()
}