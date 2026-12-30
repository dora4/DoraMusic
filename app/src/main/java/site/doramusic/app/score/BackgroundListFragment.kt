/**
 * File: BackgroundListFragment.kt
 * 文件：BackgroundListFragment.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Player background list Fragment: shows the available backgrounds and supports updating the current selection.
 * 职责：播放器背景列表 Fragment：展示可选背景并支持更新当前选中项。
 * Role: UI page (Fragment)
 * 角色：页面（Fragment）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.os.Bundle
import androidx.recyclerview.widget.GridLayoutManager
import dora.BaseFragment
import site.doramusic.app.R
import site.doramusic.app.databinding.FragmentBgListBinding
import site.doramusic.app.util.PadUtils

/**
 * BackgroundListFragment — UI page (Fragment).
 * BackgroundListFragment — 页面（Fragment）。
 * Player background list Fragment: shows the available backgrounds and supports updating the current selection.
 * 播放器背景列表 Fragment：展示可选背景并支持更新当前选中项。
 * Main members: bgList, onBgClick, adapter, getLayoutId, initData, spanCount, item, updateSelectId.
 * 主要成员：bgList、onBgClick、adapter、getLayoutId、initData、spanCount、item、updateSelectId。
 */
class BackgroundListFragment(
    private val bgList: MutableList<PlayerBackground>,
    private val onBgClick: (PlayerBackground) -> Unit
) : BaseFragment<FragmentBgListBinding>() {

    /**
     * adapter: used by getItem, setSelectedBackground; initialized to null; type PlayerBackgroundAdapter?.
     * 适配器：被 getItem、setSelectedBackground 使用；初始值为 null；类型为 PlayerBackgroundAdapter?。
     */
    var adapter: PlayerBackgroundAdapter? = null

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.fragment_bg_list
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (FragmentBgListBinding)
     * @param binding 绑定（FragmentBgListBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: FragmentBgListBinding) {
        val spanCount = if (PadUtils.isPadLandscape(requireActivity())) 4 else 2
        binding.recyclerView.layoutManager = GridLayoutManager(context, spanCount)
        adapter = PlayerBackgroundAdapter(requireContext(), bgList)
        adapter?.setOnItemClickListener { _, _, pos ->
            val item = adapter?.getItem(pos) ?: return@setOnItemClickListener
            onBgClick.invoke(item)
        }
        binding.recyclerView.adapter = adapter
    }

    /**
     * Updates select ID.
     * 更新选择 ID。
     * @param newId new ID (String)
     * @param newId new ID 参数（类型 String）
     */
    fun updateSelectId(newId: String) {
        adapter?.setSelectedBackgroundItem(newId)
    }
}
