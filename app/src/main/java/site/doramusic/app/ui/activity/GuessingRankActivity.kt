/**
 * File: GuessingRankActivity.kt
 * 文件：GuessingRankActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Quiz leaderboard page: hosts the win/profit/bet ranking fragments and toggles their visibility.
 * 职责：竞猜排行榜页：按胜场/收益/投注分类展示三个 Fragment 并切换显隐。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import com.alibaba.android.arouter.facade.annotation.Route
import com.google.android.material.tabs.TabLayout
import dora.util.FragmentUtils
import dora.util.StatusBarUtils
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityGuessingRankBinding
import site.doramusic.app.ui.fragment.GuessingRankBetFragment
import site.doramusic.app.ui.fragment.GuessingRankProfitFragment
import site.doramusic.app.ui.fragment.GuessingRankWinFragment
import site.doramusic.app.util.ThemeSelector

/**
 * GuessingRankActivity — UI screen (Activity).
 * GuessingRankActivity — 界面（Activity）。
 * Quiz leaderboard page: hosts the win/profit/bet ranking fragments and toggles their visibility.
 * 竞猜排行榜页：按胜场/收益/投注分类展示三个 Fragment 并切换显隐。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: winFragment, profitFragment, betFragment, onSetStatusBar, initFragments, showWinFragment, showProfitFragment, showBetFragment.
 * 主要成员：winFragment、profitFragment、betFragment、onSetStatusBar、initFragments、showWinFragment、showProfitFragment、showBetFragment。
 */
@Route(path = ARoutePath.ACTIVITY_GUESSING_RANK)
class GuessingRankActivity : BaseSkinActivity<ActivityGuessingRankBinding>() {

    /**
     * win fragment: used by add, show, hide; initialized to null; type GuessingRankWinFragment?.
     * win Fragment：被 add、show、hide 使用；初始值为 null；类型为 GuessingRankWinFragment?。
     */
    private var winFragment: GuessingRankWinFragment? = null

    /**
     * profit fragment: used by add, show, hide; initialized to null; type GuessingRankProfitFragment?.
     * profit Fragment：被 add、show、hide 使用；初始值为 null；类型为 GuessingRankProfitFragment?。
     */
    private var profitFragment: GuessingRankProfitFragment? = null
    
    /**
     * bet fragment: used by add, show, hide; initialized to null; type GuessingRankBetFragment?.
     * 下注 Fragment：被 add、show、hide 使用；初始值为 null；类型为 GuessingRankBetFragment?。
     */
    private var betFragment: GuessingRankBetFragment? = null

    /**
     * Callback for set status bar.
     * 设置状态栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetStatusBar() {
        StatusBarUtils.setTransparencyStatusBar(this)
    }

    /**
     * Initializes fragments.
     * 初始化fragments。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initializeFragments() {
        if (winFragment == null) {
            winFragment = GuessingRankWinFragment()
            FragmentUtils.add(supportFragmentManager, winFragment!!, R.id.fl_container)
        }
        if (profitFragment == null) {
            profitFragment = GuessingRankProfitFragment()
            FragmentUtils.add(supportFragmentManager, profitFragment!!, R.id.fl_container)
        }
        if (betFragment == null) {
            betFragment = GuessingRankBetFragment()
            FragmentUtils.add(supportFragmentManager, betFragment!!, R.id.fl_container)
        }
        showWinFragmentView()
    }

    /**
     * Shows win fragment.
     * 显示win Fragment。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showWinFragmentView() {
        hideAllFragments()
        if (winFragment == null) {
            winFragment = GuessingRankWinFragment()
            FragmentUtils.add(supportFragmentManager, winFragment!!, R.id.fl_container)
        }
        FragmentUtils.show(winFragment!!)
    }

    /**
     * Shows profit fragment.
     * 显示profit Fragment。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showProfitFragmentView() {
        hideAllFragments()
        if (profitFragment == null) {
            profitFragment = GuessingRankProfitFragment()
            FragmentUtils.add(supportFragmentManager, profitFragment!!, R.id.fl_container)
        }
        FragmentUtils.show(profitFragment!!)
    }

    /**
     * Shows bet fragment.
     * 显示下注 Fragment。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showBetFragmentView() {
        hideAllFragments()
        if (betFragment == null) {
            betFragment = GuessingRankBetFragment()
            FragmentUtils.add(supportFragmentManager, betFragment!!, R.id.fl_container)
        }
        FragmentUtils.show(betFragment!!)
    }

    /**
     * Hides fragments.
     * 隐藏fragments。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun hideAllFragments() {
        if (winFragment != null) {
            FragmentUtils.hide(winFragment!!)
        }
        if (profitFragment != null) {
            FragmentUtils.hide(profitFragment!!)
        }
        if (betFragment != null) {
            FragmentUtils.hide(betFragment!!)
        }
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityGuessingRankBinding)
     * @param binding 绑定（ActivityGuessingRankBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityGuessingRankBinding) {
        binding.statusbarGuessingRank.layoutParams = LinearLayout
            .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarGuessingRank)
        ThemeSelector.applyViewThemeStyle(binding.titlebarGuessingRank)
        initializeFragments()
        binding.tabLayout.apply {
            addTab(newTab().setText(R.string.win_rate_ranking))
            addTab(newTab().setText(R.string.profit_loss_ranking))
            addTab(newTab().setText(R.string.bet_ranking))
            addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {

                override fun onTabSelected(tab: TabLayout.Tab) {
                    // Branches by state or type to handle each case
                    // 按状态或类型分支处理不同场景
                    when (tab.position) {
                        0 -> showWinFragmentView()
                        1 -> showProfitFragmentView()
                        2 -> showBetFragmentView()
                    }
                }

                override fun onTabUnselected(tab: TabLayout.Tab) {
                }

                override fun onTabReselected(tab: TabLayout.Tab) {
                }
            })
            // Disable long-press prompts
            // 禁止长按提示
            post {
                val tabStrip = getChildAt(0) as ViewGroup
                for (i in 0 until tabStrip.childCount) {
                    val tabView = tabStrip.getChildAt(i)
                    tabView.setOnLongClickListener {
                        true
                    }
                    tabView.isLongClickable = false
                }
            }
        }
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_guessing_rank
    }
}
