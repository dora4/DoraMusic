/**
 * File: ScanMusicActivity.kt
 * 文件：ScanMusicActivity.kt
 * Package: site.doramusic.app.search
 * 包名：site.doramusic.app.search
 * Responsibility: Local song scan entry Activity: hosts ScanMusicFragment and configures the status bar and title bar.
 * 职责：本地歌曲扫描入口 Activity：承载 ScanMusicFragment 并提供状态栏与标题栏配置。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.search

import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import com.alibaba.android.arouter.facade.annotation.Route
import dora.BaseActivity
import dora.util.StatusBarUtils
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityScanMusicBinding
import site.doramusic.app.util.ThemeSelector

/**
 * ScanMusicActivity — UI screen (Activity).
 * ScanMusicActivity — 界面（Activity）。
 * Local song scan entry Activity: hosts ScanMusicFragment and configures the status bar and title bar.
 * 本地歌曲扫描入口 Activity：承载 ScanMusicFragment 并提供状态栏与标题栏配置。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: getLayoutId, onSetStatusBar, getEmbeddedFragmentContainerId, initData.
 * 主要成员：getLayoutId、onSetStatusBar、getEmbeddedFragmentContainerId、initData。
 */
@Route(path = ARoutePath.ACTIVITY_SCAN_MUSIC)
class ScanMusicActivity : BaseActivity<ActivityScanMusicBinding>() {

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_scan_music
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
     * Returns embedded fragment container ID.
     * 返回embedded Fragment container ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getEmbeddedFragmentContainerId(): Int {
        return R.id.container
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityScanMusicBinding)
     * @param binding 绑定（ActivityScanMusicBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityScanMusicBinding) {
        binding.statusbarScanMusic.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight()
        )
        ThemeSelector.applyViewThemeStyle(binding.statusbarScanMusic)
        ThemeSelector.applyViewThemeStyle(binding.titlebarScanMusic)
        addFragment(ScanMusicFragment())
    }
}