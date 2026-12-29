/**
 * File: PinyinComparator.kt
 * 文件：PinyinComparator.kt
 * Package: site.doramusic.app.sort
 * 包名：site.doramusic.app.sort
 * Responsibility: Pinyin initial comparator: sorts entities by sortLetter, handling the up arrow, # and alphabetical rules.
 * 职责：拼音首字母比较器：按 sortLetter 对实体排序，处理上箭头、# 与字母序规则。
 * Role: Utility helpers
 * 角色：工具类
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sort

import java.util.*

/**
 * Pinyin comparator used for list sorting.
 * 拼音比较器，用于列表排序。
 *
 * Pinyin initial comparator: sorts entities by sortLetter, handling the up arrow, # and alphabetical rules.
 * 拼音首字母比较器：按 sortLetter 对实体排序，处理上箭头、# 与字母序规则。
 * Main members: compare.
 * 主要成员：compare。
 */
class PinyinComparator : Comparator<Sort> {

    /**
     * Handles compare.
     * 处理compare。
     * @param lhs lhs (Sort)
     * @param lhs lhs 参数（类型 Sort）
     * @param rhs rhs (Sort)
     * @param rhs rhs 参数（类型 Sort）
     * @return the resulting int
     * @return 返回int
     */
    override fun compare(lhs: Sort, rhs: Sort): Int {
        return if (lhs.sortLetter == "↑" || rhs.sortLetter == "#") {
            -1
        } else if (lhs.sortLetter == "#" || rhs.sortLetter == "↑") {
            1
        } else {
            lhs.sortLetter.compareTo(rhs.sortLetter)
        }
    }
}