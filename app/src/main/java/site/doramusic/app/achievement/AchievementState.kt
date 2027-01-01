/**
 * File: AchievementState.kt
 * 文件：AchievementState.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Single source of truth state model for the achievement center page: achievement rows indexed by key, level info and category progress, plus derived properties for the entries visible in the current category.
 * 职责：成就中心页面单一数据源状态模型：包含按 key 索引的成就状态行、等级信息与分类进度，并提供当前分类可见条目的派生属性。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.achievement.vm.CategoryVM
import site.doramusic.app.achievement.vm.LevelVM

/**
 * Achievement center page state. Single source of truth: all UI derives from it.
 * 成就中心页面状态。单一数据源：页面所有 UI 都由它派生。
 *
 * @param rows         achievement state rows indexed by key (progress/state), updated incrementally with patches after the first load
 * @param rows         按 key 索引的成就状态行（进度/状态），首次装载后用 patches 增量更新
 * @param highlightKey key passed in via the route, used for scroll highlighting
 * @param highlightKey 路由带过来的 key，用于滚动高亮
 *
 * Single source of truth state model for the achievement center page: achievement rows indexed by key, level info and category progress, plus derived properties for the entries visible in the current category.
 * 成就中心页面单一数据源状态模型：包含按 key 索引的成就状态行、等级信息与分类进度，并提供当前分类可见条目的派生属性。
 * Main members: level, tabs, currentCategory, items, loading, rows, highlightKey, visibleItems.
 * 主要成员：level、tabs、currentCategory、items、loading、rows、highlightKey、visibleItems。
 */
data class AchievementState(
    val level: LevelVM,
    val tabs: List<CategoryVM>,
    val currentCategory: String,
    val items: List<AchieveItemVM>,
    val loading: Boolean = false,
    val rows: Map<String, UserAchievement> = emptyMap(),
    val highlightKey: String? = null,
) {

    /** Entries to show in the current category ("All" applies no filter) */
    /** 当前分类要显示的条目（「全部」不筛选） */
    val visibleItems: List<AchieveItemVM>
        get() = if (currentCategory == AchCat.ALL) items else items.filter { it.category == currentCategory }

    /**
     * claimable count: initialized to items.count; type Int get().
     * 可领取数量：初始值为 items.count；类型为 Int get()。
     */
    val claimableCount: Int get() = items.count { it.isClaimable }

    /**
     * Companion object — Data model.
     * 伴生对象 — 数据模型。
     * Single source of truth state model for the achievement center page: achievement rows indexed by key, level info and category progress, plus derived properties for the entries visible in the current category.
     * 成就中心页面单一数据源状态模型：包含按 key 索引的成就状态行、等级信息与分类进度，并提供当前分类可见条目的派生属性。
     * Main members: initial.
     * 主要成员：initial。
     */
    companion object {

        /**
         * Handles initial.
         * 处理initial。
         */
        fun initial() = AchievementState(
            level = LevelVM.placeholder(),
            tabs = emptyList(),
            currentCategory = AchCat.ALL,
            items = emptyList(),
            loading = true,
        )
    }
}
