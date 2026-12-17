package site.doramusic.app.achievement

import android.content.Context
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.engine.AchievementEngine
import site.doramusic.app.achievement.event.AchieveEvent

object AchHelper {

    const val EXPLORE_EQUALIZER = "EXPLORE_EQUALIZER"
    const val EXPLORE_SHAKE = "EXPLORE_SHAKE"
    const val EXPLORE_THEME = "EXPLORE_THEME"
    const val EXPLORE_SLEEP = "EXPLORE_SLEEP"
    const val EXPLORE_FAVORITE = "EXPLORE_FAVORITE"
    const val EXPLORE_LOCATE = "EXPLORE_LOCATE"
    const val EXPLORE_SEEK = "EXPLORE_SEEK"
    const val EXPLORE_VOLUME = "EXPLORE_VOLUME"
    const val EXPLORE_PLAY_MODE = "EXPLORE_PLAY_MODE"
    const val EXPLORE_SCAN = "EXPLORE_SCAN"
    const val EXPLORE_BG = "EXPLORE_BG"
    const val EXPLORE_DARK = "EXPLORE_DARK"
    const val EXPLORE_SHARE = "EXPLORE_SHARE"
    const val EXPLORE_FEEDBACK = "EXPLORE_FEEDBACK"
    const val EXPLORE_VERSION = "EXPLORE_VERSION"

    /** 收藏成就：仅收藏(0→1)时计一次；取消收藏不计 */
    fun onFavoriteChanged(context: Context, newFavorite: Int) {
        if (newFavorite != 1) return
        AchievementDataSource.get(context).onExplore(EXPLORE_FAVORITE)
        AchievementEngine.get(context).onSource(EXPLORE_FAVORITE)
    }

    /** 切换播放模式成就：用过一次即达成（EXPLORE_PLAY_MODE，flag 型） */
    fun onPlayModeChanged(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_PLAY_MODE)
        AchievementEngine.get(context).onSource(EXPLORE_PLAY_MODE)
    }

    /** 扫描并添加歌曲成就：成功入库即达成（EXPLORE_SCAN，flag 型） */
    fun onScanAdded(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SCAN)
        AchievementEngine.get(context).onSource(EXPLORE_SCAN)
    }

    /** 更换播放页背景成就：成功选中一张背景即计一次（EXPLORE_BG，1/10/100 计次） */
    fun onPlayerBgChanged(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_BG)
        AchievementEngine.get(context).onSource(EXPLORE_BG)
    }

    /** 深色模式成就：打开过一次即达成（EXPLORE_DARK，flag 型） */
    fun onDarkMode(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_DARK)
        AchievementEngine.get(context).onSource(EXPLORE_DARK)
    }

    /** 分享成就：用过一次分享即达成（EXPLORE_SHARE，flag 型） */
    fun onShare(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SHARE)
        AchievementEngine.get(context).onSource(EXPLORE_SHARE)
    }

    /** 定位当前歌曲成就：用过一次即达成（EXPLORE_LOCATE，flag 型） */
    fun onLocateAchievement(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_LOCATE)
        AchievementEngine.get(context).onSource(EXPLORE_LOCATE)
    }

    /** 摇一摇换歌成功：记账 + 触发评估 */
    fun onShakeAchievement(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SHAKE)
        AchievementEngine.get(context).onSource(EXPLORE_SHAKE)
    }

    /** 拖拽播放进度成就：用过一次即达成（EXPLORE_SEEK，flag 型） */
    fun onSeek(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SEEK)
        AchievementEngine.get(context).onSource(EXPLORE_SEEK)
    }

    /** 拖拽内置音量条成就：用过一次即达成（EXPLORE_VOLUME，flag 型） */
    fun onVolume(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_VOLUME)
        AchievementEngine.get(context).onSource(EXPLORE_VOLUME)
    }

    /** 更换主题色成就：保存并真正换肤时记一次（EXPLORE_THEME，1/10/100 三档计次） */
    fun onThemeAchievement(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_THEME)
        AchievementEngine.get(context).onSource(EXPLORE_THEME)
    }

    /** 睡眠定时成就：真正开启定时才记一次（EXPLORE_SLEEP，1/10/100 三档计次） */
    fun onSleepAchievement(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_SLEEP)
        AchievementEngine.get(context).onSource(EXPLORE_SLEEP)
    }

    fun onEqualizer(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_EQUALIZER)
        AchievementEngine.get(context).onSource(EXPLORE_EQUALIZER)
    }

    /** 反馈成就：进入反馈页即达成（EXPLORE_FEEDBACK，flag 型） */
    fun onFeedback(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_FEEDBACK)
        AchievementEngine.get(context).onSource(EXPLORE_FEEDBACK)
    }

    /** 检测更新成就：点过一次检查更新即达成（EXPLORE_VERSION，flag 型） */
    fun onCheckUpdate(context: Context) {
        AchievementDataSource.get(context).onExplore(EXPLORE_VERSION)
        AchievementEngine.get(context).onSource(EXPLORE_VERSION)
    }

    fun onSongStarted(context: Context) {
        AchievementDataSource.get(context).onSongStarted()
        AchievementEngine.get(context).onEvent(AchieveEvent.SONG_STARTED)
    }

    fun onSkipped(context: Context) {
        AchievementDataSource.get(context).onSkipped()
        AchievementEngine.get(context).onEvent(AchieveEvent.SKIPPED)
    }

    fun onFullyPlayed(context: Context) {
        AchievementDataSource.get(context).onFullyPlayed()
        AchievementEngine.get(context).onEvent(AchieveEvent.FULLY_PLAYED)
    }
}