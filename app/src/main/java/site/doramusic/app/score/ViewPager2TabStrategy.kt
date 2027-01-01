/**
 * File: ViewPager2TabStrategy.kt
 * 文件：ViewPager2TabStrategy.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Tab rendering strategy built on ViewPager2 + DoraTabBar, handling page/tab linkage and configuration changes.
 * 职责：基于 ViewPager2 + DoraTabBar 的 Tab 渲染策略实现，负责联动与配置变更处理。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.view.View
import androidx.viewpager2.widget.ViewPager2
import dora.widget.DoraTabBar
import site.doramusic.app.databinding.ActivityPlayerBgSelectBinding

/**
 * ViewPager2TabStrategy — Core logic / engine.
 * ViewPager2TabStrategy — 核心逻辑 / 引擎。
 * Tab rendering strategy built on ViewPager2 + DoraTabBar, handling page/tab linkage and configuration changes.
 * 基于 ViewPager2 + DoraTabBar 的 Tab 渲染策略实现，负责联动与配置变更处理。
 * Main members: activity, tabBar, viewPager, pagerAdapter, initTab, onTabSelected, onTabReselected, onPageSelected.
 * 主要成员：activity、tabBar、viewPager、pagerAdapter、initTab、onTabSelected、onTabReselected、onPageSelected。
 */
class ViewPager2TabStrategy(
    private val activity: PlayerBgSelectActivity
) : TabRenderStrategy {

    /**
     * tab bar: used by setOnTabSelectListener, setCurrentTab; initialized to null; type DoraTabBar?.
     * 标签栏：被 setOnTabSelectListener、setCurrentTab 使用；初始值为 null；类型为 DoraTabBar?。
     */
    private var tabBar: DoraTabBar? = null

    /**
     * view pager: used by setCurrentItem, registerOnPageChangeCallback, OnPageChangeCallback, unregisterOnPageChangeCallback; initialized to null; type ViewPager2?.
     * 视图分页：被 setCurrentItem、registerOnPageChangeCallback、OnPageChangeCallback、unregisterOnPageChangeCallback 使用；初始值为 null；类型为 ViewPager2?。
     */
    private var viewPager: ViewPager2? = null

    /**
     * pager adapter: initialized to null; type BackgroundTabPagerAdapter?.
     * 分页适配器：初始值为 null；类型为 BackgroundTabPagerAdapter?。
     */
    private var pagerAdapter: BackgroundTabPagerAdapter? = null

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
        tabBar = binding.tabBar
        viewPager = binding.viewPager2
        binding.viewPager2?.visibility = View.VISIBLE
        binding.flFragmentContainer?.visibility = View.GONE
        pagerAdapter = BackgroundTabPagerAdapter(activity, fragments)
        viewPager?.adapter = pagerAdapter
        tabBar?.setOnTabSelectListener(object : DoraTabBar.OnTabSelectListener {

            override fun onTabSelected(position: Int) {
                viewPager?.setCurrentItem(position, true)
            }

            override fun onTabReselected(position: Int) {}
        })
        viewPager?.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {

            override fun onPageSelected(position: Int) {
                tabBar?.setCurrentTab(position)
            }
        })
    }

    /**
     * Callback for configuration changed.
     * configuration 变化的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onConfigurationChanged() {
        // viewpager2 handles it itself
        // viewpager2 自己处理
    }

    /**
     * Releases held resources.
     * 释放占用的资源。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun release() {
        viewPager?.unregisterOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback(){})
        viewPager = null
        tabBar = null
        pagerAdapter = null
    }
}
