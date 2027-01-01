/**
 * File: EarphoneReceiver.kt
 * 文件：EarphoneReceiver.kt
 * Package: site.doramusic.app.receiver
 * 包名：site.doramusic.app.receiver
 * Responsibility: Headset and Bluetooth connection receiver: listens for wired/Bluetooth headset plug events and media buttons, pausing automatically on unplug and toggling speaker state.
 * 职责：耳机与蓝牙连接广播接收器：监听有线/蓝牙耳机插拔与线控按键，拔出时自动暂停播放，并切换扬声器状态。
 * Role: System integration
 * 角色：系统交互
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.receiver

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.ActivityCompat

import site.doramusic.app.R
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.SimpleAudioPlayer

/**
 * Wired and Bluetooth headset state listener.
 * 线控耳机和蓝牙耳机状态监听。
 *
 * Headset and Bluetooth connection receiver: listens for wired/Bluetooth headset plug events and media buttons, pausing automatically on unplug and toggling speaker state.
 * 耳机与蓝牙连接广播接收器：监听有线/蓝牙耳机插拔与线控按键，拔出时自动暂停播放，并切换扬声器状态。
 * Main members: player, onReceive, action, adapter.
 * 主要成员：player、onReceive、action、adapter。
 * Key behavior: Talks to the system or other components via Intent or broadcast; Checks or requests Android runtime permissions; Manages audio focus and audio output routing.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信；检查或申请 Android 运行时权限；管理音频焦点与音频输出路由。
 */
class EarphoneReceiver : BroadcastReceiver() {

    /**
     * player: used by playByRawId; type SimpleAudioPlayer.
     * 播放器：被 playByRawId 使用；类型为 SimpleAudioPlayer。
     */
    private lateinit var player: SimpleAudioPlayer

    /**
     * Callback for receive.
     * 接收的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * - Branches into 10 conditional paths for the different states.
     * - 根据状态分为 10 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (!::player.isInitialized) {
            player = SimpleAudioPlayer(context)
        }
        if (action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
            toggleSpeakerphone(context, true)
            // Only this intent is listened to for headset unplug
            // 只监听拔出耳机使用这个意图
            // Pause playback when the headset is unplugged
            // 耳机拔出时，暂停音乐播放
            player.playFromRawResource(R.raw.earphone)
            pauseMusic()
        } else if (Intent.ACTION_HEADSET_PLUG == action) {
            //            if (intent.hasExtra("state")) {
            //                int state = intent.getIntExtra("state", -1);
            //                if (state == 1) {
            //                    // headset plugged in
            // 插入耳机
            //                } else if (state == 0) {
            //                    // headset unplugged
            // 拔出耳机
            //                    pauseMusic();
            //                }
            //            }
        } else if (BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED == action) {
            val adapter = BluetoothAdapter.getDefaultAdapter()
                ?: // device has no Bluetooth, exiting
                // 设备没有蓝牙，直接退出
                return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && context is Activity &&
                ActivityCompat.checkSelfPermission(context,
                    Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(context, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 0)
                return
            }
            if (BluetoothAdapter.STATE_DISCONNECTED == adapter.getProfileConnectionState(BluetoothProfile.A2DP) ||
                    BluetoothAdapter.STATE_DISCONNECTED == adapter.getProfileConnectionState(BluetoothProfile.HEADSET) ||
                    BluetoothAdapter.STATE_DISCONNECTED == adapter.getProfileConnectionState(BluetoothProfile.HEALTH) ||
                    BluetoothAdapter.STATE_DISCONNECTED == adapter.getProfileConnectionState(BluetoothProfile.GATT)) {
                toggleSpeakerphone(context, true)
                // Bluetooth headset disconnected
                // 蓝牙耳机失去连接
                Handler(Looper.getMainLooper()).postDelayed({
                    player.playFromRawResource(R.raw.bluetooth)
                }, 1000)
                pauseMusic()
            } else if (BluetoothAdapter.STATE_CONNECTED == adapter.getProfileConnectionState(BluetoothProfile.HEADSET) ||
                    BluetoothAdapter.STATE_CONNECTED == adapter.getProfileConnectionState(BluetoothProfile.HEADSET) ||
                    BluetoothAdapter.STATE_CONNECTED == adapter.getProfileConnectionState(BluetoothProfile.HEALTH) ||
                    BluetoothAdapter.STATE_CONNECTED == adapter.getProfileConnectionState(BluetoothProfile.GATT)) {
                // Bluetooth headset connected
                // 蓝牙耳机已连接
            }
        }
    }

    /**
     * Pauses music.
     * 暂停歌曲。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun pauseMusic() {
        MediaManager.pause()
    }

    /**
     * Switch the play mode.
     * 切换播放模式。
     *
     * @param connected
     * 连接状态标志
     *
     * Notes:
     * 说明：
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting fun
     * @return 返回函数
     */
    private fun toggleSpeakerphone(context: Context, connected: Boolean) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.setSpeakerphoneOn(connected)
    }
}

