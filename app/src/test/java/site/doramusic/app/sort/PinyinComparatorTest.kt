package site.doramusic.app.sort

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import site.doramusic.app.db.Music

/**
 * PinyinComparator 是现成的纯逻辑类，不改生产代码即可测。
 *
 * 规则（PinyinComparator.kt:10-17）：
 *  - 任一侧是 "↑" 或另一侧是 "#"  -> 返回 -1（"↑" 置顶、"#" 置底）
 *  - 任一侧是 "#" 或另一侧是 "↑"  -> 返回 1
 *  - 其余按字符串比较
 */
class PinyinComparatorTest {

    private val comparator = PinyinComparator()

    private fun sortable(letter: String?): Music {
        val music = Music()
        music.setSortLetter(letter)
        return music
    }

    @Test
    fun `上箭头排在最前`() {
        assertEquals(-1, comparator.compare(sortable("↑"), sortable("A")))
        assertEquals(-1, comparator.compare(sortable("↑"), sortable("#")))
    }

    @Test
    fun `井号排在最后`() {
        assertEquals(1, comparator.compare(sortable("#"), sortable("A")))
        assertEquals(1, comparator.compare(sortable("#"), sortable("↑")))
    }

    @Test
    fun `普通字母按字典序比较`() {
        assertEquals(-1, comparator.compare(sortable("A"), sortable("B")))
        assertEquals(1, comparator.compare(sortable("B"), sortable("A")))
        assertEquals(0, comparator.compare(sortable("M"), sortable("M")))
    }

    @Test
    fun `整表排序结果符合预期`() {
        val input = listOf(sortable("B"), sortable("#"), sortable("A"), sortable("↑"))
        val sorted = input.sortedWith(comparator).map { it.getSortLetter() }
        assertEquals(listOf("↑", "A", "B", "#"), sorted)
    }

    /**
     * 锁定既有缺陷：sortLetter 为 null（未调用 setSortLetter）时，比较分支落到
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