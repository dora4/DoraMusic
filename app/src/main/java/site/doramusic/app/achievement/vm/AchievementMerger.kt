package site.doramusic.app.achievement.vm

import site.doramusic.app.achievement.AchCat
import site.doramusic.app.achievement.AchievementRegistry
import site.doramusic.app.achievement.AchievementState
import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.achievement.engine.ProgressPatch

/**
 * 状态合成：把「定义（注册表）」+「进度行（DB）」压成一份 UI 状态。
 *
 * 成就点不单独落库，直接由「已领取项 points 求和」算出来 —— 天然幂等，
 * 也就不存在「发奖成功但点数没加」的不一致。
 */
object AchievementMerger {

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

    fun merge(base: AchievementState, rows: Map<String, UserAchievement>): AchievementState =
        merge(rows).copy(
            currentCategory = base.currentCategory,
            highlightKey = base.highlightKey,
        )

    /** 引擎推来的增量补丁：只动对应行的进度/状态，不重建整个列表 */
    fun apply(state: AchievementState, patches: List<ProgressPatch>): AchievementState {
        if (patches.isEmpty()) return state
        val rows = HashMap<String, UserAchievement>(state.rows)
        patches.forEach { p ->
            val old = rows[p.key] ?: UserAchievement(key = p.key)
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

    fun levelOf(rows: Map<String, UserAchievement>): LevelVM {
        val points = claimedPoints(rows)
        val level = AchievementRegistry.levelOf(points)
        val next = AchievementRegistry.nextThresholdOf(level)
        // 进度条 = 当前成就点 / 下一级门槛，表示「升到下一级」的完成度（如 705/1000 = 70.5%）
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

    /** 已领取成就的成就点合计 = 当前等级点 */
    fun claimedPoints(rows: Map<String, UserAchievement>): Int =
        rows.values.filter { it.status == AchieveStatus.CLAIMED }.sumOf { row ->
            AchievementRegistry[row.key]?.points ?: 0
        }
}
