/**
 * File: AchieveItemVM.kt
 * 文件：AchieveItemVM.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: UI display model for a single achievement: converts state, progress, rarity and reward into fields the View can bind directly and defines the three card visual states.
 * 职责：单条成就的 UI 展示模型：把状态、进度、品质、奖励等转换为 View 可直接绑定的字段，并定义三种卡片视觉态。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.vm

import dora.util.GlobalContext
import site.doramusic.app.R
import site.doramusic.app.achievement.AchievementDef
import site.doramusic.app.achievement.Rarity
import site.doramusic.app.achievement.data.UserAchievement

/**
 * Three card visual states, mapping one-to-one to [AchieveStatus]
 * 卡片三种视觉状态，与 [AchieveStatus] 一一对应
 * UI display model for a single achievement: converts state, progress, rarity and reward into fields the View can bind directly and defines the three card visual states.
 * 单条成就的 UI 展示模型：把状态、进度、品质、奖励等转换为 View 可直接绑定的字段，并定义三种卡片视觉态。
 */
enum class CardStyle {
    NORMAL,     // in progress: shows the progress bar
    READY,      // claimable: primary-color stroke + Claim button
    CLAIMED,    // claimed: dimmed + Claimed label
}

/**
 * Display model for a single achievement. All fields bind directly to the UI, with no business logic in the View.
 * 单条成就的展示模型。所有字段都是 UI 直接能绑的形态，不在 View 里做业务判断。
 *
 * UI display model for a single achievement: converts state, progress, rarity and reward into fields the View can bind directly and defines the three card visual states.
 * 单条成就的 UI 展示模型：把状态、进度、品质、奖励等转换为 View 可直接绑定的字段，并定义三种卡片视觉态。
 * Main members: key, category, name, desc, icon, rarity, reward, points.
 * 主要成员：key、category、name、desc、icon、rarity、reward、points。
 * Key behavior: Clamps values to safe bounds.
 * 关键行为：对数值做安全边界钳制。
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
    val hot: Boolean = false,          // <- new: maps to "hot" in JSON, drives the HOT badge
    val modeTag: String? = null,       // <- new: creator dual-track label (🎧 full listen / ⏭ not finished)
) {
    /**
     * card style: initialized to when (status); type CardStyle get().
     * 卡片 style：初始值为 when (status)；类型为 CardStyle get()。
     */
    val cardStyle: CardStyle
        get() = when (status) {
            AchieveStatus.CLAIMABLE -> CardStyle.READY
            AchieveStatus.CLAIMED -> CardStyle.CLAIMED
            else -> CardStyle.NORMAL
        }

    /**
     * progress ratio: type Float get().
     * 进度 ratio：类型为 Float get()。
     */
    val progressRatio: Float
        get() = if (target <= 0L) 0f else (progress.toFloat() / target).coerceIn(0f, 1f)

    /**
     * progress text: type String get().
     * 进度文本：类型为 String get()。
     */
    val progressText: String
        get() {
            val unit = unitLabel.ifEmpty { GlobalContext.get().getString(R.string.ach_unit_time) }
            return GlobalContext.get().getString(R.string.ach_progress_format, progress, target, unit)
        }

    /**
     * is ongoing: initialized to status == AchieveStatus.ONGOING; type Boolean get().
     * 判断 ongoing：初始值为 status == AchieveStatus.ONGOING；类型为 Boolean get()。
     */
    val isOngoing: Boolean get() = status == AchieveStatus.ONGOING
    /**
     * is claimable: initialized to status == AchieveStatus.CLAIMABLE; type Boolean get().
     * 判断可领取：初始值为 status == AchieveStatus.CLAIMABLE；类型为 Boolean get()。
     */
    val isClaimable: Boolean get() = status == AchieveStatus.CLAIMABLE
    /**
     * is claimed: initialized to status == AchieveStatus.CLAIMED; type Boolean get().
     * 判断已领取：初始值为 status == AchieveStatus.CLAIMED；类型为 Boolean get()。
     */
    val isClaimed: Boolean get() = status == AchieveStatus.CLAIMED

    /**
     * Companion object — Data model.
     * 伴生对象 — 数据模型。
     * UI display model for a single achievement: converts state, progress, rarity and reward into fields the View can bind directly and defines the three card visual states.
     * 单条成就的 UI 展示模型：把状态、进度、品质、奖励等转换为 View 可直接绑定的字段，并定义三种卡片视觉态。
     * Main members: of.
     * 主要成员：of。
     * Key behavior: Clamps values to safe bounds.
     * 关键行为：对数值做安全边界钳制。
     */
    companion object {
        /**
         * Handles of.
         * 处理的。
         * Notes:
         * 说明：
         * - Clamps values to safe bounds.
         * - 对数值做安全边界钳制。
         * @param def def (AchievementDef)
         * @param def def 参数（类型 AchievementDef）
         * @param ua parameter of type UserAchievement?
         * @param ua 类型为 UserAchievement? 的参数
         * @param highlighted highlighted (Boolean)
         * @param highlighted highlighted 参数（类型 Boolean）
         * @return the resulting achieve item ViewModel
         * @return 返回achieve 条目 vm
         */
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