/**
 * File: AchieveStatus.kt
 * 文件：AchieveStatus.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: Achievement state constants (in progress / claimable / claimed) shared by the engine and UI instead of scattered magic numbers.
 * 职责：成就状态常量（进行中/可领取/已领取），供引擎与 UI 共用，避免散落的魔法数字。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.vm

/**
 * Achievement state constants shared by UI and engine, avoiding scattered 0/1/2 literals
 * 界面与引擎共用的成就状态常量，避免散落的 0/1/2 字面量
 * Achievement state constants (in progress / claimable / claimed) shared by the engine and UI instead of scattered magic numbers.
 * 成就状态常量（进行中/可领取/已领取），供引擎与 UI 共用，避免散落的魔法数字。
 * Main members: ONGOING, CLAIMABLE, CLAIMED.
 * 主要成员：ONGOING、CLAIMABLE、CLAIMED。
 */
object AchieveStatus {
    /**
     * ongoing: immutable constant; initialized to 0.
     * ongoing：不可变常量；初始值为 0。
     */
    const val ONGOING = 0
    /**
     * claimable: immutable constant; initialized to 1.
     * 可领取：不可变常量；初始值为 1。
     */
    const val CLAIMABLE = 1
    /**
     * claimed: immutable constant; initialized to 2.
     * 已领取：不可变常量；初始值为 2。
     */
    const val CLAIMED = 2
}
