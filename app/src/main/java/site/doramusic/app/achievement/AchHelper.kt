/**
 * File: AchHelper.kt
 * 文件：AchHelper.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Adapter from business events to the achievement engine: converts favorite, play mode, scan-and-add, player background, dark mode, share, locate, shake, seek drag, volume, theme, sleep timer, equalizer and feedback actions into achievement events.
 * 职责：业务事件到成就引擎的适配层：把收藏、播放模式、扫描新增、播放器背景、深色模式、分享、定位、摇一摇、拖动进度、音量、主题、定时暂停、均衡器、反馈等动作转换为对应的成就埋点事件。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import android.content.Context
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.engine.AchievementEngine
import site.doramusic.app.achievement.event.AchieveEvent

/**
 * AchHelper — Core logic / engine.
 * AchHelper — 核心逻辑 / 引擎。
 * Adapter from business events to the achievement engine: converts favorite, play mode, scan-and-add, player background, dark mode, share, locate, shake, seek drag, volume, theme, sleep timer, equalizer and feedback actions into achievement events.
 * 业务事件到成就引擎的适配层：把收藏、播放模式、扫描新增、播放器背景、深色模式、分享、定位、摇一摇、拖动进度、音量、主题、定时暂停、均衡器、反馈等动作转换为对应的成就埋点事件。
 * Main members: EXPLORE_EQUALIZER, EXPLORE_SHAKE, EXPLORE_THEME, EXPLORE_SLEEP, EXPLORE_FAVORITE, EXPLORE_LOCATE, EXPLORE_SEEK, EXPLORE_VOLUME.
 * 主要成员：EXPLORE_EQUALIZER、EXPLORE_SHAKE、EXPLORE_THEME、EXPLORE_SLEEP、EXPLORE_FAVORITE、EXPLORE_LOCATE、EXPLORE_SEEK、EXPLORE_VOLUME。
 */
object AchHelper {

    /**
     * explore equalizer: immutable constant; initialized to "EXPLORE_EQUALIZER".
     * 探索均衡器：不可变常量；初始值为 "EXPLORE_EQUALIZER"。
     */
    const val EXPLORE_EQUALIZER = "EXPLORE_EQUALIZER"

    /**
     * explore shake: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_SHAKE".
     * 探索摇一摇：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_SHAKE"。
     */
    const val EXPLORE_SHAKE = "EXPLORE_SHAKE"

    /**
     * explore theme: immutable constant; initialized to "EXPLORE_THEME".
     * 探索主题：不可变常量；初始值为 "EXPLORE_THEME"。
     */
    const val EXPLORE_THEME = "EXPLORE_THEME"

    /**
     * explore sleep: immutable constant; initialized to "EXPLORE_SLEEP".
     * 探索定时暂停：不可变常量；初始值为 "EXPLORE_SLEEP"。
     */
    const val EXPLORE_SLEEP = "EXPLORE_SLEEP"

    /**
     * explore favorite: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_FAVORITE".
     * 探索收藏：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_FAVORITE"。
     */
    const val EXPLORE_FAVORITE = "EXPLORE_FAVORITE"

    /**
     * explore locate: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_LOCATE".
     * 探索 locate：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_LOCATE"。
     */
    const val EXPLORE_LOCATE = "EXPLORE_LOCATE"

    /**
     * explore seek: immutable constant; initialized to "EXPLORE_SEEK".
     * 探索跳转进度：不可变常量；初始值为 "EXPLORE_SEEK"。
     */
    const val EXPLORE_SEEK = "EXPLORE_SEEK"

    /**
     * explore volume: immutable constant; initialized to "EXPLORE_VOLUME".
     * 探索音量：不可变常量；初始值为 "EXPLORE_VOLUME"。
     */
    const val EXPLORE_VOLUME = "EXPLORE_VOLUME"

    /**
     * explore play mode: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_PLAY_MODE".
     * 探索播放模式：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_PLAY_MODE"。
     */
    const val EXPLORE_PLAY_MODE = "EXPLORE_PLAY_MODE"

    /**
     * explore scan: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_SCAN".
     * 探索扫描：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_SCAN"。
     */
    const val EXPLORE_SCAN = "EXPLORE_SCAN"

    /**
     * explore background: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_BG".
     * 探索背景：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_BG"。
     */
    const val EXPLORE_BG = "EXPLORE_BG"

    /**
     * explore dark: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_DARK".
     * 探索深色模式：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_DARK"。
     */
    const val EXPLORE_DARK = "EXPLORE_DARK"

    /**
     * explore share: used by get, onExplore, onSource; immutable constant; initialized to "EXPLORE_SHARE".
     * 探索分享：被 get、onExplore、onSource 使用；不可变常量；初始值为 "EXPLORE_SHARE"。
     */
    const val EXPLORE_SHARE = "EXPLORE_SHARE"

    /**
     * explore feedback: immutable constant; initialized to "EXPLORE_FEEDBACK".
     * 探索反馈：不可变常量；初始值为 "EXPLORE_FEEDBACK"。
     */
    const val EXPLORE_FEEDBACK = "EXPLORE_FEEDBACK"

    /**
     * explore version: immutable constant; initialized to "EXPLORE_VERSION".
     * 探索版本：不可变常量；初始值为 "EXPLORE_VERSION"。
     */
    const val EXPLORE_VERSION = "EXPLORE_VERSION"

    /**
     * Favorite achievement: counts once only on favorite (0->1); unfavoriting does not count
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param newFavorite new favorite (Int)
     * @param newFavorite new 收藏（Int）
     */
    fun onFavoriteChanged(context: Context, newFavorite: Int) {
        if (newFavorite != 1) return
        AchievementDataSource.get(context).onExplore(EXPLORE_FAVORITE)
        AchievementEngine.get(context).onSource(EXPLORE_FAVORITE)
    }

    /**
     * Switch play mode achievement: one switch suffices (EXPLORE_PLAY_MODE, flag type)
     * 切换播放模式成就：切换一次即可（EXPLORE_PLAY_MODE，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onPlayModeChanged(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_PLAY_MODE)
        AchievementEngine.get(context).onSource(EXPLORE_PLAY_MODE)
    }

    /**
     * Scan-and-add songs achievement: a successful import suffices (EXPLORE_SCAN, flag type)
     * 扫描并添加歌曲成就：成功导入一次即可（EXPLORE_SCAN，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onScanAdded(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SCAN)
        AchievementEngine.get(context).onSource(EXPLORE_SCAN)
    }

    /**
     * Change player background achievement: counts once when a background is selected (EXPLORE_BG, tiers 1/10/100)
     * 更换播放器背景成就：选用一次背景即计数（EXPLORE_BG，档位 1/10/100）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onPlayerBgChanged(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_BG)
        AchievementEngine.get(context).onSource(EXPLORE_BG)
    }

    /**
     * Dark mode achievement: turning it on once suffices (EXPLORE_DARK, flag type)
     * 深色模式成就：开启一次即可（EXPLORE_DARK，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onDarkMode(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_DARK)
        AchievementEngine.get(context).onSource(EXPLORE_DARK)
    }

    /**
     * Share achievement: one share suffices (EXPLORE_SHARE, flag type)
     * 分享成就：分享一次即可（EXPLORE_SHARE，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onShare(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SHARE)
        AchievementEngine.get(context).onSource(EXPLORE_SHARE)
    }

    /**
     * Locate current song achievement: one use suffices (EXPLORE_LOCATE, flag type)
     * 定位当前歌曲成就：使用一次即可（EXPLORE_LOCATE，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onLocate(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_LOCATE)
        AchievementEngine.get(context).onSource(EXPLORE_LOCATE)
    }

    /**
     * Shake-to-skip succeeded: record it and trigger evaluation
     * 摇一摇切歌成功：记录并触发成就评估
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onShake(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SHAKE)
        AchievementEngine.get(context).onSource(EXPLORE_SHAKE)
    }

    /**
     * Dragging playback progress achievement: one drag suffices (EXPLORE_SEEK, flag type)
     * 拖动播放进度成就：拖动一次即可（EXPLORE_SEEK，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onSeek(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SEEK)
        AchievementEngine.get(context).onSource(EXPLORE_SEEK)
    }

    /**
     * Dragging the built-in volume bar achievement: one drag suffices (EXPLORE_VOLUME, flag type)
     * 拖动内置音量条成就：拖动一次即可（EXPLORE_VOLUME，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onVolume(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_VOLUME)
        AchievementEngine.get(context).onSource(EXPLORE_VOLUME)
    }

    /**
     * Change theme color achievement: counts once when a skin is saved and applied (EXPLORE_THEME, tiers 1/10/100)
     * 更换主题配色成就：保存并应用一次皮肤即计数（EXPLORE_THEME，档位 1/10/100）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onThemeChanged(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_THEME)
        AchievementEngine.get(context).onSource(EXPLORE_THEME)
    }

    /**
     * Sleep timer achievement: counts only when a timer is actually started (EXPLORE_SLEEP, tiers 1/10/100)
     * 定时暂停成就：仅在真正启动定时器时计数（EXPLORE_SLEEP，档位 1/10/100）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onSleepTimer(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SLEEP)
        AchievementEngine.get(context).onSource(EXPLORE_SLEEP)
    }

    /**
     * Callback for equalizer.
     * 均衡器的回调。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onEqualizer(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_EQUALIZER)
        AchievementEngine.get(context).onSource(EXPLORE_EQUALIZER)
    }

    /**
     * Feedback achievement: entering the feedback page suffices (EXPLORE_FEEDBACK, flag type)
     * 反馈成就：进入反馈页面一次即可（EXPLORE_FEEDBACK，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onFeedback(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_FEEDBACK)
        AchievementEngine.get(context).onSource(EXPLORE_FEEDBACK)
    }

    /**
     * Check-update achievement: one tap on check update suffices (EXPLORE_VERSION, flag type)
     * 检查更新成就：点击一次检查更新即可（EXPLORE_VERSION，标记型）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onCheckUpdate(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_VERSION)
        AchievementEngine.get(context).onSource(EXPLORE_VERSION)
    }

    /**
     * Callback for song started.
     * 歌曲 started的回调。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onSongStarted(context: Context) {
        AchievementDataSource.get(context).onSongStarted()
        AchievementEngine.get(context).onEvent(AchieveEvent.SONG_STARTED)
    }

    /**
     * Callback for skipped.
     * skipped的回调。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onSkipped(context: Context) {
        AchievementDataSource.get(context).onSkipped()
        AchievementEngine.get(context).onEvent(AchieveEvent.SKIPPED)
    }

    /**
     * Callback for fully played.
     * fully played的回调。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    fun onFullyPlayed(context: Context) {
        AchievementDataSource.get(context).onFullyPlayed()
        AchievementEngine.get(context).onEvent(AchieveEvent.FULLY_PLAYED)
    }
}