/**
 * File: SettingsActivity.kt
 * 文件：SettingsActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Settings page: configures dark mode, playback behavior, filter thresholds, equalizer, timer and the about entry, persisting changes to PrefsManager.
 * 职责：设置页：集中配置深色模式、播放行为、过滤阈值、均衡器、定时与关于入口，并将变更持久化到 PrefsManager。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatDelegate
import com.alibaba.android.arouter.facade.annotation.Route
import dora.arouter.open
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.firebase.SpmUtils.spmSelectContent
import dora.util.DeepLinkUtils
import dora.util.StatusBarUtils
import dora.widget.DoraBottomMenuDialog
import dora.widget.DoraLoadingDialog
import dora.widget.DoraToggleButton
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_PENDING
import site.doramusic.app.conf.AppConfig.Companion.DISCORD_GROUP_INVITE_CODE
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TITLE
import site.doramusic.app.databinding.ActivitySettingsBinding
import site.doramusic.app.media.MediaManager
import site.doramusic.app.model.Donation
import site.doramusic.app.util.PrefsManager
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import dora.http.DoraHttp.net
import dora.http.DoraHttp.result
import dora.util.ApkUtils
import dora.util.LogUtils
import dora.util.RxBus
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.AppConfig.Companion.CHANNEL_CN
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.event.HomeBannerEvent
import site.doramusic.app.event.RefreshDarkModeEvent
import site.doramusic.app.feedback.FeedbackActivity
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.upgrade.ApkService
import site.doramusic.app.util.ThemeSelector

/**
 * Settings screen.
 * 设置界面。
 */
@Route(path = ARoutePath.ACTIVITY_SETTINGS)
class SettingsActivity : BaseSkinActivity<ActivitySettingsBinding>(), AppConfig, View.OnClickListener {

    /**
     * preferences manager: type PrefsManager.
     * 偏好设置管理器：类型为 PrefsManager。
     */
    private lateinit var prefsManager: PrefsManager

    /**
     * update dialog: initialized to null; type DoraLoadingDialog?.
     * 更新对话框：初始值为 null；类型为 DoraLoadingDialog?。
     */
    private var updateDialog: DoraLoadingDialog? = null

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_settings
    }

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
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivitySettingsBinding)
     * @param binding 绑定（ActivitySettingsBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivitySettingsBinding) {
        binding.statusbarSettings.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight()
        )
        ThemeSelector.applyViewThemeStyle(binding.statusbarSettings)
        ThemeSelector.applyViewThemeStyle(binding.titlebarSettings)
        binding.v = this
        updateDialog = DoraLoadingDialog(this)
        prefsManager = PrefsManager(this)
        val skinThemeColor = ThemeSelector.getThemeColor(this)
        binding.tbSettingsAutoPlay.checkedColor = skinThemeColor
        binding.tbSettingsExitPlaybackOnTaskRemoved.checkedColor = skinThemeColor
        binding.tbSettingsAutoConnectVpn.checkedColor = skinThemeColor
        binding.tbSettingsShake.checkedColor = skinThemeColor
        binding.tbSettingsDarkMode.checkedColor = skinThemeColor
        binding.tbSettingsBassBoost.checkedColor = skinThemeColor
        binding.tbSettingsCloseBanner.checkedColor = skinThemeColor
        binding.tbSettingsKeepAlive.checkedColor = skinThemeColor
        binding.tbSettingsAutoPlay.isChecked = prefsManager.isColdLaunchAutoPlay()
        binding.tbSettingsExitPlaybackOnTaskRemoved.isChecked = prefsManager.isExitPlaybackOnTaskRemoved()
        binding.tbSettingsAutoConnectVpn.isChecked = prefsManager.isColdLaunchAutoConnectVPN()
        binding.tbSettingsShake.isChecked = prefsManager.getShakeToChangeMusic()
        binding.tbSettingsDarkMode.isChecked = prefsManager.getDarkMode()
        binding.tbSettingsBassBoost.isChecked = prefsManager.getBassBoost()
        binding.tbSettingsCloseBanner.isChecked = prefsManager.isBannerClosed()
        binding.tbSettingsKeepAlive.isChecked = prefsManager.isKeepScreenOnEnabled()
        if (DaoFactory.getDao(Donation::class.java).count(
                WhereBuilder.create().addWhereEqualTo(COLUMN_PENDING, true)
        ) > 0) {
            // Show this section only when donation records exist
            // 有捐赠记录才显示此栏
            binding.rlSettingsDonation.visibility = View.VISIBLE
        }
        binding.tbSettingsAutoPlay.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_AUTO_PLAY,
                        mapOf(
                            "enable" to true
                        )
                    )
                    spmSelectContent("打开自动播放开关")
                } else {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_AUTO_PLAY,
                        mapOf(
                            "enable" to false
                        )
                    )
                    spmSelectContent("关闭自动播放开关")
                }
                binding.tbSettingsAutoPlay.isChecked = isChecked
                prefsManager.saveColdLaunchAutoPlayPreference(isChecked)
            }
        })
        binding.tbSettingsExitPlaybackOnTaskRemoved.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    spmSelectContent("打开杀进程时退出播放开关")
                } else {
                    spmSelectContent("关闭杀进程时退出播放开关")
                }
                binding.tbSettingsExitPlaybackOnTaskRemoved.isChecked = isChecked
                prefsManager.saveExitPlaybackOnTaskRemoved(isChecked)
            }
        })
        binding.tbSettingsAutoConnectVpn.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    spmSelectContent("打开自动连接VPN开关")
                } else {
                    spmSelectContent("关闭自动连接VPN开关")
                }
                binding.tbSettingsAutoConnectVpn.isChecked = isChecked
                prefsManager.saveColdLaunchAutoConnectVpnPreference(isChecked)
            }
        })
        binding.tbSettingsShake.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_SHAKING,
                        mapOf("enable" to true)
                    )
                    spmSelectContent("打开摇一摇切歌开关")
                } else {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_SHAKING,
                        mapOf("enable" to false)
                    )
                    spmSelectContent("关闭摇一摇切歌开关")
                }
                binding.tbSettingsShake.isChecked = isChecked
                prefsManager.saveShakeToChangeMusic(isChecked)
            }
        })
        binding.tbSettingsDarkMode.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_DARK_MODE,
                        mapOf("enable" to true)
                    )
                    spmSelectContent("打开深色模式开关")
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                    RxBus.getInstance().post(RefreshDarkModeEvent())
                    // Dark mode achievement: turning it on once suffices
                    // 深色模式成就：打开过一次即达成
                    AchHelper.onDarkMode(this@SettingsActivity)
                } else {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_DARK_MODE,
                        mapOf("enable" to false)
                    )
                    spmSelectContent("关闭深色模式开关")
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                    RxBus.getInstance().post(RefreshDarkModeEvent())
                }
                binding.tbSettingsDarkMode.isChecked = isChecked
                prefsManager.saveDarkModePreference(isChecked)
                this@SettingsActivity.finish()
            }
        })
        binding.tbSettingsBassBoost.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_BASS_BOOST,
                        mapOf("enable" to true)
                    )
                    spmSelectContent("打开重低音开关")
                } else {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_BASS_BOOST,
                        mapOf("enable" to false)
                    )
                    spmSelectContent("关闭重低音开关")
                }
                binding.tbSettingsBassBoost.isChecked = isChecked
                prefsManager.saveBassBoost(isChecked)
                if (isChecked) {
                    MediaManager.setBassBoost(1000)
                } else {
                    MediaManager.setBassBoost(1)
                }
                binding.tbSettingsBassBoost.isChecked = isChecked
            }
        })
        binding.tbSettingsCloseBanner.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    RxBus.getInstance().post(HomeBannerEvent(true))
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_BANNER,
                        mapOf("enable" to false)
                    )
                    spmSelectContent("关闭横幅")
                } else {
                    RxBus.getInstance().post(HomeBannerEvent(false))
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_BANNER,
                        mapOf("enable" to true)
                    )
                    spmSelectContent("开启横幅")
                }
                binding.tbSettingsCloseBanner.isChecked = isChecked
                prefsManager.saveBannerDismissState(isChecked)
            }
        })
        binding.tbSettingsKeepAlive.setOnCheckedChangeListener(object : DoraToggleButton.OnCheckedChangeListener {
            override fun onCheckedChanged(view: DoraToggleButton?, isChecked: Boolean) {
                if (isChecked) {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_KEEPING_SCREEN_ON,
                        mapOf("enable" to true)
                    )
                    spmSelectContent("开启保持屏幕常亮")
                } else {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SWITCH_KEEPING_SCREEN_ON,
                        mapOf("enable" to false)
                    )
                    spmSelectContent("关闭保持屏幕常亮")
                }
                binding.tbSettingsKeepAlive.isChecked = isChecked
                prefsManager.saveKeepOnPreference(isChecked)
            }
        })
    }

    override fun onClick(view: View) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (view.id) {
            R.id.rl_settings_auto_play -> {
                val isChecked = mBinding.tbSettingsAutoPlay.isChecked
                mBinding.tbSettingsAutoPlay.isChecked = !isChecked
                prefsManager.saveColdLaunchAutoPlayPreference(!isChecked)
            }
            R.id.rl_settings_exit_playback_on_task_removed -> {
                val isChecked = mBinding.tbSettingsExitPlaybackOnTaskRemoved.isChecked
                mBinding.tbSettingsExitPlaybackOnTaskRemoved.isChecked = !isChecked
                prefsManager.saveExitPlaybackOnTaskRemoved(!isChecked)
            }
            R.id.rl_settings_auto_connect_vpn -> {
                val isChecked = mBinding.tbSettingsAutoConnectVpn.isChecked
                mBinding.tbSettingsAutoConnectVpn.isChecked = !isChecked
                prefsManager.saveColdLaunchAutoConnectVpnPreference(!isChecked)
            }
            R.id.rl_settings_shake -> {
                val isChecked = mBinding.tbSettingsShake.isChecked
                mBinding.tbSettingsShake.isChecked = !isChecked
                prefsManager.saveShakeToChangeMusic(!isChecked)
            }
            R.id.rl_settings_dark_mode -> {
                val isChecked = mBinding.tbSettingsDarkMode.isChecked
                mBinding.tbSettingsDarkMode.isChecked = !isChecked
                prefsManager.saveDarkModePreference(!isChecked)
            }
            R.id.rl_settings_bass_boost -> {
                val isChecked = mBinding.tbSettingsBassBoost.isChecked
                mBinding.tbSettingsBassBoost.isChecked = !isChecked
                prefsManager.saveBassBoost(!isChecked)
                if (isChecked) {
                    MediaManager.setBassBoost(1000)
                } else {
                    MediaManager.setBassBoost(1)
                }
            }
            R.id.rl_settings_close_banner -> {
                val isChecked = mBinding.tbSettingsCloseBanner.isChecked
                mBinding.tbSettingsCloseBanner.isChecked = !isChecked
                prefsManager.saveBannerDismissState(!isChecked)
            }
            R.id.rl_settings_keep_alive -> {
                val isChecked = mBinding.tbSettingsKeepAlive.isChecked
                mBinding.tbSettingsKeepAlive.isChecked = !isChecked
                prefsManager.saveKeepOnPreference(!isChecked)
            }
            R.id.rl_settings_share -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_SHARE)
                AchHelper.onShare(this@SettingsActivity)
                var shareIntent = Intent(Intent.ACTION_SEND)
                shareIntent.type = "text/plain"
                shareIntent.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_content))
                shareIntent = Intent.createChooser(shareIntent,
                    getString(R.string.select_sharing_method))
                startActivity(shareIntent)
            }
            R.id.rl_settings_feedback -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_WANNA_FEEDBACK)
                AchHelper.onFeedback(this@SettingsActivity)
                val feedbackIntent = Intent(this, FeedbackActivity::class.java)
                startActivity(feedbackIntent)
            }
            R.id.rl_settings_donate -> {
//                if (UserManager.ins?.currentUser == null) {
//                    showLongToast("请先登录")
////                    DoraFund.connectWallet(this)
//                    return
//                }
                val menus = arrayOf(
                    getString(R.string.donation_desc_1),
                    getString(R.string.donation_desc_2),
                    getString(R.string.donation_desc_3)
//                    getString(R.string.disconnect_wallet)
                )
                val dialog = DoraBottomMenuDialog().show(this, menus)
                dialog.setOnMenuClickListener(object : DoraBottomMenuDialog.OnMenuClickListener {
                    override fun onMenuClick(position: Int, menu: String) {
                        dialog.dismiss()
//                        if (position == 3) {
//                            DoraFund.disconnectWallet()
//                            return
//                        }
                        val amount = when (position) {
                            0 -> {
                                0.1
                            }
                            1 -> {
                                1.0
                            }
                            2 -> {
                                10.0
                            }
                            else -> {
                                0.0
                            }
                        }
                        showLongToast("捐赠功能暂时关闭")
//                        DoraFund.pay(this@SettingsActivity,
//                            DORA_FUND_ACCESS_KEY,
//                            DORA_FUND_SECRET_KEY,
//                            getString(R.string.i_want_to_donate),
//                            getString(R.string.donation_speech),
//                            ERC20_ADDRESS,
//                            amount,
//                            null,
//                            object : DoraFund.OrderListener {
//                                override fun onPrintOrder(
//                                    orderId: String,
//                                    chain: Modal.Model.Chain,
//                                    value: Double
//                                ) {
//                                    // save donation info
// 保存捐赠信息
//                                    val donation = Donation(
//                                        orderId = orderId,
//                                        tokenAmount = value,
//                                        tokenSymbol = "POL",
//                                        timestamp = System.currentTimeMillis(),
//                                    )
//                                    DaoFactory.getDao(Donation::class.java).insertAsync(donation)
//                                }
//                            })
                    }
                })
            }
            R.id.rl_settings_donation -> {
                open(ARoutePath.ACTIVITY_DONATION)
            }
            R.id.rl_settings_discord -> {
                DeepLinkUtils.openDiscordGroup(this@SettingsActivity, DISCORD_GROUP_INVITE_CODE)
            }
            R.id.rl_settings_check_update -> {
                AchHelper.onCheckUpdate(this@SettingsActivity)
                net {
                    /**
                     * app info: initialized to result(ApkService::class).
                     * 应用信息：初始值为 result(ApkService::class)。
                     */
                    val appInfo = result(ApkService::class) { checkForAppUpdate(PRODUCT_NAME, CHANNEL_CN) }?.data
                    if (appInfo != null) {
                        val curVerCode = ApkUtils.getVersionCode(this)
                        val curVerName = ApkUtils.getVersionName(this)
                        TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHECK_UPDATE,
                            mapOf("current_version" to curVerName)
                        )
                        if (appInfo.versionCode > curVerCode) {
                            // Update available
                            // 有更新
                            val intent = Intent(Intent.ACTION_VIEW)
                            intent.data = appInfo.downloadUrl.toUri()
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            try {
                                startActivity(intent)
                            } catch (e: ActivityNotFoundException) {
                                // No app can open the download page: show a hint so the user knows why nothing happened
                                // 没有应用能打开下载页：给出提示，让用户知道为何没有反应
                                LogUtils.w("SettingsActivity", "open update download link failed: ${appInfo.downloadUrl}", e)
                                showShortToast(getString(R.string.failed_to_open_link))
                            }
                        } else {
                            showShortToast(getString(R.string.already_latest_version))
                        }
                    }
                }
            }
            R.id.rl_settings_user_protocol -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_DOCUMENT,
                    mapOf("type" to "user protocol")
                )
                open(ARoutePath.ACTIVITY_PROTOCOL) {
                    withString(EXTRA_TITLE, getString(R.string.user_agreement_title))
                }
            }
            R.id.rl_settings_privacy_policy -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_DOCUMENT,
                    mapOf("type" to "privacy policy")
                )
                open(ARoutePath.ACTIVITY_PROTOCOL) {
                    withString(EXTRA_TITLE, getString(R.string.privacy_policy_title))
                }
            }
            R.id.rl_settings_help_center -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_DOCUMENT,
                    mapOf("type" to "help center")
                )
                open(ARoutePath.ACTIVITY_HELP_CENTER)
            }
        }
    }
}
