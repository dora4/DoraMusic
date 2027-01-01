/**
 * File: Rarity.kt
 * 文件：Rarity.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Achievement rarity enum (bronze/silver/gold/diamond/collector) using string values consistent with achievements.json and the UI color table, with lookup from string.
 * 职责：成就品质枚举（铜/银/金/钻/典藏），使用与 achievements.json、UI 配色表一致的字符串 value，并提供按字符串反查的方法。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * Quality tiers: bronze / silver / gold / diamond / collector.
 * 品质：铜 / 银 / 金 / 钻 / 典藏。
 * [value] is a string, consistent with achievements.json and AchieveToast, so no transcoding is needed for serialization or transfer.
 * [value] 用字符串，和 achievements.json、AchieveToast 里保持一致，序列化/传输都不用转码。
 *
 * Achievement rarity enum (bronze/silver/gold/diamond/collector) using string values consistent with achievements.json and the UI color table, with lookup from string.
 * 成就品质枚举（铜/银/金/钻/典藏），使用与 achievements.json、UI 配色表一致的字符串 value，并提供按字符串反查的方法。
 * Main members: value, label, points, of.
 * 主要成员：value、label、points、of。
 */
enum class Rarity(val value: String, val label: String, val points: Int) {
    BRONZE("bronze", GlobalContext.get().getString(R.string.bronze), 10),
    SILVER("silver", GlobalContext.get().getString(R.string.silver), 25),
    GOLD("gold", GlobalContext.get().getString(R.string.gold), 50),
    DIAMOND("diamond", GlobalContext.get().getString(R.string.diamond), 100),
    LEGEND("legend", GlobalContext.get().getString(R.string.legend), 500);

    /**
     * Companion object — Data model.
     * 伴生对象 — 数据模型。
     * Achievement rarity enum (bronze/silver/gold/diamond/collector) using string values consistent with achievements.json and the UI color table, with lookup from string.
     * 成就品质枚举（铜/银/金/钻/典藏），使用与 achievements.json、UI 配色表一致的字符串 value，并提供按字符串反查的方法。
     * Main members: of.
     * 主要成员：of。
     */
    companion object {

        /**
         * Handles of.
         * 处理的。
         * @param s parameter of type String
         * @param s 类型为 String 的参数
         * @return the resulting rarity
         * @return 返回品质
         */
        fun of(s: String): Rarity = entries.firstOrNull { it.value == s } ?: BRONZE
    }
}
