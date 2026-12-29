/**
 * File: DeviceInfoProvider.kt
 * 文件：DeviceInfoProvider.kt
 * Package: site.doramusic.app.feedback
 * 包名：site.doramusic.app.feedback
 * Responsibility: Feedback device info collector: gathers device model, system version and app version into DeviceInfo submitted with feedback for troubleshooting.
 * 职责：反馈模块设备信息采集：收集机型、系统版本、应用版本等 DeviceInfo，随用户反馈一并提交便于排查。
 * Role: Utility helpers
 * 角色：工具类
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.feedback

import android.os.Build
import dora.util.ApkUtils

/**
 * DeviceInfoProvider — Utility helpers.
 * DeviceInfoProvider — 工具类。
 * Feedback device info collector: gathers device model, system version and app version into DeviceInfo submitted with feedback for troubleshooting.
 * 反馈模块设备信息采集：收集机型、系统版本、应用版本等 DeviceInfo，随用户反馈一并提交便于排查。
 * Main members: brand, model, manufacturer, os, osVersion, sdkInt, appVersion, collect.
 * 主要成员：brand、model、manufacturer、os、osVersion、sdkInt、appVersion、collect。
 */
object DeviceInfoProvider {

    /**
     * DeviceInfo — Utility helpers.
     * DeviceInfo — 工具类。
     * Feedback device info collector: gathers device model, system version and app version into DeviceInfo submitted with feedback for troubleshooting.
     * 反馈模块设备信息采集：收集机型、系统版本、应用版本等 DeviceInfo，随用户反馈一并提交便于排查。
     * Main members: brand, model, manufacturer, os, osVersion, sdkInt, appVersion.
     * 主要成员：brand、model、manufacturer、os、osVersion、sdkInt、appVersion。
     */
    data class DeviceInfo(
        val brand: String,
        val model: String,
        val manufacturer: String,
        val os: String,
        val osVersion: String,
        val sdkInt: Int,
        val appVersion: String
    )

    /**
     * Handles collect.
     * 收集目标。
     * @return the resulting device info
     * @return 返回设备信息
     */
    fun collect(): DeviceInfo {
        return DeviceInfo(
            brand = Build.BRAND ?: "",
            model = Build.MODEL ?: "",
            manufacturer = Build.MANUFACTURER ?: "",
            os = "Android",
            osVersion = Build.VERSION.RELEASE ?: "",
            sdkInt = Build.VERSION.SDK_INT,
            appVersion = ApkUtils.getVersionName()
        )
    }
}
