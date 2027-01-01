/**
 * File: PlayerBgSelectActivity.kt
 * 文件：PlayerBgSelectActivity.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Player background selection page: shows the background grid, applies unlock rules, selects/resets backgrounds, updates the column count on rotation and releases resources.
 * 职责：播放器背景选择页：展示背景网格、处理解锁判断、选择/重置背景、响应屏幕旋转更新列数与资源释放。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.content.res.Configuration
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.lifecycleScope
import com.alibaba.android.arouter.facade.annotation.Route
import dora.BaseActivity
import dora.util.SPUtils
import dora.util.StatusBarUtils
import dora.widget.DoraDoubleButtonDialog
import dora.widget.DoraTitleBar
import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.databinding.ActivityPlayerBgSelectBinding
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.MusicTimer
import site.doramusic.app.util.ThemeSelector

/**
 * PlayerBgSelectActivity — UI screen (Activity).
 * PlayerBgSelectActivity — 界面（Activity）。
 * Player background selection page: shows the background grid, applies unlock rules, selects/resets backgrounds, updates the column count on rotation and releases resources.
 * 播放器背景选择页：展示背景网格、处理解锁判断、选择/重置背景、响应屏幕旋转更新列数与资源释放。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: useViewPager2, galleryBgFragment, mallBgFragment, systemBgFragment, tabStrategy, selectedBackground, getLayoutId, onSetStatusBar.
 * 主要成员：useViewPager2、galleryBgFragment、mallBgFragment、systemBgFragment、tabStrategy、selectedBackground、getLayoutId、onSetStatusBar。
 */
@Route(path = ARoutePath.ACTIVITY_PLAYER_BG_SELECT)
class PlayerBgSelectActivity :
    BaseActivity<ActivityPlayerBgSelectBinding>(), AppConfig {

    /**
     * use view pager 2: initialized to false.
     * use 视图 pager2：初始值为 false。
     */
    // Toggle the switch
    // 切换开关
    private val useViewPager2 = false
    // private val useViewPager2 = true

    /**
     * gallery background fragment: used by toMutableList; type BackgroundListFragment.
     * 图鉴背景 Fragment：被 toMutableList 使用；类型为 BackgroundListFragment。
     */
    private lateinit var galleryBgFragment: BackgroundListFragment

    /**
     * mall background fragment: used by toMutableList; type BackgroundListFragment.
     * mall 背景 Fragment：被 toMutableList 使用；类型为 BackgroundListFragment。
     */
    private lateinit var mallBgFragment: BackgroundListFragment

    /**
     * system background fragment: used by toMutableList; type BackgroundListFragment.
     * system 背景 Fragment：被 toMutableList 使用；类型为 BackgroundListFragment。
     */
    private lateinit var systemBgFragment: BackgroundListFragment

    /**
     * tab strategy: type TabRenderStrategy.
     * 标签 strategy：类型为 TabRenderStrategy。
     */
    private lateinit var tabStrategy: TabRenderStrategy

    /**
     * selected background: used by getSelectedBgId; initialized to PlayerBgManager.DEFAULT_BACKGROUND; type String.
     * 选中的背景：被 getSelectedBgId 使用；初始值为 PlayerBgManager.DEFAULT_BACKGROUND；类型为 String。
     */
    private var selectedBackground: String = PlayerBgManager.DEFAULT_BACKGROUND

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int = R.layout.activity_player_bg_select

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
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityPlayerBgSelectBinding)
     * @param binding 绑定（ActivityPlayerBgSelectBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(
        savedInstanceState: Bundle?,
        binding: ActivityPlayerBgSelectBinding
    ) {
        binding.statusbarPlayerBgSelect.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                StatusBarUtils.getStatusBarHeight()
            )
        ThemeSelector.applyViewThemeStyle(binding.statusbarPlayerBgSelect)
        ThemeSelector.applyViewThemeStyle(binding.titlebarPlayerBgSelect)
        binding.titlebarPlayerBgSelect
            .addMenuButton(
                R.drawable.ic_clear_bg,
                resources.getDimension(R.dimen.title_bar_icon_size).toInt()
            )
            .setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

                override fun onIconBackClick(icon: AppCompatImageView) {
                    finish()
                }

                override fun onIconMenuClick(
                    position: Int,
                    icon: AppCompatImageView
                ) {
                    resetBackground()
                }
            })
        binding.tabBar?.setTabTextSelectedColor(ThemeSelector.getThemeColor(this))
        binding.tabBar?.setIndicatorColor(ThemeSelector.getThemeColor(this))
        selectedBackground = PlayerBgManager.getSelectedBackgroundId(this)
        val galleryBgList = PlayerBgFactory.createGalleryBackgroundItems(this)
        val mallBgList = PlayerBgFactory.createMallBackgroundItems(this)
        val systemBgList = PlayerBgFactory.createSystemBackgroundItems(this)
        galleryBgFragment = BackgroundListFragment(galleryBgList.toMutableList()) {
            selectBackground(it)
        }
        mallBgFragment = BackgroundListFragment(mallBgList.toMutableList()) {
            selectBackground(it)
        }
        systemBgFragment = BackgroundListFragment(systemBgList.toMutableList()) {
            selectBackground(it)
        }
        val fragmentList = listOf(galleryBgFragment, mallBgFragment, systemBgFragment)
        val tabTitles = arrayListOf(
            getString(R.string.tab_title_bg_gallery),
            getString(R.string.tab_title_bg_mall),
            getString(R.string.tab_title_bg_system)
        )
        binding.tabBar?.setTextTabs(tabTitles)
        // Pick the strategy from the switch instead of a long if-else block
        // 根据开关选择策略，不再写大段if-else内部逻辑
        tabStrategy = if (useViewPager2) {
            ViewPager2TabStrategy(this)
        } else {
            FragmentTabStrategy(this)
        }
        tabStrategy.initTab(binding, tabTitles, fragmentList)
    }

    /**
     * Screen rotation updates the column count dynamically; delegated to the policy.
     * 屏幕旋转，动态更新列数。交给策略处理。
     *
     * @param newConfig new config (Configuration)
     * @param newConfig new 配置（Configuration）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        tabStrategy.onConfigurationChanged()
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Release the tab strategy before the activity is destroyed
        // 在 Activity 销毁前释放 Tab 策略
        if (::tabStrategy.isInitialized) {
            tabStrategy.release()
        }
        super.onDestroy()
    }

    /**
     * Choose a background.
     * 选择背景。
     *
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param background background (PlayerBackground)
     * @param background 背景（PlayerBackground）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun selectBackground(background: PlayerBackground) {
        val isUnlocked = isBackgroundUnlocked(background)
        // Store background, locked: go through the purchase/redeem flow
        // 商城背景、未解锁：走购买兑换流程
        if (background.bgType == PlayerBackground.BACKGROUND_TYPE_MALL && !isUnlocked) {
            val costPoints = background.price
            val totalPoints = PointsManager.getTotalPoints()
            if (totalPoints < costPoints) {
                showShortToast(getString(R.string.bg_mall_not_enough_note))
                return
            }
            val skinThemeColor = ThemeSelector.getThemeColor(this)
            DoraDoubleButtonDialog(this, object : DoraDoubleButtonDialog.DialogListener {
                override fun onConfirm(eventType: String) {
                    PointsManager.addPoints(PointsSource.EXCHANGE.desc, -costPoints, background.name)
                    // Mark the store background as unlocked
                    // 标记商城背景解锁
                    SPUtils.writeBoolean(this@PlayerBgSelectActivity, background.id, true)
                    // Purchase succeeded, background selected
                    // 购买成功，选中背景
                    selectBackground(background)
                    showShortToast(getString(R.string.bg_mall_buy_success, background.name))
                }

                override fun onCancel(eventType: String) {}
            }).show(BUY_MALL_BG,
                getString(R.string.bg_mall_buy_confirm, background.name, costPoints)
            ) { themeColor(skinThemeColor) }
            return
        }
        if (!isUnlocked) {
            if (background.bgType == PlayerBackground.BACKGROUND_TYPE_SYSTEM) {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_BG,
                    mapOf("id" to background.id)
                )
                val totalMin = SPUtils.readInteger(this, MusicTimer.KEY_TOTAL_PLAY_MINUTES, 0)
                val needMin = getSystemBgRequireMinutes(background.id)
                val remain = (needMin - totalMin).coerceAtLeast(1)
                showShortToast(getString(R.string.bg_system_need_minutes, remain))
            } else {
                showShortToast(getString(R.string.background_not_unlocked))
            }
            return
        }
        selectedBackground = background.id
        PlayerBgManager.selectBackground(this, background.id)
        AchHelper.onPlayerBgChanged(this)
        galleryBgFragment.updateSelectId(selectedBackground)
        mallBgFragment.updateSelectId(selectedBackground)
        systemBgFragment.updateSelectId(selectedBackground)
        showShortToast(getString(R.string.background_selected, background.name))
    }

    /**
     * Clear the current background and restore the default.
     * 清空当前背景，恢复默认背景。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun resetBackground() {
        selectedBackground = PlayerBgManager.DEFAULT_BACKGROUND
        PlayerBgManager.selectBackground(this, PlayerBgManager.DEFAULT_BACKGROUND)
        galleryBgFragment.updateSelectId(PlayerBgManager.DEFAULT_BACKGROUND)
        mallBgFragment.updateSelectId(PlayerBgManager.DEFAULT_BACKGROUND)
        systemBgFragment.updateSelectId(PlayerBgManager.DEFAULT_BACKGROUND)
        showShortToast(getString(R.string.background_reset))
    }

    /**
     * Checks whether background unlocked.
     * 判断是否背景已解锁。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param background background (PlayerBackground)
     * @param background 背景（PlayerBackground）
     * @return true when background unlocked holds
     * @return 当背景已解锁成立时为 true
     */
    private fun isBackgroundUnlocked(background: PlayerBackground): Boolean {
        return when (background.bgType) {
            PlayerBackground.BACKGROUND_TYPE_SYSTEM -> {
                val totalMinutes = SPUtils.readInteger(this, MusicTimer.KEY_TOTAL_PLAY_MINUTES, 0)
                val needMinutes = getSystemBgRequireMinutes(background.id)
                totalMinutes >= needMinutes
            }
            PlayerBackground.BACKGROUND_TYPE_GALLERY,
            PlayerBackground.BACKGROUND_TYPE_MALL -> {
                // Reads or writes user preferences for persistence
                // 读写用户偏好设置以持久化配置
                SPUtils.readBoolean(this, background.id, false)
            }
            else -> false
        }
    }

    /**
     * Get the listening minutes required for the system background.
     * 获取系统背景需要的听歌分钟。
     *
     * @param bgId background ID (String)
     * @param bgId 背景 ID（String）
     * @return the resulting int
     * @return 返回int
     */
    private fun getSystemBgRequireMinutes(bgId: String): Int {
        return when (bgId) {
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_1 -> 1
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_2 -> 10
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_3 -> 60
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_4 -> 120
            else -> Int.MAX_VALUE
        }
    }

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * Player background selection page: shows the background grid, applies unlock rules, selects/resets backgrounds, updates the column count on rotation and releases resources.
     * 播放器背景选择页：展示背景网格、处理解锁判断、选择/重置背景、响应屏幕旋转更新列数与资源释放。
     * Main members: BUY_MALL_BG.
     * 主要成员：BUY_MALL_BG。
     */
    companion object {

        /**
         * buy mall background: immutable constant; initialized to "buy_mall_bg".
         * buy mall 背景：不可变常量；初始值为 "buy_mall_bg"。
         */
        // Purchase dialog marker
        // 购买弹窗标记
        const val BUY_MALL_BG = "buy_mall_bg"
    }
}
