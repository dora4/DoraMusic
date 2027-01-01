/**
 * File: BaseSortItemAdapter.kt
 * 文件：BaseSortItemAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Base adapter for sortable lists: sorts by sortLetter, builds the alphabetical sidebar sections and maps sections to positions.
 * 职责：可排序列表适配器基类：按 sortLetter 排序、生成字母索引侧边栏分段并提供 section 到位置的映射。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import androidx.annotation.LayoutRes
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import dora.util.PinyinUtils
import dora.util.TextUtils
import site.doramusic.app.sort.PinyinComparator
import site.doramusic.app.sort.Sort
import java.util.*

/**
 * BaseSortItemAdapter — List adapter.
 * BaseSortItemAdapter — 列表适配器。
 * Base adapter for sortable lists: sorts by sortLetter, builds the alphabetical sidebar sections and maps sections to positions.
 * 可排序列表适配器基类：按 sortLetter 排序、生成字母索引侧边栏分段并提供 section 到位置的映射。
 * Main members: comparator, needSort, setNeedSort, sort, setList, letters, getSortKey, generateLetters.
 * 主要成员：comparator、needSort、setNeedSort、sort、setList、letters、getSortKey、generateLetters。
 */
abstract class BaseSortItemAdapter<T : Sort> : BaseQuickAdapter<T, BaseViewHolder> {

    /**
     * comparator: used by sortWith; type PinyinComparator.
     * comparator：被 sortWith 使用；类型为 PinyinComparator。
     */
    private var comparator: PinyinComparator

    /**
     * need sort: initialized to true.
     * need 排序：初始值为 true。
     */
    private var needSort = true

    constructor(@LayoutRes layoutResId: Int) : super(layoutResId) {
        this.comparator = PinyinComparator()
    }

    constructor(@LayoutRes layoutResId: Int, list: MutableList<T>) : super(layoutResId, list) {
        this.comparator = PinyinComparator()
        setList(list)
    }

    /**
     * Sets need sort.
     * 设置need 排序。
     * @param needSort need sort (Boolean)
     * @param needSort need 排序（Boolean）
     */
    fun setSortingRequired(needSort: Boolean) {
        this.needSort = needSort
    }

    /**
     * Sorts the target.
     * 排序目标。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun sort() {
//        data.sortWith(comparator)
        data.sortBy { it.sortLetter }
    }

    /**
     * Sets list.
     * 设置列表。
     * @param list list (Collection<T>?)
     * @param list 列表（Collection<T>?）
     * @return the resulting override fun
     * @return 返回override 函数
     */
    final override fun setList(list: Collection<T>?) {
        val letters = arrayListOf<T>()
        if (list != null) {
            letters.addAll(list)
        }
        if (needSort) {
            super.setList(generateLetters(letters))
            sort()
        } else {
            super.setList(list)
        }
    }

    /**
     * Returns sort key.
     * 返回排序键。
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting string
     * @return 返回string
     */
    protected abstract fun getSortKey(data: T): String

    /**
     * Handles generate letters.
     * 处理generate letters。
     * @param list list (MutableList<T>)
     * @param list 列表（MutableList<T>）
     * @return the resulting mutable list t
     * @return 返回mutable list<t>
     */
    private fun generateLetters(list: MutableList<T>): MutableList<T> {
        for (bean in list) {
            val sortKey = getSortKey(bean)
            val sortLetter = PinyinUtils.getPinyinFromSentence(sortKey).uppercase(Locale.ENGLISH)
            bean.sortLetter = sortLetter
        }
        return list
    }

//    override fun getPositionForSection(sectionIndex: Int): Int {
//        for (i in 0 until itemCount) {
//            val sortLetter = data[i].sortLetter
//            if (sortLetter != null) {
//                val first = sortLetter.uppercase(Locale.ENGLISH)[0]
//                if (first.code == sectionIndex) {
//                    return i
//                }
//            }
//        }
//        return -1
//    }
//
//    override fun getSectionForPosition(pos: Int): Int {
//        return if (getItem(pos).sortLetter == null)
//            -1
//        else
//            getItem(pos).sortLetter.uppercase(Locale.ENGLISH)[0].code
//    }

    /**
     * Returns position for section.
     * 返回位置为 section。
     * @param sectionIndex section index (Char)
     * @param sectionIndex section 索引（Char）
     * @return the resulting int
     * @return 返回int
     */
    fun getPositionForSection(sectionIndex: Char): Int {
        for (i in 0 until itemCount) {
            val sortLetter = data[i].sortLetter
            if (TextUtils.isNotEmpty(sortLetter)) {
                val first = sortLetter.uppercase(Locale.ENGLISH)[0]
                if (first == sectionIndex) {
                    return i
                }
            }
        }
        return -1
    }
}
