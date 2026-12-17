package site.doramusic.app.achievement.event

/**
 * 一条解锁提示。字段与设计稿浮条/队列弹窗一一对应。
 * [rarity] 用 Rarity.value（"bronze"/"silver"/...），UI 侧再转枚举。
 * [count] > 1 表示探索聚合卡（「探索发现 +N 项」）。
 */
data class AchieveToast(
    val key: String,
    val name: String,
    val desc: String,
    val category: String,
    val rarity: String,
    val reward: Int,
    val points: Int,
    val icon: String = "",
    val count: Int = 1,
    val unlockedAtMs: Long = System.currentTimeMillis(),
)
