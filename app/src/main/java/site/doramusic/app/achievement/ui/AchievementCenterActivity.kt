package site.doramusic.app.achievement.ui

import android.content.Intent
import android.os.Bundle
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
import kotlinx.coroutines.launch
import site.doramusic.app.R
import site.doramusic.app.achievement.AchievementState
import site.doramusic.app.achievement.AchievementUnlockPresenter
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
    private var currentCategory: String = "all"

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
        observe()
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
        val items = ArrayList<AchListItem>(state.visibleItems.size + 1)
        items += AchListItem.Header(
            level = state.level,
            tabs = state.tabs,
            cat = state.currentCategory,
            count = state.visibleItems.size,
        )
        state.visibleItems.forEach { items += AchListItem.Item(it) }
        adapter.submitList(items)
        state.highlightKey?.let { key ->
            val pos = adapter.indexOfKey(key)
            if (pos >= 0) list.scrollToPosition(pos)
        }
    }

    override fun onTabSelected(cat: String) {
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

    override fun onPostResume() {
        super.onPostResume()
        // 每次回到成就页面，重算一次，补历史漏的成就
        lifecycleScope.launch {
            engine.resync()
        }
    }

    override fun onStop() {
        super.onStop()
        lifecycleScope.launch { engine.flushNow() }
    }
}
