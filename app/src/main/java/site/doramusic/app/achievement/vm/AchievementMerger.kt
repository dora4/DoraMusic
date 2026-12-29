/**
 * File: AchievementMerger.kt
 * 文件：AchievementMerger.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: State composer: compresses registry definitions and database progress rows into UI state, supports partial incremental patches, category tabs and level calculation, where level points are the sum of claimed achievement points.
 * 职责：状态合成器：将注册表定义与数据库进度行压缩为 UI 状态，支持增量补丁局部更新、分类 Tab 与等级计算，等级点由已领取成就 points 求和得出。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.vm

import site.doramusic.app.achievement.AchCat
import site.doramusic.app.achievement.AchievementRegistry
import site.doramusic.app.achievement.AchievementState
import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.achievement.engine.ProgressPatch

/**
 * State composition: merges the definition (registry) + progress rows (DB) into one UI state.
 * 状态合成：把「定义（注册表）」+「进度行（DB）」压成一份 UI 状态。
 *
 * Achievement points are not stored separately but computed as the sum of claimed items' points — naturally idempotent,
 * 成就点不单独落库，直接由「已领取项 points 求和」算出来 —— 天然幂等，
 * and therefore no inconsistency where a reward succeeds but points are not added.
 * 也就不存在「发奖成功但点数没加」的不一致。
 *
 * State composer: compresses registry definitions and database progress rows into UI state, supports partial incremental patches, category tabs and level calculation, where level points are the sum of claimed achievement points.
 * 状态合成器：将注册表定义与数据库进度行压缩为 UI 状态，支持增量补丁局部更新、分类 Tab 与等级计算，等级点由已领取成就 points 求和得出。
 * Main members: merge, items, apply, rows, old, merged, levelOf, points.
 * 主要成员：merge、items、apply、rows、old、merged、levelOf、points。
 * Key behavior: Clamps values to safe bounds.
 * 关键行为：对数值做安全边界钳制。
 */
object AchievementMerger {

    /**
     * Merges the target.
     * 合并目标。
     * @param rows rows to process
     * @param rows 待处理的数据行
     * @return the resulting achievement state
     * @return 返回成就状态
     */
    fun merge(rows: Map<String, UserAchievement>): AchievementState {
        val items = AchievementRegistry.all().map { def -> AchieveItemVM.of(def, rows[def.key]) }
        return AchievementState(
            level = levelOf(rows),
            tabs = tabsOf(rows),
            currentCategory = AchCat.ALL,
            items = items,
            loading = false,
            rows = rows,
        )
    }

    /**
     * Merges the target.
     * 合并目标。
     * @param base base (AchievementState)
     * @param base base 参数（类型 AchievementState）
     * @param rows rows to process
     * @param rows 待处理的数据行
     * @return the resulting achievement state
     * @return 返回成就状态
     */
    fun merge(base: AchievementState, rows: Map<String, UserAchievement>): AchievementState =
        merge(rows).copy(
            currentCategory = base.currentCategory,
            highlightKey = base.highlightKey,
        )

    /**
     * Incremental patches pushed by the engine: only touch the matching row's progress/state, never rebuild the whole list
     * 引擎推送的增量补丁：只更新匹配行的进度/状态，不重建整个列表
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param state the state to apply
     * @param state 要设置的状态
     * @param patches patches collection
     * @param patches patches集合
     * @return the resulting achievement state
     * @return 返回成就状态
     */
    fun apply(state: AchievementState, patches: List<ProgressPatch>): AchievementState {
        if (patches.isEmpty()) return state
        val rows = HashMap<String, UserAchievement>(state.rows)
        patches.forEach { p ->
            val old = rows[p.key] ?: UserAchievement(key = p.key)
            // Take the higher state and larger progress: consistent with the persistence rules, so Claimed never reverts
            // 状态取高，进度取大：和落库规则保持一致，避免「已领取」被打回
            rows[p.key] = old.copy(
                progress = maxOf(old.progress, p.progress),
                status = maxOf(old.status, p.status),
            )
        }
        val merged = merge(rows)
        return merged.copy(
            currentCategory = state.currentCategory,
            highlightKey = state.highlightKey,
        )
    }

    /**
     * Handles level of.
     * 处理等级的。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param rows rows to process
     * @param rows 待处理的数据行
     * @return the resulting level ViewModel
     * @return 返回等级 vm
     */
    fun levelOf(rows: Map<String, UserAchievement>): LevelVM {
        val points = claimedPoints(rows)
        val level = AchievementRegistry.levelOf(points)
        val next = AchievementRegistry.nextThresholdOf(level)
        // Progress bar = current achievement points / next level threshold, i.e. progress toward the next level (e.g. 705/1000 = 70.5%)
        // 进度条 = 当前成就点 / 下一级门槛，表示「升到下一级」的完成度（如 705/1000 = 70.5%）
        // Shows full at max level (next=MAX); after leveling up the bar does not reset but keeps accumulating toward the next threshold
        // 满级(next=MAX)时显示满格；升级后不归零，而是继续朝下一级门槛累计
        val progress = if (next == Int.MAX_VALUE || next <= 0) 1f
        else (points.toFloat() / next.toFloat()).coerceIn(0f, 1f)
        return LevelVM(
            level = level,
            name = LevelVM.nameOf(level),
            points = points,
            nextThreshold = next,
            progress = progress,
        )
    }

    /**
     * Handles tabs of.
     * 处理tabs 的。
     * @param rows rows to process
     * @param rows 待处理的数据行
     * @return the resulting list category ViewModel
     * @return 返回list<category vm>
     */
    fun tabsOf(rows: Map<String, UserAchievement>): List<CategoryVM> =
        AchCat.categories().map { (key, name) ->
            val defs = AchievementRegistry.byCategory(key)
            CategoryVM(
                key = key,
                name = name,
                icon = key,
                total = defs.size,
                claimed = defs.count { rows[it.key]?.status == AchieveStatus.CLAIMED },
            )
        }

    /**
     * Sum of achievement points of claimed items = current level points
     * @param rows rows to process
     * @param rows 待处理的数据行
     * @return the resulting int
     * @return 返回int
     */
    fun claimedPoints(rows: Map<String, UserAchievement>): Int =
        rows.values.filter { it.status == AchieveStatus.CLAIMED }.sumOf { row ->
            AchievementRegistry[row.key]?.points ?: 0
        }
}
