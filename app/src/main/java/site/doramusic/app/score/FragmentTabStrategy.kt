/**
 * File: FragmentTabStrategy.kt
 * 文件：FragmentTabStrategy.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Classic FragmentTransaction tab strategy: initializes tabs, switches/hides fragments, reacts to configuration changes and releases resources.
 * 职责：传统 FragmentTransaction 的 Tab 切换策略：初始化 Tab、切换/隐藏 Fragment、响应配置变更与释放资源。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.view.View
import android.widget.FrameLayout
import dora.util.FragmentUtils
import dora.widget.DoraTabBar
import site.doramusic.app.databinding.ActivityPlayerBgSelectBinding

/**
 * FragmentTabStrategy — Core logic / engine.
 * FragmentTabStrategy — 核心逻辑 / 引擎。
 * Classic FragmentTransaction tab strategy: initializes tabs, switches/hides fragments, reacts to configuration changes and releases resources.
 * 传统 FragmentTransaction 的 Tab 切换策略：初始化 Tab、切换/隐藏 Fragment、响应配置变更与释放资源。
 * Main members: activity, tabBar, container, fragments, currentPos, initTab, onTabSelected, onTabReselected.
 * 主要成员：activity、tabBar、container、fragments、currentPos、initTab、onTabSelected、onTabReselected。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class FragmentTabStrategy(
    private val activity: PlayerBgSelectActivity
) : TabRenderStrategy {

    /**
     * tab bar: used by setOnTabSelectListener; initialized to null; type DoraTabBar?.
     * 标签栏：被 setOnTabSelectListener 使用；初始值为 null；类型为 DoraTabBar?。
     */
    private var tabBar: DoraTabBar? = null

    /**
     * container: initialized to null; type FrameLayout?.
     * container：初始值为 null；类型为 FrameLayout?。
     */
    private var container: FrameLayout? = null

    /**
     * fragments: used by notifyDataSetChanged; initialized to emptyList(); type List<BackgroundListFragment>.
     * fragments：被 notifyDataSetChanged 使用；初始值为 emptyList()；类型为 List<BackgroundListFragment>。
     */
    private var fragments: List<BackgroundListFragment> = emptyList()

    /**
     * current position: initialized to -1.
     * 当前 pos：初始值为 -1。
     */
    private var currentPos = -1

    /**
     * Initializes tab.
     * 初始化标签。
     * @param binding binding (ActivityPlayerBgSelectBinding)
     * @param binding 绑定（ActivityPlayerBgSelectBinding）
     * @param titles titles collection
     * @param titles titles集合
     * @param fragments fragments collection
     * @param fragments fragments集合
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initTab(
        binding: ActivityPlayerBgSelectBinding,
        titles: List<String>,
        fragments: List<BackgroundListFragment>
    ) {
        this.fragments = fragments
        tabBar = binding.tabBar
        container = binding.flFragmentContainer
        binding.viewPager2?.visibility = View.GONE
        binding.flFragmentContainer?.visibility = View.VISIBLE
        tabBar?.setOnTabSelectListener(object : DoraTabBar.OnTabSelectListener {

            override fun onTabSelected(position: Int) {
                switchFragment(position)
            }

            override fun onTabReselected(position: Int) {}
        })
        // Show page 0 by default
        // 默认展示第0页
        switchFragment(0)
    }

    /**
     * Switches fragment.
     * 切换Fragment。
     * @param pos position of the item in the list
     * @param pos 条目在列表中的位置
     * @return the resulting fun
     * @return 返回函数
     */
    private fun switchFragment(pos: Int) {
        if (pos == currentPos) return
        currentPos = pos
        // Hide everything first
        // 先全部隐藏
        fragments.forEach {
            FragmentUtils.hide(it)
        }
        val target = fragments[pos]
        container?.id?.let { containerId ->
            if (!target.isAdded) {
                FragmentUtils.add(activity.supportFragmentManager, target, containerId)
            }
            FragmentUtils.show(target)
        }
    }

    /**
     * Callback for configuration changed.
     * configuration 变化的回调。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onConfigurationChanged() {
        fragments.forEach { it.adapter?.notifyDataSetChanged() }
    }

    /**
     * Releases held resources.
     * 释放占用的资源。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun release() {
        tabBar = null
        container = null
    }
}