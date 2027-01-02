/**
 * File: PrefsManager.kt
 * 文件：PrefsManager.kt
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: Central SharedPreferences manager: reads and writes cold-start instant play, auto VPN, shake-to-skip, dark mode, bass boost, file filter thresholds, equalizer preset and decibels, banner switch, keep-awake, exit playback on task removal and skin color.
 * 职责：SharedPreferences 集中管理：读写冷启动秒播/自动连 VPN、摇一摇切歌、深色模式、低音增强、文件过滤阈值、均衡器预设与分贝、Banner 开关、常亮、划掉任务时退出播放与皮肤颜色等偏好。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util

import android.content.Context
import androidx.annotation.ColorInt
import dora.util.SPUtils

/**
 * PrefsManager — Data access / persistence.
 * PrefsManager — 数据访问与持久化。
 * Central SharedPreferences manager: reads and writes cold-start instant play, auto VPN, shake-to-skip, dark mode, bass boost, file filter thresholds, equalizer preset and decibels, banner switch, keep-awake and skin color.
 * SharedPreferences 集中管理：读写冷启动秒播/自动连 VPN、摇一摇切歌、深色模式、低音增强、文件过滤阈值、均衡器预设与分贝、Banner 开关、常亮与皮肤颜色等偏好。
 * Main members: context, isColdLaunchAutoPlay, isColdLaunchAutoConnectVPN, getShakeChangeMusic, getDarkMode, getBassBoost, getFilterSize, getFilterTime.
 * 主要成员：context、isColdLaunchAutoPlay、isColdLaunchAutoConnectVPN、getShakeChangeMusic、getDarkMode、getBassBoost、getFilterSize、getFilterTime。
 * Key behavior: Reads or writes persisted preferences.
 * 关键行为：读写本地持久化偏好设置。
 */
class PrefsManager(val context: Context) {

    /**
     * Checks whether cold launch auto play.
     * 判断是否冷启动启动自动播放。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when cold launch auto play holds
     * @return 当冷启动启动自动播放成立时为 true
     */
    fun isColdLaunchAutoPlay(): Boolean {
        return SPUtils.readBoolean(
            context, PREFS_COLD_LAUNCH_AUTO_PLAY,
            true
        )
    }

    /**
     * Checks whether cold launch auto connect VPN.
     * 判断是否冷启动启动自动连接 VPN。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when cold launch auto connect VPN holds
     * @return 当冷启动启动自动连接 VPN成立时为 true
     */
    fun isColdLaunchAutoConnectVPN(): Boolean {
        return SPUtils.readBoolean(
            context, PREFS_COLD_LAUNCH_AUTO_CONNECT_VPN,
            false
        )
    }

    /**
     * Returns shake change music.
     * 返回摇一摇切换歌曲。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun getShakeToChangeMusic(): Boolean {
        return SPUtils.readBoolean(context, PREFS_SHAKE_CHANGE_MUSIC, true)
    }

    /**
     * Returns dark mode.
     * 返回深色模式模式。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun getDarkMode(): Boolean {
        return SPUtils.readBoolean(context, PREFS_DAY_NIGHT_MODE, false)
    }

    /**
     * Returns bass boost.
     * 返回低音增强增强。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun getBassBoost(): Boolean {
        return SPUtils.readBoolean(context, PREFS_BASS_BOOST_ENABLE, false)
    }

    /**
     * Returns filter size.
     * 返回过滤大小。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun getFilterSize(): Boolean {
        return SPUtils.readBoolean(context, PREFS_FILTER_SIZE, false)
    }

    /**
     * Returns filter time.
     * 返回过滤 time。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun getFilterTime(): Boolean {
        return SPUtils.readBoolean(context, PREFS_FILTER_TIME, false)
    }

    /**
     * Returns equalizer decibels.
     * 返回均衡器分贝。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting string
     * @return 返回string
     */
    fun getEqualizerDecibels(): String {
        return SPUtils.readString(context, PREFS_EQUALIZER_DECIBELS, "")
    }

    /**
     * Currently selected equalizer preset name (off/custom/pop/...); defaults to custom for compatibility with older versions that only stored decibel values
     * 当前选中的均衡器预设名称（off/custom/pop/...）；为兼容仅保存分贝值的旧版本，默认使用 custom
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting string
     * @return 返回string
     */
    fun getEqualizerPreset(): String {
        return SPUtils.readString(context, PREFS_EQUALIZER_PRESET, "custom")
    }

    /**
     * Saves equalizer preset.
     * 保存均衡器 preset。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param preset preset (String)
     * @param preset preset 参数（类型 String）
     */
    fun saveEqualizerPreset(preset: String) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeString(context, PREFS_EQUALIZER_PRESET, preset)
    }

    /**
     * Checks whether banner closed.
     * 判断是否横幅 closed。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when banner closed holds
     * @return 当横幅 closed成立时为 true
     */
    fun isBannerClosed(): Boolean {
        return SPUtils.readBoolean(context, PREFS_CLOSE_BANNER, false)
    }

    /**
     * Checks whether keep on.
     * 判断是否keep on。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when keep on holds
     * @return 当keep on成立时为 true
     */
    fun isKeepScreenOnEnabled(): Boolean {
        return SPUtils.readBoolean(context, PREFS_KEEP_ON, false)
    }

    /**
     * Checks whether playback should exit when the user kills the app from the recent tasks list.
     * 判断划掉任务（杀进程）时是否退出音乐播放。
     * Defaults to false so the service keeps playing in the background.
     * 默认值为 false，即默认不退出进程、继续播放。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return true when exiting playback on task removal is enabled
     * @return 启用杀进程时退出播放时为 true
     */
    fun isExitPlaybackOnTaskRemoved(): Boolean {
        return SPUtils.readBoolean(context, PREFS_EXIT_PLAYBACK_ON_TASK_REMOVED, false)
    }

    /**
     * Saves the exit-playback-on-task-removal switch.
     * 保存杀进程时退出播放开关。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun saveExitPlaybackOnTaskRemoved(flag: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_EXIT_PLAYBACK_ON_TASK_REMOVED, flag)
    }

    /**
     * Returns skin type.
     * 返回皮肤类型。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting int
     * @return 返回int
     */
    fun getSkinType(): Int {
        return SPUtils.readInteger(context, PREFS_SKIN_TYPE, 1)
    }

    /**
     * Returns skin color.
     * 返回皮肤颜色。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting int
     * @return 返回int
     */
    fun getSkinColor(): Int {
        return SPUtils.readInteger(context, PREFS_SKIN_COLOR, 0)
    }

    /**
     * Saves cold launch auto play.
     * 保存冷启动启动自动播放。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun saveColdLaunchAutoPlayPreference(flag: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_COLD_LAUNCH_AUTO_PLAY, flag)
    }

    /**
     * Saves cold launch auto connect VPN.
     * 保存冷启动启动自动连接 VPN。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun saveColdLaunchAutoConnectVpnPreference(flag: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_COLD_LAUNCH_AUTO_CONNECT_VPN, flag)
    }

    /**
     * Saves shake change music.
     * 保存摇一摇切换歌曲。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun saveShakeToChangeMusic(flag: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_SHAKE_CHANGE_MUSIC, flag)
    }

    /**
     * Saves dark mode.
     * 保存深色模式模式。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun saveDarkModePreference(flag: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_DAY_NIGHT_MODE, flag)
    }

    /**
     * Saves bass boost.
     * 保存低音增强增强。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param flag boolean flag
     * @param flag 布尔标志
     */
    fun saveBassBoost(flag: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_BASS_BOOST_ENABLE, flag)
    }

    /**
     * Saves filter size.
     * 保存过滤大小。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param size number of elements
     * @param size 元素数量
     */
    fun saveFilterSizePreference(size: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_FILTER_SIZE, size)
    }

    /**
     * Saves filter time.
     * 保存过滤 time。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param time time value in milliseconds
     * @param time 以毫秒为单位的时间值
     */
    fun saveFilterTimePreference(time: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_FILTER_TIME, time)
    }

    /**
     * Saves equalizer decibels.
     * 保存均衡器分贝。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param decibels decibels collection
     * @param decibels 分贝集合
     */
    fun saveEqualizerDecibels(decibels: IntArray) {
        val sb = StringBuilder()
        for (i in decibels.indices) {
            sb.append(decibels[i])
            if (i != decibels.size - 1) {
                sb.append(",")
            }
        }
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeString(context, PREFS_EQUALIZER_DECIBELS, sb.toString())
    }

    /**
     * Saves banner close.
     * 保存横幅关闭。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param closed closed (Boolean)
     * @param closed closed 参数（类型 Boolean）
     */
    fun saveBannerDismissState(closed: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_CLOSE_BANNER, closed)
    }

    /**
     * Saves keep on.
     * 保存keep on。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param keepOn keep on (Boolean)
     * @param keepOn keep on 参数（类型 Boolean）
     */
    fun saveKeepOnPreference(keepOn: Boolean) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeBoolean(context, PREFS_KEEP_ON, keepOn)
    }

    /**
     * Saves skin type.
     * 保存皮肤类型。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param skinType skin type (Int)
     * @param skinType 皮肤类型（Int）
     */
    fun saveSkinType(skinType: Int) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeInteger(context, PREFS_SKIN_TYPE, skinType)
    }

    /**
     * Saves skin color.
     * 保存皮肤颜色。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param color color value
     * @param color 颜色值
     */
    fun saveSkinColor(@ColorInt color: Int) {
        SPUtils.writeInteger(context, PREFS_SKIN_COLOR, color)
    }

    /**
     * Companion object — Data access / persistence.
     * 伴生对象 — 数据访问与持久化。
     * Central SharedPreferences manager: reads and writes cold-start instant play, auto VPN, shake-to-skip, dark mode, bass boost, file filter thresholds, equalizer preset and decibels, banner switch, keep-awake and skin color.
     * SharedPreferences 集中管理：读写冷启动秒播/自动连 VPN、摇一摇切歌、深色模式、低音增强、文件过滤阈值、均衡器预设与分贝、Banner 开关、常亮与皮肤颜色等偏好。
     * Main members: PREFS_FILTER_SIZE, PREFS_FILTER_TIME, PREFS_COLD_LAUNCH_AUTO_PLAY, PREFS_COLD_LAUNCH_AUTO_CONNECT_VPN, PREFS_SHAKE_CHANGE_MUSIC, PREFS_BASS_BOOST_ENABLE, PREFS_EQUALIZER_DECIBELS, PREFS_EQUALIZER_PRESET.
     * 主要成员：PREFS_FILTER_SIZE、PREFS_FILTER_TIME、PREFS_COLD_LAUNCH_AUTO_PLAY、PREFS_COLD_LAUNCH_AUTO_CONNECT_VPN、PREFS_SHAKE_CHANGE_MUSIC、PREFS_BASS_BOOST_ENABLE、PREFS_EQUALIZER_DECIBELS、PREFS_EQUALIZER_PRESET。
     */
    companion object {

        /**
         * Filter out small files.
         * 过滤小文件。
         */
        const val PREFS_FILTER_SIZE = "prefs_filter_size"

        /**
         * Filter out files with short duration.
         * 过滤时长短的文件。
         */
        const val PREFS_FILTER_TIME = "prefs_filter_time"

        /**
         * Enable auto-play on cold start.
         * 启用冷启动自动播放歌曲。
         */
        const val PREFS_COLD_LAUNCH_AUTO_PLAY = "prefs_auto_play"

        /**
         * Enable automatic VPN connection on cold start.
         * 启用冷启动自动连接VPN。
         */
        const val PREFS_COLD_LAUNCH_AUTO_CONNECT_VPN = "prefs_auto_vpn"

        /**
         * Enable shake-to-skip songs.
         * 启用摇一摇切换歌曲。
         */
        const val PREFS_SHAKE_CHANGE_MUSIC = "prefs_shake"

        /**
         * Enable bass boost.
         * 启用重低音。
         */
        const val PREFS_BASS_BOOST_ENABLE = "prefs_bass_boost_enable"

        /**
         * Bass boost parameters.
         * 重低音参数。
         */
        const val PREFS_EQUALIZER_DECIBELS = "prefs_equalizer_decibels"

        /**
         * Preset type selected in the equalizer.
         * 均衡器选中的预设类型。
         */
        const val PREFS_EQUALIZER_PRESET = "prefs_equalizer_preset"

        /**
         * Dark mode.
         * 深色模式。
         */
        const val PREFS_DAY_NIGHT_MODE = "prefs_day_night_mode"

        /**
         * Banner switch.
         * 横幅开关。
         */
        const val PREFS_CLOSE_BANNER = "prefs_close_banner"

        /**
         * Keep-screen-on switch for the main screen.
         * 保持主界面不息屏开关。
         */
        const val PREFS_KEEP_ON = "prefs_keep_on"

        /**
         * Exit playback when the user kills the app from the recent tasks list. Defaults to false.
         * 划掉任务（杀进程）时退出音乐播放。默认值为 false。
         */
        const val PREFS_EXIT_PLAYBACK_ON_TASK_REMOVED = "prefs_exit_playback_on_task_removed"

        /**
         * Custom color used when the skin type is 0.
         * 皮肤类型为0时的自定义颜色。
         */
        const val PREFS_SKIN_COLOR = "prefs_skin_color"

        /**
         * Skin types:
         * 皮肤类型：
         * 1. First Love Cyan, #04D5D5
         * 1.初恋青，#04D5D5
         * 2. Vitality Orange, #FF6600
         * 2.活力橙，#FF6600
         * 3. Obsidian Black, #292421
         * 3.曜石黑，#292421
         * 4. Leaf Green, #009944
         * 4.叶绿，#009944
         * 5. Pigeon Blood Red, #DB0000
         * 5.鸽血红，#DB0000
         * 6. Sky Blue, #389CFF
         * 6.天蓝，#389CFF
         * 7. Enchanting Purple, #BB86FC
         * 7.魅惑紫，#BB86FC
         * 8. Golden Yellow, #FFD700
         * 8.金黄，#FFD700
         * 9. Girly Pink, #FFC0CB
         * 9.少女粉，#FFC0CB
         * 10. Dark Gold, #C8B245
         * 10.暗金，#C8B245
         */
        const val PREFS_SKIN_TYPE = "prefs_skin_type"
    }
}
