package site.doramusic.app.achievement.vm

import dora.util.GlobalContext
import site.doramusic.app.R
import site.doramusic.app.achievement.AchievementDef
import site.doramusic.app.achievement.Rarity
import site.doramusic.app.achievement.data.UserAchievement

/** 卡片三种视觉态，和 [AchieveStatus] 一一对应 */
enum class CardStyle {
    NORMAL,     // 进行中：显示进度条
    READY,      // 可领取：主色描边 + 「领取」按钮
    CLAIMED,    // 已领取：压暗 + 「已领取」标签
}

/**
 * 单条成就的展示模型。所有字段都是 UI 直接能绑的形态，不在 View 里做业务判断。
 */
data class AchieveItemVM(
    val key: String,
    val category: String,
    val name: String,
    val desc: String,
    val icon: String,
    val rarity: Rarity,
    val reward: Int,
    val points: Int,
    val target: Long,
    val progress: Int,
    val status: Int,
    val unitLabel: String = "",
    val highlighted: Boolean = false,
    val hot: Boolean = false,          // ← 新增：对应 JSON "hot"，驱动 HOT 角标
    val modeTag: String? = null,       // ← 新增：达人双线标签（🎧完整听完 / ⏭未听完）
) {
    val cardStyle: CardStyle
        get() = when (status) {
            AchieveStatus.CLAIMABLE -> CardStyle.READY
            AchieveStatus.CLAIMED -> CardStyle.CLAIMED
            else -> CardStyle.NORMAL
        }

    val progressRatio: Float
        get() = if (target <= 0L) 0f else (progress.toFloat() / target).coerceIn(0f, 1f)

    val progressText: String
        get() {
            val unit = unitLabel.ifEmpty { GlobalContext.get().getString(R.string.ach_unit_time) }
            return GlobalContext.get().getString(R.string.ach_progress_format, progress, target, unit)
        }

    val isOngoing: Boolean get() = status == AchieveStatus.ONGOING
    val isClaimable: Boolean get() = status == AchieveStatus.CLAIMABLE
    val isClaimed: Boolean get() = status == AchieveStatus.CLAIMED

    companion object {
        fun of(def: AchievementDef, ua: UserAchievement?, highlighted: Boolean = false): AchieveItemVM =
            AchieveItemVM(
                key = def.key,
                category = def.cat,
                name = def.name,
                desc = def.desc,
                icon = def.icon,
                rarity = def.rarity,
                reward = def.reward,
                points = def.points,
                target = def.target,
                progress = (ua?.progress ?: 0).coerceIn(0, def.target.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
                status = ua?.status ?: AchieveStatus.ONGOING,
                unitLabel = def.unitLabel,
                highlighted = highlighted,
                hot = def.hot,)
    }
}