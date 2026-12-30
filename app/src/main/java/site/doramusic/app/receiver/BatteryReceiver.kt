/**
 * File: BatteryReceiver.kt
 * 文件：BatteryReceiver.kt
 * Package: site.doramusic.app.receiver
 * 包名：site.doramusic.app.receiver
 * Responsibility: Battery state broadcast receiver: listens for low-battery alerts and pauses or prompts the user when needed.
 * 职责：电池状态广播接收器：监听低电量提醒并在必要时暂停或提示用户。
 * Role: System integration
 * 角色：系统交互
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

import site.doramusic.app.R
import site.doramusic.app.media.SimpleAudioPlayer

/**
 * Low battery alert.
 * 低电提醒。
 *
 * Battery state broadcast receiver: listens for low-battery alerts and pauses or prompts the user when needed.
 * 电池状态广播接收器：监听低电量提醒并在必要时暂停或提示用户。
 * Main members: player, onReceive.
 * 主要成员：player、onReceive。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
class BatteryReceiver : BroadcastReceiver() {

    /**
     * player: used by playByRawId; initialized to null; type SimpleAudioPlayer?.
     * 播放器：被 playByRawId 使用；初始值为 null；类型为 SimpleAudioPlayer?。
     */
    private var player: SimpleAudioPlayer? = null

    /**
     * Callback for receive.
     * 接收的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onReceive(context: Context, intent: Intent) {
        // Phone battery low
        // 手机电量低
        if (intent.action == "android.intent.action.BATTERY_LOW") {
            if (player == null) {
                player = SimpleAudioPlayer(context)
            }
            // Play the low-battery sound effect
            // 播放电量低的音效
            player!!.playFromRawResource(R.raw.battery)
        }
    }
}

