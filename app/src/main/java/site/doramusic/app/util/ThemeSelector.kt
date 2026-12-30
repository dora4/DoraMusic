/**
 * File: ThemeSelector.kt
 * 文件：ThemeSelector.kt
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: Theme color helper: computes view theme colors from the current skin and dark mode and applies them to target views.
 * 职责：主题色选择工具：按当前皮肤与深色模式计算视图主题色并应用到目标 View。
 * Role: Theme / styling
 * 角色：主题与样式
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util

import android.content.Context
import android.view.View
import dora.skin.SkinManager
import site.doramusic.app.conf.AppConfig.Companion.COLOR_THEME

/**
 * ThemeSelector — Theme / styling.
 * ThemeSelector — 主题与样式。
 * Theme color helper: computes view theme colors from the current skin and dark mode and applies them to target views.
 * 主题色选择工具：按当前皮肤与深色模式计算视图主题色并应用到目标 View。
 * Main members: applyViewTheme, getThemeColor, prefsManager, curSkinSuffix.
 * 主要成员：applyViewTheme、getThemeColor、prefsManager、curSkinSuffix。
 * Key behavior: Reads or writes persisted preferences.
 * 关键行为：读写本地持久化偏好设置。
 */
object ThemeSelector {

    /**
     * Applies view theme.
     * 应用视图主题。
     * @param view the target View
     * @param view 目标视图
     */
    fun applyViewThemeStyle(view: View) {
        view.setBackgroundColor(getThemeColor(view.context))
    }

    /**
     * Returns theme color.
     * 返回主题颜色。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting int
     * @return 返回int
     */
    fun getThemeColor(context: Context) : Int {
        val prefsManager = PrefsManager(context)
        val curSkinSuffix = SkinManager.getCurSkinSuffix()
        return if (curSkinSuffix == "custom") {
            prefsManager.getSkinColor()
        } else {
            SkinManager.getLoader().getColor(COLOR_THEME)
        }
    }
}