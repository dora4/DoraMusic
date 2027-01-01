/**
 * File: PlayVideoActivity.kt
 * 文件：PlayVideoActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Video playback page: receives video data, hosts the player view and configures the status/navigation bars with the lifecycle.
 * 职责：视频播放页：接收视频数据并托管播放器视图，处理生命周期与状态栏/导航栏配置。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.Player
import dora.BaseActivity
import dora.firebase.SpmUtils.spmTutorialBegin
import dora.firebase.SpmUtils.spmTutorialComplete
import dora.util.NavigationBarUtils
import dora.util.StatusBarUtils
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.databinding.ActivityPlayVideoBinding
import site.doramusic.app.util.ThemeSelector

/**
 * PlayVideoActivity — UI screen (Activity).
 * PlayVideoActivity — 界面（Activity）。
 * Video playback page: receives video data, hosts the player view and configures the status/navigation bars with the lifecycle.
 * 视频播放页：接收视频数据并托管播放器视图，处理生命周期与状态栏/导航栏配置。
 * Main members: player, videoTitle, videoUrl, getLayoutId, onSetStatusBar, onSetNavigationBar, onGetExtras, initData.
 * 主要成员：player、videoTitle、videoUrl、getLayoutId、onSetStatusBar、onSetNavigationBar、onGetExtras、initData。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
class PlayVideoActivity : BaseActivity<ActivityPlayVideoBinding>() {

    /**
     * player: used by Builder, build, setMediaItem, addListener; initialized to null; type ExoPlayer?.
     * 播放器：被 Builder、build、setMediaItem、addListener 使用；初始值为 null；类型为 ExoPlayer?。
     */
    private var player: ExoPlayer? = null

    /**
     * video title: used by getStringExtra; initialized to null; type String?.
     * video 标题：被 getStringExtra 使用；初始值为 null；类型为 String?。
     */
    private var videoTitle: String? = null

    /**
     * video URL: used by getStringExtra, isNullOrEmpty, fromUri, parse; initialized to null; type String?.
     * video URL：被 getStringExtra、isNullOrEmpty、fromUri、parse 使用；初始值为 null；类型为 String?。
     */
    private var videoUrl: String? = null

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_play_video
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
     * Callback for set navigation bar.
     * 设置 navigation 栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetNavigationBar() {
        super.onSetNavigationBar()
        NavigationBarUtils.setNavigationBarColor(this, Color.BLACK)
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
        videoTitle = intent.getStringExtra(AppConfig.EXTRA_TITLE)
        videoUrl = intent.getStringExtra(AppConfig.EXTRA_URL)
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityPlayVideoBinding)
     * @param binding 绑定（ActivityPlayVideoBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(
        savedInstanceState: Bundle?,
        binding: ActivityPlayVideoBinding
    ) {
        binding.titleBar.title = videoTitle ?: getString(R.string.app_name)
        binding.statusbarPlayVideo.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarPlayVideo)
        ThemeSelector.applyViewThemeStyle(binding.titleBar)
        if (!videoUrl.isNullOrEmpty()) {
            player = ExoPlayer.Builder(this).build()
            binding.videoView.player = player
            player?.setMediaItem(
                MediaItem.fromUri(Uri.parse(videoUrl))
            )
            player?.addListener(object : Player.Listener {

                override fun onPlaybackStateChanged(playbackState: Int) {
                    // Branches by state or type to handle each case
                    // 按状态或类型分支处理不同场景
                    when (playbackState) {
                        Player.STATE_READY -> {
                            spmTutorialBegin()
                        }

                        Player.STATE_ENDED -> {
                            spmTutorialComplete()
                        }
                    }
                }
            })
            player?.prepare()
            player?.play()
        }
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Release the player before the activity is destroyed so its threads stop in time
        // 在 Activity 销毁前释放播放器，及时停止其内部线程
        player?.release()
        player = null
        super.onDestroy()
    }
}