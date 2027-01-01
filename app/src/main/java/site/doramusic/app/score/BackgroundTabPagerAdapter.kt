/**
 * File: BackgroundTabPagerAdapter.kt
 * 文件：BackgroundTabPagerAdapter.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: ViewPager adapter for background category tabs: creates a background list Fragment per page.
 * 职责：背景分类 Tab 的 ViewPager 适配器：按页创建背景列表 Fragment。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

/**
 * BackgroundTabPagerAdapter — List adapter.
 * BackgroundTabPagerAdapter — 列表适配器。
 * ViewPager adapter for background category tabs: creates a background list Fragment per page.
 * 背景分类 Tab 的 ViewPager 适配器：按页创建背景列表 Fragment。
 * Main members: fragments, getItemCount, createFragment.
 * 主要成员：fragments、getItemCount、createFragment。
 */
class BackgroundTabPagerAdapter(
    fa: FragmentActivity,
    private val fragments: List<Fragment>
) : FragmentStateAdapter(fa) {

    /**
     * Returns item count.
     * 返回条目数量。
     * @return the resulting int
     * @return 返回int
     */
    override fun getItemCount(): Int = fragments.size

    /**
     * Creates fragment.
     * 创建Fragment。
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @return the resulting fragment
     * @return 返回Fragment
     */
    override fun createFragment(position: Int): Fragment = fragments[position]
}
