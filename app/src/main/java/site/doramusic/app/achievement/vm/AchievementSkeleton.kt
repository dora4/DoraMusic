package site.doramusic.app.achievement.vm

import site.doramusic.app.achievement.AchievementDef

/**
 * 定义 → UI 骨架：进度 0、状态进行中。
 * 首帧先把 47 条骨架铺出来（列表结构稳定），真实进度由 `AchievementMerger.merge` 回填。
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
