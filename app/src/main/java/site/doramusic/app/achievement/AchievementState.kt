package site.doramusic.app.achievement

import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.achievement.vm.CategoryVM
import site.doramusic.app.achievement.vm.LevelVM

/**
 * 成就中心页面状态。单一数据源：页面所有 UI 都由它派生。
 *
 * @param rows         按 key 索引的成就状态行（进度/状态），首次装载后用 patches 增量更新
 * @param highlightKey 路由带过来的 key，用于滚动高亮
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
    /** 当前分类要显示的条目（「全部」不筛选） */
    val visibleItems: List<AchieveItemVM>
        get() = if (currentCategory == AchCat.ALL) items else items.filter { it.category == currentCategory }

    val claimableCount: Int get() = items.count { it.isClaimable }

    companion object {
        fun initial() = AchievementState(
            level = LevelVM.placeholder(),
            tabs = emptyList(),
            currentCategory = AchCat.ALL,
            items = emptyList(),
            loading = true,
        )
    }
}
