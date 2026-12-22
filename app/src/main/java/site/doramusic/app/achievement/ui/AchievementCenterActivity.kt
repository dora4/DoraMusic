package site.doramusic.app.achievement.ui

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.alibaba.android.arouter.facade.annotation.Route
import dora.util.StatusBarUtils
import dora.widget.DoraTabBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import site.doramusic.app.R
import site.doramusic.app.achievement.AchCat
import site.doramusic.app.achievement.AchievementBackfill
import site.doramusic.app.achievement.AchievementState
import site.doramusic.app.achievement.engine.AchievementEngine
import site.doramusic.app.achievement.vm.AchieveItemVM
import site.doramusic.app.achievement.vm.AchievementViewModel
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityAchievementCenterBinding
import site.doramusic.app.ui.activity.BaseSkinActivity
import site.doramusic.app.util.ThemeSelector

@Route(path = ARoutePath.ACTIVITY_ACHIEVEMENT_CENTER)
class AchievementCenterActivity : BaseSkinActivity<ActivityAchievementCenterBinding>(),
    AchievementAdapterCallback {

    companion object {
        const val EXTRA_FOCUS_KEY = "extra_focus_key"
    }

    private val vm: AchievementViewModel by viewModels()
    private lateinit var adapter: AchievementAdapter
    private lateinit var list: RecyclerView

    private val engine by lazy { AchievementEngine.get(this) }

    private var accent: Int = 0
    private var currentCategory: String = AchCat.ALL
    private var tabKeys: List<String> = emptyList()

    override fun onSetStatusBar() {
        StatusBarUtils.setTransparencyStatusBar(this)
    }

    override fun onGetExtras(action: String?, bundle: Bundle?, intent: Intent) {
        intent.getStringExtra(EXTRA_FOCUS_KEY)?.let { vm.setHighlight(it) }
    }

    override fun initData(savedInstanceState: Bundle?, binding: ActivityAchievementCenterBinding) {
        binding.statusbarAchievement.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                StatusBarUtils.getStatusBarHeight()
            )
        ThemeSelector.applyViewTheme(binding.statusbarAchievement)
        ThemeSelector.applyViewTheme(binding.titlebarAchievement)
        accent = ThemeSelector.getThemeColor(this)
        adapter = AchievementAdapter(accent, this)
        list = binding.achList
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        // 成就卡片置顶固定：等级卡 + 分类计数不再作为列表 header，直接绑定 Activity 顶部视图
        binding.achLevelCard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(accent, accent),
        ).apply { cornerRadius = dp(6f) }
        setupTabs(binding)
        observe()
    }

    /** 水平分类 Tab：DoraTabBar（对齐「播放器背景」页的实现），位于卡片下方 */
    private fun setupTabs(binding: ActivityAchievementCenterBinding) {
        val tabBar = binding.achTabBar
        tabBar.setTabTextSelectedColor(accent)
        tabBar.setIndicatorColor(accent)
        val tabs = AchCat.tabs()
        tabKeys = tabs.map { it.first }
        tabBar.setTextTabs(ArrayList(tabs.map { it.second }))
        tabBar.setOnTabSelectListener(object : DoraTabBar.OnTabSelectListener {
            override fun onTabSelected(position: Int) {
                val cat = tabKeys.getOrNull(position) ?: return
                onTabSelected(cat)
            }

            override fun onTabReselected(position: Int) {}
        })
    }

    override fun getLayoutId(): Int {
        return R.layout.activity_achievement_center
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.state.collect { render(it) }
                }
            }
        }
    }

    private fun render(state: AchievementState) {
        currentCategory = state.currentCategory
        bindPinnedCard(state)
        adapter.submitList(ArrayList(state.visibleItems))
        state.highlightKey?.let { key ->
            val pos = adapter.indexOfKey(key)
            if (pos >= 0) list.scrollToPosition(pos)
        }
    }

    /** 绑定置顶的等级卡片与分类计数（不再依赖 RecyclerView header） */
    private fun bindPinnedCard(state: AchievementState) {
        mBinding.achLevelPill.text = state.level.levelText
        // 上方副标题：距离下一级还需多少成就点；满级时退回显示等级名称
        mBinding.achLevelSub.text = if (state.level.nextThreshold == Int.MAX_VALUE) {
            state.level.name
        } else {
            val remaining = (state.level.nextThreshold - state.level.points).coerceAtLeast(0)
            getString(R.string.ach_level_remaining_format, remaining, state.level.level + 1)
        }
        mBinding.achLevelBar.setColors(0x4DFFFFFF.toInt(), Color.WHITE)
        mBinding.achLevelBar.setProgress((state.level.progress * 100).toInt(), 100, animate = false)
        mBinding.achLevelCurrent.text =
            getString(R.string.ach_level_current_format, state.level.points)
        mBinding.achLevelNext.text = if (state.level.nextThreshold == Int.MAX_VALUE) {
            getString(R.string.ach_level_max)
        } else {
            getString(R.string.ach_level_next_format, state.level.nextThreshold)
        }
        mBinding.achListHead.text = AchCat.title(state.currentCategory)
        val count = state.visibleItems.size
        val countStr = count.toString()
        val countText = getString(R.string.ach_list_count_format, count)
        val spannable = SpannableString(countText)
        val numStart = countText.indexOf(countStr)
        if (numStart >= 0) {
            spannable.setSpan(
                ForegroundColorSpan(accent),
                numStart, numStart + countStr.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        mBinding.achListCount.text = spannable
    }

    private fun onTabSelected(cat: String) {
        if (cat == currentCategory) return
        vm.onCategoryPicked(cat)
        list.scrollToPosition(0)
    }

    override fun onClaim(vm: AchieveItemVM) {
        this@AchievementCenterActivity.vm.claim(vm.key)
        AchDialogs.showClaim(this, vm)
    }

    override fun onDetail(vm: AchieveItemVM) {
        AchDialogs.showDetail(this, vm)
    }

    override fun onShare(vm: AchieveItemVM) {
        AchDialogs.shareAchievement(this, vm)
    }

    override fun onPostResume() {
        super.onPostResume()
        // 每次回到成就页面，先把旧版本历史数据回填进成就 KV，再重算补历史漏的成就。
        // 回填是幂等的（一次性标记 + 只增不减），resync 内部异步评估，不阻塞页面。
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { AchievementBackfill.backfillIfNeeded(this@AchievementCenterActivity) }
            engine.resync()
        }
    }

    override fun onStop() {
        super.onStop()
        lifecycleScope.launch { engine.flushNow() }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
