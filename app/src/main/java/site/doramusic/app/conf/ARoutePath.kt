/**
 * File: ARoutePath.kt
 * 文件：ARoutePath.kt
 * Package: site.doramusic.app.conf
 * 包名：site.doramusic.app.conf
 * Responsibility: ARouter route path table: declares the route of every Activity in one place so route strings stay out of call sites.
 * 职责：ARouter 路由路径常量表：集中声明各 Activity 的路由地址，避免路由字符串散落各处。
 * Role: Configuration constants
 * 角色：配置常量
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.conf

/**
 * ARoutePath — Configuration constants.
 * ARoutePath — 配置常量。
 * ARouter route path table: declares the route of every Activity in one place so route strings stay out of call sites.
 * ARouter 路由路径常量表：集中声明各 Activity 的路由地址，避免路由字符串散落各处。
 * Main members: GROUP_APP, ACTIVITY_MAIN, ACTIVITY_EQUALIZER, ACTIVITY_SETTINGS, ACTIVITY_SPLASH, ACTIVITY_COLOR_PICKER, ACTIVITY_PROTOCOL, ACTIVITY_HELP_CENTER.
 * 主要成员：GROUP_APP、ACTIVITY_MAIN、ACTIVITY_EQUALIZER、ACTIVITY_SETTINGS、ACTIVITY_SPLASH、ACTIVITY_COLOR_PICKER、ACTIVITY_PROTOCOL、ACTIVITY_HELP_CENTER。
 */
interface ARoutePath {

    /**
     * Companion object — Configuration constants.
     * 伴生对象 — 配置常量。
     * ARouter route path table: declares the route of every Activity in one place so route strings stay out of call sites.
     * ARouter 路由路径常量表：集中声明各 Activity 的路由地址，避免路由字符串散落各处。
     * Main members: GROUP_APP, ACTIVITY_MAIN, ACTIVITY_EQUALIZER, ACTIVITY_SETTINGS, ACTIVITY_SPLASH, ACTIVITY_COLOR_PICKER, ACTIVITY_PROTOCOL, ACTIVITY_HELP_CENTER.
     * 主要成员：GROUP_APP、ACTIVITY_MAIN、ACTIVITY_EQUALIZER、ACTIVITY_SETTINGS、ACTIVITY_SPLASH、ACTIVITY_COLOR_PICKER、ACTIVITY_PROTOCOL、ACTIVITY_HELP_CENTER。
     */
    companion object {

        /**
         * group app: immutable constant; initialized to "/app/ui/activity".
         * group 应用：不可变常量；初始值为 "/app/ui/activity"。
         */
        private const val GROUP_APP = "/app/ui/activity"

        /**
         * activity main: immutable constant; initialized to "$GROUP_APP/MainActivity".
         * 页面 main：不可变常量；初始值为 "$GROUP_APP/MainActivity"。
         */
        const val ACTIVITY_MAIN = "$GROUP_APP/MainActivity"

        /**
         * activity equalizer: immutable constant; initialized to "$GROUP_APP/EqualizerActivity".
         * 页面均衡器：不可变常量；初始值为 "$GROUP_APP/EqualizerActivity"。
         */
        const val ACTIVITY_EQUALIZER = "$GROUP_APP/EqualizerActivity"

        /**
         * activity settings: immutable constant; initialized to "$GROUP_APP/SettingsActivity".
         * 页面 settings：不可变常量；初始值为 "$GROUP_APP/SettingsActivity"。
         */
        const val ACTIVITY_SETTINGS = "$GROUP_APP/SettingsActivity"

        /**
         * activity splash: immutable constant; initialized to "$GROUP_APP/SplashActivity".
         * 页面 splash：不可变常量；初始值为 "$GROUP_APP/SplashActivity"。
         */
        const val ACTIVITY_SPLASH = "$GROUP_APP/SplashActivity"

        /**
         * activity color picker: immutable constant; initialized to "$GROUP_APP/ColorPickerActivity".
         * 页面颜色 picker：不可变常量；初始值为 "$GROUP_APP/ColorPickerActivity"。
         */
        const val ACTIVITY_COLOR_PICKER = "$GROUP_APP/ColorPickerActivity"

        /**
         * activity protocol: immutable constant; initialized to "$GROUP_APP/ProtocolActivity".
         * 页面协议：不可变常量；初始值为 "$GROUP_APP/ProtocolActivity"。
         */
        const val ACTIVITY_PROTOCOL = "$GROUP_APP/ProtocolActivity"

        /**
         * activity help center: immutable constant; initialized to "$GROUP_APP/HelpCenterActivity".
         * 页面帮助 center：不可变常量；初始值为 "$GROUP_APP/HelpCenterActivity"。
         */
        const val ACTIVITY_HELP_CENTER = "$GROUP_APP/HelpCenterActivity"

        /**
         * activity achievement center: immutable constant; initialized to "$GROUP_APP/AchievementCenterActivity".
         * 页面成就 center：不可变常量；初始值为 "$GROUP_APP/AchievementCenterActivity"。
         */
        const val ACTIVITY_ACHIEVEMENT_CENTER = "$GROUP_APP/AchievementCenterActivity"

        /**
         * activity browser: immutable constant; initialized to "$GROUP_APP/BrowserActivity".
         * 页面浏览器：不可变常量；初始值为 "$GROUP_APP/BrowserActivity"。
         */
        const val ACTIVITY_BROWSER = "$GROUP_APP/BrowserActivity"

        /**
         * activity donation: immutable constant; initialized to "$GROUP_APP/DonationActivity".
         * 页面捐赠：不可变常量；初始值为 "$GROUP_APP/DonationActivity"。
         */
        const val ACTIVITY_DONATION = "$GROUP_APP/DonationActivity"

        /**
         * activity chat room: immutable constant; initialized to "$GROUP_APP/ChatRoomActivity".
         * 页面聊天 room：不可变常量；初始值为 "$GROUP_APP/ChatRoomActivity"。
         */
        const val ACTIVITY_CHAT_ROOM = "$GROUP_APP/ChatRoomActivity"

        /**
         * activity gallery list: immutable constant; initialized to "$GROUP_APP/GalleryListActivity".
         * 页面图鉴列表：不可变常量；初始值为 "$GROUP_APP/GalleryListActivity"。
         */
        const val ACTIVITY_GALLERY_LIST = "$GROUP_APP/GalleryListActivity"

        /**
         * activity draw card: immutable constant; initialized to "$GROUP_APP/DrawCardActivity".
         * 页面抽卡卡片：不可变常量；初始值为 "$GROUP_APP/DrawCardActivity"。
         */
        const val ACTIVITY_DRAW_CARD = "$GROUP_APP/DrawCardActivity"

        /**
         * activity player background select: immutable constant; initialized to "$GROUP_APP/PlayerBgSelectActivity".
         * 页面播放器背景选择：不可变常量；初始值为 "$GROUP_APP/PlayerBgSelectActivity"。
         */
        const val ACTIVITY_PLAYER_BG_SELECT = "$GROUP_APP/PlayerBgSelectActivity"

        /**
         * activity quiz: immutable constant; initialized to "$GROUP_APP/GuessingActivity".
         * 页面竞猜：不可变常量；初始值为 "$GROUP_APP/GuessingActivity"。
         */
        const val ACTIVITY_GUESSING = "$GROUP_APP/GuessingActivity"

        /**
         * activity quiz rank: immutable constant; initialized to "$GROUP_APP/GuessingRankActivity".
         * 页面竞猜排行：不可变常量；初始值为 "$GROUP_APP/GuessingRankActivity"。
         */
        const val ACTIVITY_GUESSING_RANK = "$GROUP_APP/GuessingRankActivity"

        /**
         * activity quiz reward: immutable constant; initialized to "$GROUP_APP/GuessingRewardActivity".
         * 页面竞猜奖励：不可变常量；初始值为 "$GROUP_APP/GuessingRewardActivity"。
         */
        const val ACTIVITY_GUESSING_REWARD = "$GROUP_APP/GuessingRewardActivity"
        
        /**
         * activity scan music: immutable constant; initialized to "$GROUP_APP/ScanMusicActivity".
         * 页面扫描歌曲：不可变常量；初始值为 "$GROUP_APP/ScanMusicActivity"。
         */
        const val ACTIVITY_SCAN_MUSIC = "$GROUP_APP/ScanMusicActivity"
    }
}
