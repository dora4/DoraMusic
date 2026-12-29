/**
 * File: EventType.kt
 * 文件：EventType.kt
 * Package: site.doramusic.app.track
 * 包名：site.doramusic.app.track
 * Responsibility: Analytics event constants and parameter reference: defines all event codes (launch, play, skip, check-in, gacha, achievements and more) and their parameter conventions.
 * 职责：埋点事件常量与参数说明表：集中定义启动、播放、切歌、签到、抽卡、成就等全部事件码及其参数约定。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.track

/**
 * Analytics event.
 * 埋点事件。
 *
 * Analytics event constants and parameter reference: defines all event codes (launch, play, skip, check-in, gacha, achievements and more) and their parameter conventions.
 * 埋点事件常量与参数说明表：集中定义启动、播放、切歌、签到、抽卡、成就等全部事件码及其参数约定。
 * Main members: EVENT_TYPE_LAUNCH, EVENT_TYPE_DAILY_CHECK_IN, EVENT_TYPE_AD_EXPOSURE, EVENT_TYPE_CLICK_AD, EVENT_TYPE_MUSIC_LIST, EVENT_TYPE_LETTER_VIEW, EVENT_TYPE_CLICK_MUSIC_ITEM, EVENT_TYPE_LONG_CLICK_MUSIC_ITEM.
 * 主要成员：EVENT_TYPE_LAUNCH、EVENT_TYPE_DAILY_CHECK_IN、EVENT_TYPE_AD_EXPOSURE、EVENT_TYPE_CLICK_AD、EVENT_TYPE_MUSIC_LIST、EVENT_TYPE_LETTER_VIEW、EVENT_TYPE_CLICK_MUSIC_ITEM、EVENT_TYPE_LONG_CLICK_MUSIC_ITEM。
 */
interface EventType {

    /**
     * Companion object — Event definition.
     * 伴生对象 — 事件定义。
     * Analytics event constants and parameter reference: defines all event codes (launch, play, skip, check-in, gacha, achievements and more) and their parameter conventions.
     * 埋点事件常量与参数说明表：集中定义启动、播放、切歌、签到、抽卡、成就等全部事件码及其参数约定。
     * Main members: EVENT_TYPE_LAUNCH, EVENT_TYPE_DAILY_CHECK_IN, EVENT_TYPE_AD_EXPOSURE, EVENT_TYPE_CLICK_AD, EVENT_TYPE_MUSIC_LIST, EVENT_TYPE_LETTER_VIEW, EVENT_TYPE_CLICK_MUSIC_ITEM, EVENT_TYPE_LONG_CLICK_MUSIC_ITEM.
     * 主要成员：EVENT_TYPE_LAUNCH、EVENT_TYPE_DAILY_CHECK_IN、EVENT_TYPE_AD_EXPOSURE、EVENT_TYPE_CLICK_AD、EVENT_TYPE_MUSIC_LIST、EVENT_TYPE_LETTER_VIEW、EVENT_TYPE_CLICK_MUSIC_ITEM、EVENT_TYPE_LONG_CLICK_MUSIC_ITEM。
     */
    companion object {

        /**
         * App launch (warm start; reaching the main screen counts).
         * 启动APP（热启动，进入主界面就算）。
         *
         * Parameter: source, direct - launcher, notification - notification bar
         * 参数：source，direct - 桌面，notification - 通知栏
         */
        const val EVENT_TYPE_LAUNCH = "launch"

        /**
         * Daily check-in.
         * 每日签到。
         *
         * Parameter: points, points earned by checking in
         * 参数：points，签到获得的积分
         */
        const val EVENT_TYPE_DAILY_CHECK_IN = "daily_check_in"

        /**
         * Banner ad impression.
         * 横幅广告曝光。
         */
        const val EVENT_TYPE_AD_EXPOSURE = "ad_exposure"

        /**
         * Tap the banner ad.
         * 点击横幅广告。
         *
         * Parameter: detail_url, the web page to open
         * 参数：detail_url，打开的网页
         */
        const val EVENT_TYPE_CLICK_AD = "click_ad"

        /**
         * Enter the song list.
         * 进入歌曲列表。
         *
         * Parameter: source
         * 参数：source
         */
        const val EVENT_TYPE_MUSIC_LIST = "music_list"

        /**
         * Alphabet navigation.
         * 字母导航。
         *
         * Parameter: source
         * 参数：source
         */
        const val EVENT_TYPE_LETTER_VIEW = "letter_view"

        /**
         * Tap a song row to play it.
         * 点击歌曲条目进行播放。
         *
         * Parameter: source
         * 参数：source
         */
        const val EVENT_TYPE_CLICK_MUSIC_ITEM = "click_music_item"

        /**
         * Show the context menu on long-pressing a song row.
         * 长按歌曲条目弹窗操作菜单。
         *
         * Parameter: source
         * 参数：source
         */
        const val EVENT_TYPE_LONG_CLICK_MUSIC_ITEM = "long_click_music_item"

        /**
         * Copy the song name.
         * 复制歌曲名称。
         */
        const val EVENT_TYPE_COPY_MUSIC_NAME = "copy_music_name"

        /**
         * Remove songs from the song list.
         * 从歌曲列表移除歌曲。
         */
        const val EVENT_TYPE_REMOVE_MUSIC = "remove_music"

        /**
         * Wants to use the timed pause.
         * 想要使用定时暂停。
         */
        const val EVENT_TYPE_SLEEP_TIMER_POPUP = "sleep_timer_popup"

        /**
         * Select the timed-pause duration and start the countdown.
         * 定时暂停时间选择并开始计时。
         *
         * Parameter: minutes, countdown in minutes
         * 参数：minutes，倒计时分钟数
         */
        const val EVENT_TYPE_START_SLEEP_TIMER = "start_sleep_timer"

        /**
         * Increase the timed-pause duration.
         * 定时暂停增加时间。
         */
        const val EVENT_TYPE_INCREASE_SLEEP_TIMER = "increase_sleep_timer"

        /**
         * Decrease the timed-pause duration.
         * 定时暂停减少时间。
         */
        const val EVENT_TYPE_DECREASE_SLEEP_TIMER = "decrease_sleep_timer"

        /**
         * Cancel the timed pause.
         * 取消定时暂停。
         */
        const val EVENT_TYPE_CANCEL_SLEEP_TIMER = "cancel_sleep_timer"

        /**
         * Open the sidebar.
         * 打开侧边栏。
         */
        const val EVENT_TYPE_SLIDING_DRAWER = "sliding_drawer"

        /**
         * Open the scan songs screen.
         * 打开扫描歌曲界面。
         */
        const val EVENT_TYPE_WANNA_SCAN_MUSIC = "wanna_scan_music"

        /**
         * Tap the scan songs button.
         * 点击扫描歌曲按钮。
         */
        const val EVENT_TYPE_SCAN_MUSIC = "scan_music"

        /**
         * Wants to open the chat room screen.
         * 想要打开聊天室界面。
         */
        const val EVENT_TYPE_WANNA_CHAT_ROOM = "wanna_chat_room"

        /**
         * Open the chat room screen.
         * 打开聊天室界面。
         */
        const val EVENT_TYPE_CHAT_ROOM = "chat_room"

        /**
         * Open my gallery screen.
         * 打开我的图鉴界面。
         */
        const val EVENT_TYPE_GALLERY = "gallery"

        /**
         * Open my achievements screen.
         * 打开我的成就界面。
         */
        const val EVENT_TYPE_ACHIEVEMENT_CENTER = "achievement_center"

        /**
         * Open the probability disclosure.
         * 打开概率公示。
         */
        const val EVENT_TYPE_SHOW_PROBABILITY = "show_probability"

        /**
         * Open the skin screen.
         * 打开换肤界面。
         */
        const val EVENT_TYPE_SELECT_THEME_COLOR = "select_theme_color"

        /**
         * Change skin.
         * 换肤。
         *
         * Parameters:
         * 参数：
         * skin_type, custom - user-defined, or another enum value
         * skin_type，custom - 自定义，或其他枚举
         * color, the color from the system enum, used only when skin_type is not custom
         * color，系统枚举的颜色，仅skin_type不为custom时使用
         * select_color, the chosen color, used only when skin_type is custom
         * select_color，选择的颜色，仅skin_type为custom时使用
         */
        const val EVENT_TYPE_CHANGE_SKIN = "change_skin"

        /**
         * Open the change-background screen.
         * 打开更换背景界面。
         */
        const val EVENT_TYPE_SELECT_PLAYER_BG = "select_player_bg"

        /**
         * Change the background.
         * 更换背景。
         *
         * Parameter: id, background ID
         * 参数：id，背景ID
         */
        const val EVENT_TYPE_CHANGE_BG = "change_bg"

        /**
         * Open the equalizer screen.
         * 打开均衡器界面。
         */
        const val EVENT_TYPE_EQUALIZER = "equalizer"

        /**
         * Turn the equalizer off.
         * 关闭均衡器。
         */
        const val EVENT_TYPE_CLOSE_EQUALIZER = "close_equalizer"

        /**
         * Use the equalizer.
         * 使用均衡器。
         *
         * Parameter: type, equalizer type
         * 参数：type，均衡器的类型
         */
        const val EVENT_TYPE_USE_EQUALIZER = "use_equalizer"

        /**
         * Open the settings screen.
         * 打开设置界面。
         */
        const val EVENT_TYPE_SETTINGS = "settings"

        /**
         * Show the quick playlist.
         * 显示快捷播放列表。
         */
        const val EVENT_TYPE_QUICK_PLAYLIST = "quick_playlist"

        /**
         * Switch the play mode.
         * 切换播放模式。
         *
         * Parameters:
         * 参数：
         * source, player - player, quick - quick playlist
         * source，player - 播放器，quick - 快捷播放列表
         * from, the current play mode
         * from，当前播放模式
         * to, the target play mode
         * to，想要改变的播放模式
         */
        const val EVENT_TYPE_CHANGE_PLAY_MODE = "change_play_mode"

        /**
         * Locate the current song.
         * 定位当前歌曲。
         *
         * Parameter: source, currently only quick - quick playlist
         * 参数：source，当前只有一个quick - 快捷播放列表
         */
        const val EVENT_TYPE_LOCATE_CURRENT = "locate_current"

        /**
         * Open the playback control screen.
         * 打开播放控制界面。
         */
        const val EVENT_TYPE_PLAYER = "player"

        /**
         * Open the playback control screen.
         * 打开播放控制界面。
         */
        @Deprecated("")
        const val EVENT_TYPE_OPEN_PLAYER = "open_player"

        /**
         * Close the playback control screen.
         * 关闭播放控制界面。
         */
        @Deprecated("")
        const val EVENT_TYPE_CLOSE_PLAYER = "close_player"

        /**
         * Favorite songs.
         * 收藏歌曲。
         *
         * Parameter: source, notification - notification bar, player - player
         * 参数：source，notification - 通知栏，player - 播放器
         */
        const val EVENT_TYPE_STAR_MUSIC = "star_music"

        /**
         * Remove the song from favorites.
         * 取消收藏歌曲。
         *
         * Parameter: source, notification - notification bar, player - player
         * 参数：source，notification - 通知栏，player - 播放器
         */
        const val EVENT_TYPE_UNSTAR_MUSIC = "unstar_music"

        /**
         * Drag the playback seek bar (call on drag end, not frequently).
         * 拖拽播放进度条（拖拽结束时调用，不要频繁调用）。
         *
         * Parameter: source, currently only player - the player
         * 参数：source，当前只有一个player - 播放器
         */
        const val EVENT_TYPE_SEEK_MUSIC_PROGRESS_BAR = "seek_music_progress_bar"

        /**
         * Drag the volume seek bar (call on drag end, not frequently).
         * 拖拽音量调节进度条（拖拽结束时调用，不要频繁调用）。
         *
         * Parameters:
         * 参数：
         * source, currently only player - the player
         * source，当前只有一个player - 播放器
         * volume, current volume
         * volume，当前音量
         * max_volume, maximum volume
         * max_volume，最大音量
         */
        const val EVENT_TYPE_SEEK_VOLUME_PROGRESS_BAR = "seek_volume_progress_bar"

        /**
         * Show the volume seek bar.
         * 显示音量调节进度条。
         *
         * Parameter: source, currently only player - the player
         * 参数：source，当前只有一个player - 播放器
         */
        const val EVENT_TYPE_VOLUME_PROGRESS_BAR = "volume_progress_bar"

        /**
         * Entered the feedback screen.
         * 进入了反馈界面。
         */
        const val EVENT_TYPE_WANNA_FEEDBACK = "wanna_feedback"

        /**
         * Submitted feedback.
         * 提交了反馈信息。
         */
        const val EVENT_TYPE_FEEDBACK = "feedback"

        /**
         * Play music.
         * 播放音乐。
         */
        @Deprecated("使用 EVENT_TYPE_PLAY_FINISH_COMPLETE 和 EVENT_TYPE_PLAY_FINISH_PARTIAL替换")
        const val EVENT_TYPE_PLAY_MUSIC = "play_music"

        /**
         * Pause music.
         * 暂停音乐。
         */
        @Deprecated("使用 EVENT_TYPE_PLAY_FINISH_COMPLETE 和 EVENT_TYPE_PLAY_FINISH_PARTIAL替换")
        const val EVENT_TYPE_PAUSE_MUSIC = "pause_music"

        /**
         * Listen to a whole song (playback completion callback onCompletion).
         * 完整听完一首歌（播放结束回调onCompletion）。
         *
         * Parameter: played_ms, how many milliseconds were played
         * 参数: played_ms，播放了多少毫秒
         */
        const val EVENT_TYPE_PLAY_FINISH_COMPLETE = "play_finish_complete"

        /**
         * Songs not fully heard (ended midway by skipping / stopping / losing focus).
         * 未听完歌曲（切歌/停止/失去焦点等中途结束）。
         *
         * Parameter: played_ms, how many milliseconds were played
         * 参数: played_ms，播放了多少毫秒
         */
        const val EVENT_TYPE_PLAY_FINISH_PARTIAL = "play_finish_partial"

        /**
         * Open the login page.
         * 打开登录页面。
         */
        const val EVENT_TYPE_WANNA_SIGN_IN = "wanna_sign_in"

        /**
         * Log out.
         * 注销登录。
         */
        const val EVENT_TYPE_SIGN_OUT = "sign_out"

        /**
         * Add music by tapping the add-music button on the scan screen.
         * 在扫描歌曲界面点击添加音乐按钮添加音乐。
         *
         * Parameter: count, number of songs to add
         * 参数：count，将要添加的歌曲数量
         */
        const val EVENT_TYPE_ADD_MUSIC = "add_music"

        /**
         * Enter the gallery gacha screen.
         * 进入图鉴抽卡界面。
         */
        const val EVENT_TYPE_WANNA_DRAW_CARD = "wanna_draw_card"

        /**
         * Complete a gallery.
         * 完成图鉴。
         */
        const val EVENT_TYPE_COMPLETE_GALLERY = "complete_gallery"

        /**
         * Check for version updates.
         * 检测版本更新。
         *
         * Parameter: current_version, the version before the user updated
         * 参数：current_version，用户更新之前的版本
         */
        const val EVENT_TYPE_CHECK_UPDATE = "check_update"

        /**
         * Toggle auto-play.
         * 切换自动播放开关。
         */
        const val EVENT_TYPE_SWITCH_AUTO_PLAY = "switch_auto_play"

        /**
         * Toggle the shake-to-skip switch.
         * 切换摇一摇开关。
         */
        const val EVENT_TYPE_SWITCH_SHAKING = "switch_shaking"

        /**
         * Toggle dark mode.
         * 切换深色模式开关。
         */
        const val EVENT_TYPE_SWITCH_DARK_MODE = "switch_dark_mode"

        /**
         * Toggle bass boost.
         * 切换重低音开关。
         */
        const val EVENT_TYPE_SWITCH_BASS_BOOST = "switch_bass_boost"

        /**
         * Toggle the banner switch (inverted).
         * 切换横幅开关（反过来）。
         */
        const val EVENT_TYPE_SWITCH_BANNER = "switch_banner"

        /**
         * Keep the screen on.
         * 保持屏幕常亮。
         */
        const val EVENT_TYPE_SWITCH_KEEPING_SCREEN_ON = "switch_keeping_screen_on"

        /**
         * Quiz.
         * 竞猜。
         */
        const val EVENT_TYPE_GUESSING = "guessing"

        /**
         * Share with friends.
         * 分享给好友。
         */
        const val EVENT_TYPE_SHARE = "share"

        /**
         * View the user agreement, privacy policy or similar text.
         * 查看用户协议或隐私政策等文案。
         *
         * Parameter: type, user protocol - user agreement, privacy policy - privacy policy
         * 参数：type，user protocol - 用户协议，privacy policy - 隐私政策
         */
        const val EVENT_TYPE_DOCUMENT = "document"

        /**
         * Proxy playback.
         * 代理播放。
         *
         * Parameter: type, file - local file, nfc - NFC tag
         * 参数：type，file - 本地文件，nfc - NFC标签
         */
        const val EVENT_TYPE_PROXY_PLAYBACK = "proxy_playback"
    }
}