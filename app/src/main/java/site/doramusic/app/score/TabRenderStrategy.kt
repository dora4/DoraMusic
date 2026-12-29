/**
 * File: TabRenderStrategy.kt
 * 文件：TabRenderStrategy.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Tab rendering strategy interface: abstracts tab initialization, configuration changes and release so different implementations can be swapped in.
 * 职责：Tab 渲染策略接口：抽象初始化 Tab、配置变更与释放，供不同 Tab 实现替换。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import site.doramusic.app.databinding.ActivityPlayerBgSelectBinding

/**
 * TabRenderStrategy — Core logic / engine.
 * TabRenderStrategy — 核心逻辑 / 引擎。
 * Tab rendering strategy interface: abstracts tab initialization, configuration changes and release so different implementations can be swapped in.
 * Tab 渲染策略接口：抽象初始化 Tab、配置变更与释放，供不同 Tab 实现替换。
 * Main members: initTab, onConfigurationChanged, release.
 * 主要成员：initTab、onConfigurationChanged、release。
 */
interface TabRenderStrategy {

    /**
     * Initializes tab.
     * 初始化标签。
     * @param binding binding (ActivityPlayerBgSelectBinding)
     * @param binding 绑定（ActivityPlayerBgSelectBinding）
     * @param titles titles collection
     * @param titles titles集合
     * @param fragments fragments collection
     * @param fragments fragments集合
     */
    fun initTab(
        binding: ActivityPlayerBgSelectBinding,
        titles: List<String>,
        fragments: List<BackgroundListFragment>
    )

    /**
     * Callback for configuration changed.
     * configuration 变化的回调。
     */
    fun onConfigurationChanged()
    
    /**
     * Releases held resources.
     * 释放占用的资源。
     */
    fun release()
}
