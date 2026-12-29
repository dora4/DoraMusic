/**
 * File: ViewInflater.kt
 * 文件：ViewInflater.kt
 * Package: site.doramusic.app.ui
 * 包名：site.doramusic.app.ui
 * Responsibility: Factory implementation that loads the playlist view per source, reused by UIFactory and pages.
 * 职责：区分来源加载播放列表视图的工厂实现，供 UIFactory 与页面复用。
 * Role: Utility helpers
 * 角色：工具类
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui

import android.view.View
import dora.db.table.OrmTable
import site.doramusic.app.conf.AppConfig

/**
 * View loader.
 * 视图加载器。
 *
 * Factory implementation that loads the playlist view per source, reused by UIFactory and pages.
 * 区分来源加载播放列表视图的工厂实现，供 UIFactory 与页面复用。
 * Main members: getView.
 * 主要成员：getView。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
interface ViewInflater {

    /**
     * Distinguishes the source when obtaining the playlist view.
     * 区分来源，获取播放列表的视图。
     *
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param from from (Int)
     * @param from 从（Int）
     * @param table table (OrmTable?)
     * @param table 表（OrmTable?）
     * @return the resulting view
     * @return 返回视图
     */
    fun getView(from: Int = AppConfig.ROUTE_START_FROM_LOCAL, table: OrmTable? = null): View
}