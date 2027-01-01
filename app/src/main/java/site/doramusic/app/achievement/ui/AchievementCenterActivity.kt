/**
 * File: AchievementCenterActivity.kt
 * 文件：AchievementCenterActivity.kt
 * Package: site.doramusic.app.achievement.ui
 * 包名：site.doramusic.app.achievement.ui
 * Responsibility: Achievement center page: sets up horizontal category tabs, the pinned level card and the achievement list, observes ViewModel state, handles claim, details and share, and flushes on onStop with debounce.
 * 职责：成就中心页面：装配水平分类 Tab、渲染置顶等级卡与成就列表，观察 ViewModel 状态变化并处理领取、详情、分享以及 onStop 时的防抖落库。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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

/**
 * AchievementCenterActivity — UI screen (Activity).
 * AchievementCenterActivity — 界面（Activity）。
 * Achievement center page: sets up horizontal category tabs, the pinned level card and the achievement list, observes ViewModel state, handles claim, details and share, and flushes on onStop with debounce.
 * 成就中心页面：装配水平分类 Tab、渲染置顶等级卡与成就列表，观察 ViewModel 状态变化并处理领取、详情、分享以及 onStop 时的防抖落库。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: EXTRA_FOCUS_KEY, vm, adapter, list, accent, currentCategory, tabKeys, onSetStatusBar.
 * 主要成员：EXTRA_FOCUS_KEY、vm、adapter、list、accent、currentCategory、tabKeys、onSetStatusBar。
 * Key behavior: Updates views or list rendering; Talks to the system or other components via Intent or broadcast.
 * 关键行为：更新视图或列表渲染；通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_ACHIEVEMENT_CENTER)
class AchievementCenterActivity : BaseSkinActivity<ActivityAchievementCenterBinding>(),
    AchievementAdapterCallback {

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * Achievement center page: sets up horizontal category tabs, the pinned level card and the achievement list, observes ViewModel state, handles claim, details and share, and flushes on onStop with debounce.
     * 成就中心页面：装配水平分类 Tab、渲染置顶等级卡与成就列表，观察 ViewModel 状态变化并处理领取、详情、分享以及 onStop 时的防抖落库。
     * Main members: EXTRA_FOCUS_KEY.
     * 主要成员：EXTRA_FOCUS_KEY。
     */
    companion object {

        /**
         * extra focus key: immutable constant; initialized to "extra_focus_key".
         * extra 音频焦点键：不可变常量；初始值为 "extra_focus_key"。
         */
        const val EXTRA_FOCUS_KEY = "extra_focus_key"
    }

    /**
     * ViewModel: used by getStringExtra, setHighlight; type AchievementViewModel by viewModels().
     * vm：被 getStringExtra、setHighlight 使用；类型为 AchievementViewModel by viewModels()。
     */
    private val vm: AchievementViewModel by viewModels()

    /**
     * adapter: type AchievementAdapter.
     * 适配器：类型为 AchievementAdapter。
     */
    private lateinit var adapter: AchievementAdapter

    /**
     * list: type RecyclerView.
     * 列表：类型为 RecyclerView。
     */
    private lateinit var list: RecyclerView

    /**
     * engine: used by get.
     * 引擎：被 get 使用。
     */
    private val engine by lazy { AchievementEngine.get(this) }

    /**
     * accent: used by getThemeColor, setTabTextSelectedColor, setIndicatorColor; initialized to 0; type Int.
     * accent：被 getThemeColor、setTabTextSelectedColor、setIndicatorColor 使用；初始值为 0；类型为 Int。
     */
    private var accent: Int = 0

    /**
     * current category: initialized to AchCat.ALL; type String.
     * 当前 category：初始值为 AchCat.ALL；类型为 String。
     */
    private var currentCategory: String = AchCat.ALL

    /**
     * tab keys: used by getOrNull; initialized to emptyList(); type List<String>.
     * 标签 keys：被 getOrNull 使用；初始值为 emptyList()；类型为 List<String>。
     */
    private var tabKeys: List<String> = emptyList()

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
     * Callback for get extras.
     * 获取 extras的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param action action (String?)
     * @param action 操作（String?）
     * @param bundle data bundle
     * @param bundle 数据 Bundle
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onGetExtras(action: String?, bundle: Bundle?, intent: Intent) {
        intent.getStringExtra(EXTRA_FOCUS_KEY)?.let { vm.setHighlightedText(it) }
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityAchievementCenterBinding)
     * @param binding 绑定（ActivityAchievementCenterBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityAchievementCenterBinding) {
        binding.statusbarAchievement.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                StatusBarUtils.getStatusBarHeight()
            )
        ThemeSelector.applyViewThemeStyle(binding.statusbarAchievement)
        ThemeSelector.applyViewThemeStyle(binding.titlebarAchievement)
        accent = ThemeSelector.getThemeColor(this)
        adapter = AchievementAdapter(accent, this)
        list = binding.achList
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        // Pinned achievement card: the level card + category counts are no longer a list header but bound directly to the Activity's top view
        // 成就卡片置顶固定：等级卡 + 分类计数不再作为列表 header，直接绑定 Activity 顶部视图
        binding.achLevelCard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(accent, accent),
        ).apply { cornerRadius = dp(6f) }
        setupTabLayout(binding)
        observe()
    }

    /**
     * Horizontal category tabs: DoraTabBar (aligned with the player background page), placed below the card
     * 横向分类标签栏：DoraTabBar（与播放器背景页对齐），位于卡片下方
     * @param binding binding (ActivityAchievementCenterBinding)
     * @param binding 绑定（ActivityAchievementCenterBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun setupTabLayout(binding: ActivityAchievementCenterBinding) {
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

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_achievement_center
    }

    /**
     * Handles observe.
     * 观察目标。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun observe() {
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.state.collect { render(it) }
                }
            }
        }
    }

    /**
     * Handles render.
     * 处理render。
     * @param state the state to apply
     * @param state 要设置的状态
     * @return the resulting fun
     * @return 返回函数
     */
    private fun render(state: AchievementState) {
        currentCategory = state.currentCategory
        bindPinnedCard(state)
        adapter.submitList(ArrayList(state.visibleItems))
        state.highlightKey?.let { key ->
            val pos = adapter.indexOfKey(key)
            if (pos >= 0) list.scrollToPosition(pos)
        }
    }

    /**
     * Binds the pinned level card and category counts (no longer relying on a RecyclerView header)
     * 绑定悬浮等级卡片与分类计数（不再依赖 RecyclerView 头部）
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param state the state to apply
     * @param state 要设置的状态
     * @return the resulting fun
     * @return 返回函数
     */
    private fun bindPinnedCard(state: AchievementState) {
        mBinding.achLevelPill.text = state.level.levelText
        // Subtitle above: achievement points needed for the next level; at max level it falls back to the level name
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

    /**
     * Callback for tab selected.
     * 标签选中的的回调。
     * @param cat cat (String)
     * @param cat cat 参数（类型 String）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun onTabSelected(cat: String) {
        if (cat == currentCategory) return
        vm.onCategoryPicked(cat)
        list.scrollToPosition(0)
    }

    /**
     * Callback for claim.
     * 领取的回调。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onClaim(vm: AchieveItemVM) {
        this@AchievementCenterActivity.vm.claim(vm.key)
        AchDialogs.showClaimAchievementDialog(this, vm)
    }

    /**
     * Callback for detail.
     * 详情的回调。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDetail(vm: AchieveItemVM) {
        AchDialogs.showDetailView(this, vm)
    }

    /**
     * Callback for share.
     * 分享的回调。
     * @param vm parameter of type AchieveItemVM
     * @param vm 类型为 AchieveItemVM 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onShare(vm: AchieveItemVM) {
        AchDialogs.shareAchievement(this, vm)
    }

    /**
     * Callback for post resume.
     * 投递恢复的回调。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onPostResume() {
        super.onPostResume()
        // Each time the achievement page is opened, backfill legacy historical data into the achievement KVs, then recompute to recover achievements missed historically.
        // 每次回到成就页面，先把旧版本历史数据回填进成就 KV，再重算补历史漏的成就。
        // Backfill is idempotent (one-shot marker + monotonic); resync evaluates asynchronously inside and does not block the page.
        // 回填是幂等的（一次性标记 + 只增不减），resync 内部异步评估，不阻塞页面。
        lifecycleScope.launch {
            // Switches to the IO dispatcher for disk, database or network work
            // 切换到 IO 调度器执行磁盘、数据库或网络操作
            withContext(Dispatchers.IO) { AchievementBackfill.backfillGalleryDataIfNeeded(this@AchievementCenterActivity) }
            engine.resync()
        }
    }

    /**
     * Callback for stop.
     * 停止的回调。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onStop() {
        super.onStop()
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        lifecycleScope.launch { engine.flushNow() }
    }

    /**
     * Handles dp.
     * 处理dp。
     * @param value new value
     * @param value 新值
     * @return the resulting float
     * @return 返回float
     */
    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
