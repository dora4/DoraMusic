/**
 * File: AchievementSkeleton.kt
 * 文件：AchievementSkeleton.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: Definition to UI skeleton conversion: the first frame lays out all entries at zero progress to keep the list structure stable, and real progress arrives later through incremental patches.
 * 职责：定义到 UI 骨架的转换：首帧先铺出全量零进度骨架以保持列表结构稳定，真实进度随后由增量补丁刷新。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.vm

import site.doramusic.app.achievement.AchievementDef

/**
 * Definition -> UI skeleton: progress 0, state in progress.
 * 定义 → UI 骨架：进度 0、状态进行中。
 * The first frame lays out a 47-entry skeleton (stable list structure); real progress is filled by `AchievementMerger.merge`.
 * 首帧先把 47 条骨架铺出来（列表结构稳定），真实进度由 `AchievementMerger.merge` 回填。
 *
 * @return the resulting achieve item ViewModel
 * @return 返回achieve 条目 vm
 */
internal fun AchievementDef.toSkeletonVM(): AchieveItemVM = AchieveItemVM(
    key = key,
    category = cat,
    name = name,
    desc = desc,
    icon = icon,
    rarity = rarity,
    reward = reward,
    points = points,
    target = target,
    progress = 0,
    status = AchieveStatus.ONGOING,
    unitLabel = unitLabel,
)
