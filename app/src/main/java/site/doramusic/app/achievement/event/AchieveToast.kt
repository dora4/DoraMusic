/**
 * File: AchieveToast.kt
 * 文件：AchieveToast.kt
 * Package: site.doramusic.app.achievement.event
 * 包名：site.doramusic.app.achievement.event
 * Responsibility: Data model for a single achievement unlock prompt whose fields map one-to-one to the design's banner and queue dialog, with rarity expressed as Rarity.value.
 * 职责：一条成就解锁提示的数据模型，字段与设计稿浮条/队列弹窗一一对应，品质以 Rarity.value 字符串表示。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.event

/**
 * One unlock prompt. Fields map one-to-one to the floating banner / queue dialog in the design.
 * 一条解锁提示。字段与设计稿浮条/队列弹窗一一对应。
 * [rarity] uses Rarity.value ("bronze"/"silver"/...), the UI converts it to an enum.
 * [rarity] 用 Rarity.value（"bronze"/"silver"/...），UI 侧再转枚举。
 * [count] is a retained field (default 1); exploration achievements are no longer aggregated, each one is queued separately for paging.
 * [count] 保留字段（默认 1），探索成就现不再聚合，每条均独立入队翻页。
 *
 * Data model for a single achievement unlock prompt whose fields map one-to-one to the design's banner and queue dialog, with rarity expressed as Rarity.value.
 * 一条成就解锁提示的数据模型，字段与设计稿浮条/队列弹窗一一对应，品质以 Rarity.value 字符串表示。
 * Main members: key, name, desc, category, rarity, reward, points, icon.
 * 主要成员：key、name、desc、category、rarity、reward、points、icon。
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
