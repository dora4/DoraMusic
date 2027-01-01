/**
 * File: UIFactory.kt
 * 文件：UIFactory.kt
 * Package: site.doramusic.app.ui
 * 包名：site.doramusic.app.ui
 * Responsibility: View factory: obtains the playlist view for a given source and computes the status bar height.
 * 职责：视图创建工厂：根据来源获取播放列表视图并计算状态栏高度。
 * Role: Utility helpers
 * 角色：工具类
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui

import android.view.LayoutInflater
import android.view.View
import dora.db.table.OrmTable
import dora.util.StatusBarUtils
import site.doramusic.app.ui.layout.IPlayerLyricDrawer

/**
 * UIFactory — Utility helpers.
 * UIFactory — 工具类。
 * View factory: obtains the playlist view for a given source and computes the status bar height.
 * 视图创建工厂：根据来源获取播放列表视图并计算状态栏高度。
 * Main members: drawer, manager, inflater, getView, getStatusBarHeight.
 * 主要成员：drawer、manager、inflater、getView、getStatusBarHeight。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
abstract class UIFactory(protected var drawer: IPlayerLyricDrawer,
                         protected var manager: UIManager) : ViewInflater {

    /**
     * inflater: initialized to manager.inflater; type LayoutInflater.
     * inflater：初始值为 manager.inflater；类型为 LayoutInflater。
     */
    protected val inflater: LayoutInflater = manager.inflater

    /**
     * Returns view.
     * 返回视图。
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
    override fun getView(from: Int, table: OrmTable?): View {
        throw UnsupportedOperationException("请在子类实现它")
    }

    /**
     * Releases the resources held by this page.
     * 释放该页面持有的资源。
     * Subclasses that register Rx subscriptions, handlers or coroutine scopes must override this method.
     * 注册了 Rx 订阅、Handler 或协程作用域的子类必须重写此方法。
     * The call is idempotent: it is safe to invoke more than once.
     * 该调用是幂等的：多次调用是安全的。
     * @return the resulting fun
     * @return 返回函数
     */
    open fun dispose() {
    }

    /**
     * Returns status bar height.
     * 返回状态栏 height。
     * @return the resulting int
     * @return 返回int
     */
    protected fun getStatusBarHeight() : Int {
        return StatusBarUtils.getStatusBarHeight()
    }
}
