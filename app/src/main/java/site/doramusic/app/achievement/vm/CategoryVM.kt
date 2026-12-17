package site.doramusic.app.achievement.vm

/** 分类 Tab：进度 = 已领取 / 总数；满额显示「已完成」小徽标 */
data class CategoryVM(
    val key: String,
    val name: String,
    val icon: String? = null,
    val total: Int = 0,
    val claimed: Int = 0,
) {
    val showDoneBadge: Boolean get() = total > 0 && claimed >= total
    val progress: Float get() = if (total > 0) claimed.toFloat() / total else 0f
    val countText: String get() = "$claimed/$total"
}
