/**
 * File: BaseTabActivity.kt
 * 文件：BaseTabActivity.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Base class for tab pages: supports both the ViewPager2 + DoraTabBar mode and the classic FragmentTab mode, with subclasses declaring titles and fragments.
 * 职责：Tab 页面基类：支持 ViewPager2 + DoraTabBar 与传统 FragmentTab 两种渲染模式，由子类声明标题与 Fragment 列表。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.os.Bundle
import androidx.viewpager2.widget.ViewPager2
import dora.BaseActivity
import dora.widget.DoraTabBar
import site.doramusic.app.databinding.ActivityPlayerBgSelectBinding

/**
 * Base class for tab pages, supporting two rendering modes
 * Tab页面基类，支持切换两种渲染模式
 * MODE_VIEWPAGER2: native ViewPager2 + DoraTabBar (the current implementation)
 * MODE_VIEWPAGER2：原生ViewPager2 + DoraTabBar（你现在的实现）
 * MODE_DVIEW_TAB: the dview TabLayoutActivity wrapper mode (tab logic encapsulated internally)
 * MODE_DVIEW_TAB：dview TabLayoutActivity 封装模式（内部封装Tab逻辑）
 *
 * Base class for tab pages: supports both the ViewPager2 + DoraTabBar mode and the classic FragmentTab mode, with subclasses declaring titles and fragments.
 * Tab 页面基类：支持 ViewPager2 + DoraTabBar 与传统 FragmentTab 两种渲染模式，由子类声明标题与 Fragment 列表。
 * Main members: MODE_VIEWPAGER2, MODE_DVIEW_TAB, tabShowMode, getTabTitles, getTabFragments, pagerAdapter, initData, initViewPager2Mode.
 * 主要成员：MODE_VIEWPAGER2、MODE_DVIEW_TAB、tabShowMode、getTabTitles、getTabFragments、pagerAdapter、initData、initViewPager2Mode。
 */
abstract class BaseTabActivity : BaseActivity<ActivityPlayerBgSelectBinding>() {

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * Base class for tab pages: supports both the ViewPager2 + DoraTabBar mode and the classic FragmentTab mode, with subclasses declaring titles and fragments.
     * Tab 页面基类：支持 ViewPager2 + DoraTabBar 与传统 FragmentTab 两种渲染模式，由子类声明标题与 Fragment 列表。
     * Main members: MODE_VIEWPAGER2, MODE_DVIEW_TAB.
     * 主要成员：MODE_VIEWPAGER2、MODE_DVIEW_TAB。
     */
    companion object {

        /**
         * mode viewpager 2: immutable constant; initialized to 0.
         * 模式 viewpager2：不可变常量；初始值为 0。
         */
        const val MODE_VIEWPAGER2 = 0
        /**
         * mode dview tab: immutable constant; initialized to 1.
         * 模式 dview 标签：不可变常量；初始值为 1。
         */
        const val MODE_DVIEW_TAB = 1
    }

    /**
     * Subclasses override this field to switch the tab display mode
     * 子类重写这个字段，切换tab展示模式
     */
    protected open val tabShowMode: Int = MODE_VIEWPAGER2

    /**
     * Subclasses provide the tab titles
     * 子类提供Tab标题
     *
     * @return the resulting list string
     * @return 返回list<string>
     */
    protected abstract fun getTabTitles(): List<String>

    /**
     * Subclasses provide the fragment list
     * 子类提供Fragment列表
     *
     * @return the resulting list background list fragment
     * @return 返回list<background 列表 fragment>
     */
    protected abstract fun getTabFragments(): List<BackgroundListFragment>

    /**
     * pager adapter: initialized to null; type BackgroundTabPagerAdapter?.
     * 分页适配器：初始值为 null；类型为 BackgroundTabPagerAdapter?。
     */
    private var pagerAdapter: BackgroundTabPagerAdapter? = null

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityPlayerBgSelectBinding)
     * @param binding 绑定（ActivityPlayerBgSelectBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityPlayerBgSelectBinding) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (tabShowMode) {
            MODE_VIEWPAGER2 -> initializeViewPager2Mode(binding)
            MODE_DVIEW_TAB -> initViewPagerTabMode(binding)
        }
    }

    /**
     * Original implementation: ViewPager2 + DoraTabBar
     * 原有逻辑：ViewPager2 + DoraTabBar
     *
     * @param binding binding (ActivityPlayerBgSelectBinding)
     * @param binding 绑定（ActivityPlayerBgSelectBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initializeViewPager2Mode(binding: ActivityPlayerBgSelectBinding) {
        val fragments = getTabFragments()
        val titles = getTabTitles()

        pagerAdapter = BackgroundTabPagerAdapter(this, fragments)
        binding.viewPager2?.adapter = pagerAdapter

        titles.forEach {
            binding.tabBar?.addTextTab(it)
        }

        binding.tabBar?.setOnTabSelectListener(object : DoraTabBar.OnTabSelectListener {
            override fun onTabSelected(position: Int) {
                binding.viewPager2?.setCurrentItem(position, true)
            }
            override fun onTabReselected(position: Int) {}
        })

        binding.viewPager2?.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                binding.tabBar?.setCurrentTab(position)
            }
        })
    }

    /**
     * dview TabLayoutActivity mode
     * dview TabLayoutActivity 模式
     * dview already wraps TabLayout + FragmentPagerAdapter internally and does not use ViewPager2
     * dview内部已经封装TabLayout + FragmentPagerAdapter，不再使用ViewPager2
     * Placeholder only; dview's TabActivity takes over tab rendering internally,
     * 这里只做占位，dview的TabActivity内部会接管tab渲染，
     * If you extend dview's TabLayoutActivity directly, this block can be deleted in favor of inheritance
     * 如果你直接继承 dview 的 TabLayoutActivity，这一段可以删掉，改成继承它
     *
     * @param binding binding (ActivityPlayerBgSelectBinding)
     * @param binding 绑定（ActivityPlayerBgSelectBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initViewPagerTabMode(binding: ActivityPlayerBgSelectBinding) {
        // Standard dview TabLayoutActivity usage:
        // dview TabLayoutActivity 标准用法：
        // It bundles TabLayout + FragmentManager internally and needs no ViewPager2
        // 它内部自带 TabLayout + FragmentManager，不需要 ViewPager2
        // Subclasses only override getTabs() to return TabBean(title, fragment)
        // 子类只需要覆写 getTabs() 返回 TabBean(title, fragment)
        // So in this mode the Activity extends dview's TabLayoutActivity directly instead of our own BaseTabActivity
        // 所以如果走这个模式，Activity 直接继承 dview TabLayoutActivity，而不是我们自己的BaseTabActivity
        // Adaptation notes below, followed by two options: [Option 1: wrap both modes in a base class] [Option 2: extend dview TabLayoutActivity directly]
        // 下面是适配说明，后面给你两套方案：【方案1：自己封装双模式基类】【方案2：直接切换继承dview TabLayoutActivity】
    }
}
