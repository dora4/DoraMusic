/**
 * File: PinyinComparatorTest.kt
 * 文件：PinyinComparatorTest.kt
 * Package: site.doramusic.app.sort
 * 包名：site.doramusic.app.sort
 * Responsibility: PinyinComparator unit tests: up arrow first, # last, alphabetical order and whole-list sorting, plus a locked-in test that a null sortLetter throws a NullPointerException.
 * 职责：PinyinComparator 单元测试：验证上箭头最前、# 最后、字母字典序与整表排序，并锁定 sortLetter 为 null 时抛空指针的既有行为。
 * Role: JVM unit test
 * 角色：JVM 单元测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sort

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import site.doramusic.app.db.Music

/**
 * PinyinComparator is a ready-made pure-logic class, testable without touching production code.
 * PinyinComparator 是现成的纯逻辑类，不改生产代码即可测。
 *
 * Rules (PinyinComparator.kt:10-17):
 * 规则（PinyinComparator.kt:10-17）：
 * - Either side is "↑" or the other side is "#"  -> return -1 ("↑" pinned on top, "#" pinned at bottom)
 * - 任一侧是 "↑" 或另一侧是 "#"  -> 返回 -1（"↑" 置顶、"#" 置底）
 * - Either side is "#" or the other side is "↑"  -> return 1
 * - 任一侧是 "#" 或另一侧是 "↑"  -> 返回 1
 * - otherwise compare as strings
 * - 其余按字符串比较
 *
 * PinyinComparator unit tests: up arrow first, # last, alphabetical order and whole-list sorting, plus a locked-in test that a null sortLetter throws a NullPointerException.
 * PinyinComparator 单元测试：验证上箭头最前、# 最后、字母字典序与整表排序，并锁定 sortLetter 为 null 时抛空指针的既有行为。
 * Main members: comparator, sortable, music, input, sorted, blank.
 * 主要成员：comparator、sortable、music、input、sorted、blank。
 */
class PinyinComparatorTest {

    /**
     * comparator: used by compare, sortedWith, getSortLetter; initialized to PinyinComparator().
     * comparator：被 compare、sortedWith、getSortLetter 使用；初始值为 PinyinComparator()。
     */
    private val comparator = PinyinComparator()

    /**
     * Handles sortable.
     * 处理sortable。
     * @param letter letter (String?)
     * @param letter 首字母（String?）
     * @return the resulting music
     * @return 返回歌曲
     */
    private fun sortable(letter: String?): Music {
        val music = Music()
        music.setSortLetter(letter)
        return music
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `上箭头排在最前`() {
        assertEquals(-1, comparator.compare(sortable("↑"), sortable("A")))
        assertEquals(-1, comparator.compare(sortable("↑"), sortable("#")))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `井号排在最后`() {
        assertEquals(1, comparator.compare(sortable("#"), sortable("A")))
        assertEquals(1, comparator.compare(sortable("#"), sortable("↑")))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `普通字母按字典序比较`() {
        assertEquals(-1, comparator.compare(sortable("A"), sortable("B")))
        assertEquals(1, comparator.compare(sortable("B"), sortable("A")))
        assertEquals(0, comparator.compare(sortable("M"), sortable("M")))
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     */
    @Test
    fun `整表排序结果符合预期`() {
        val input = listOf(sortable("B"), sortable("#"), sortable("A"), sortable("↑"))
        val sorted = input.sortedWith(comparator).map { it.getSortLetter() }
        assertEquals(listOf("↑", "A", "B", "#"), sorted)
    }

    /**
     * Locks in an existing defect: when sortLetter is null (setSortLetter never called) the comparison falls into
     * 锁定既有缺陷：sortLetter 为 null（未调用 setSortLetter）时，比较分支落到
     * String.compareTo(platform type) would NPE. Once fixed, change this test case to assert 0.
     * String.compareTo(platform type) 上会 NPE。修好实现后把本用例改成断言 0。
     */
    @Test
    fun `未设置 sortLetter 时当前实现抛空指针`() {
        val blank = Music()
        assertThrows(NullPointerException::class.java) {
            comparator.compare(blank, sortable("A"))
        }
    }
}