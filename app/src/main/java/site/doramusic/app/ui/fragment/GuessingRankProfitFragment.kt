/**
 * File: GuessingRankProfitFragment.kt
 * 文件：GuessingRankProfitFragment.kt
 * Package: site.doramusic.app.ui.fragment
 * 包名：site.doramusic.app.ui.fragment
 * Responsibility: Quiz leaderboard profit-ranking fragment: loads and displays the profit leaderboard.
 * 职责：竞猜排行榜「收益榜」Fragment：加载并展示收益排行数据。
 * Role: UI page (Fragment)
 * 角色：页面（Fragment）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.fragment

import android.os.Bundle
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager

import dora.BaseFragment
import dora.http.DoraHttp.net
import dora.http.DoraHttp.result
import site.doramusic.app.R
import site.doramusic.app.databinding.FragmentGuessingRankProfitBinding
import site.doramusic.app.http.service.GuessingService
import site.doramusic.app.ui.adapter.GuessingRankAdapter

/**
 * GuessingRankProfitFragment — UI page (Fragment).
 * GuessingRankProfitFragment — 页面（Fragment）。
 * Quiz leaderboard profit-ranking fragment: loads and displays the profit leaderboard.
 * 竞猜排行榜「收益榜」Fragment：加载并展示收益排行数据。
 * Main members: adapter, getLayoutId, initData, loadList, data.
 * 主要成员：adapter、getLayoutId、initData、loadList、data。
 */
class GuessingRankProfitFragment : BaseFragment<FragmentGuessingRankProfitBinding>() {

    /**
     * adapter: used by setList; initialized to GuessingRankAdapter(1).
     * 适配器：被 setList 使用；初始值为 GuessingRankAdapter(1)。
     */
    private val adapter = GuessingRankAdapter(1)

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.fragment_guessing_rank_profit
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (FragmentGuessingRankProfitBinding)
     * @param binding 绑定（FragmentGuessingRankProfitBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: FragmentGuessingRankProfitBinding) {
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
            adapter = this@GuessingRankProfitFragment.adapter
        }
        loadList()
    }

    /**
     * Loads list.
     * 加载列表。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadList() {
        net {
            val data = result(GuessingService::class) { getRank(1) }?.data
            if (data?.isNotEmpty() == true) {
                adapter.setList(data)
                mBinding.emptyLayout.showContent()
            } else {
                mBinding.emptyLayout.showEmpty()
            }
        }
    }
}