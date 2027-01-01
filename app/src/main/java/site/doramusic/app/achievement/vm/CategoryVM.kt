/**
 * File: CategoryVM.kt
 * 文件：CategoryVM.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: Category tab display model: progress is claimed/total and a small Completed badge appears when full.
 * 职责：分类 Tab 展示模型：进度为已领取数/总数，满额时显示「已完成」小徽标。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.vm

/**
 * Category tab: progress = claimed / total; shows a "Completed" badge when full
 * Category tab display model: progress is claimed/total and a small Completed badge appears when full.
 * 分类 Tab 展示模型：进度为已领取数/总数，满额时显示「已完成」小徽标。
 * Main members: key, name, icon, total, claimed, showDoneBadge, progress, countText.
 * 主要成员：key、name、icon、total、claimed、showDoneBadge、progress、countText。
 */
data class CategoryVM(
    val key: String,
    val name: String,
    val icon: String? = null,
    val total: Int = 0,
    val claimed: Int = 0,
) {
    /**
     * show done badge: initialized to total > 0 && claimed >= total; type Boolean get().
     * 显示 done badge：初始值为 total > 0 && claimed >= total；类型为 Boolean get()。
     */
    val showDoneBadge: Boolean get() = total > 0 && claimed >= total

    /**
     * progress: used by toFloat; type Float get().
     * 进度：被 toFloat 使用；类型为 Float get()。
     */
    val progress: Float get() = if (total > 0) claimed.toFloat() / total else 0f

    /**
     * count text: initialized to "$claimed/$total"; type String get().
     * 数量文本：初始值为 "$claimed/$total"；类型为 String get()。
     */
    val countText: String get() = "$claimed/$total"
}
