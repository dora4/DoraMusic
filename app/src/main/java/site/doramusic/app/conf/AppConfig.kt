/**
 * File: AppConfig.kt
 * 文件：AppConfig.kt
 * Package: site.doramusic.app.conf
 * 包名：site.doramusic.app.conf
 * Responsibility: Global app configuration constants: copyright and product info, HTTP endpoints, service actions, play modes, preference keys and business thresholds.
 * 职责：应用全局常量配置：版权与产品信息、HTTP 服务地址、服务 Action、播放模式、偏好键及各类业务阈值集中定义。
 * Role: Configuration constants
 * 角色：配置常量
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.conf

import android.net.Uri
import dora.util.IoUtils
import java.util.Calendar

/**
 * AppConfig — Configuration constants.
 * AppConfig — 配置常量。
 * Global app configuration constants: copyright and product info, HTTP endpoints, service actions, play modes, preference keys and business thresholds.
 * 应用全局常量配置：版权与产品信息、HTTP 服务地址、服务 Action、播放模式、偏好键及各类业务阈值集中定义。
 * Main members: APP_NAME, PRODUCT_NAME, APP_PACKAGE_NAME, ALBUM_TEXT, APP_SLOGAN, COPY_RIGHT, CONNECT_TIMEOUT, READ_TIMEOUT.
 * 主要成员：APP_NAME、PRODUCT_NAME、APP_PACKAGE_NAME、ALBUM_TEXT、APP_SLOGAN、COPY_RIGHT、CONNECT_TIMEOUT、READ_TIMEOUT。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
interface AppConfig {

    /**
     * Companion object — Configuration constants.
     * 伴生对象 — 配置常量。
     * Global app configuration constants: copyright and product info, HTTP endpoints, service actions, play modes, preference keys and business thresholds.
     * 应用全局常量配置：版权与产品信息、HTTP 服务地址、服务 Action、播放模式、偏好键及各类业务阈值集中定义。
     * Main members: APP_NAME, PRODUCT_NAME, APP_PACKAGE_NAME, ALBUM_TEXT, APP_SLOGAN, COPY_RIGHT, CONNECT_TIMEOUT, READ_TIMEOUT.
     * 主要成员：APP_NAME、PRODUCT_NAME、APP_PACKAGE_NAME、ALBUM_TEXT、APP_SLOGAN、COPY_RIGHT、CONNECT_TIMEOUT、READ_TIMEOUT。
     * Key behavior: Talks to the system or other components via Intent or broadcast.
     * 关键行为：通过 Intent 或广播与系统及其他组件通信。
     */
    companion object {

        /**
         * app name: immutable constant; initialized to "Dora Music".
         * 应用名称：不可变常量；初始值为 "Dora Music"。
         */
        // Product and copyright
        // 产品和版权
        const val APP_NAME = "Dora Music"

        /**
         * product name: immutable constant; initialized to "doramusic".
         * product 名称：不可变常量；初始值为 "doramusic"。
         */
        const val PRODUCT_NAME = "doramusic"

        /**
         * app package name: immutable constant; initialized to "site.doramusic.app".
         * 应用包名名称：不可变常量；初始值为 "site.doramusic.app"。
         */
        const val APP_PACKAGE_NAME = "site.doramusic.app"

        /**
         * album text: immutable constant; holds a localized text value.
         * 专辑文本：不可变常量；保存本地化文本。
         */
        const val ALBUM_TEXT = "效率和专注神器，生产力工具"

        /**
         * app slogan: immutable constant; holds a localized text value.
         * 应用 slogan：不可变常量；保存本地化文本。
         */
        const val APP_SLOGAN = "版权所有，侵权必究"

        /**
         * Holds the current copy right.
         * 保存当前的copy right。
         */
        val COPY_RIGHT = "doramusic ©2023~${Calendar.getInstance().get(Calendar.YEAR)}"

        /**
         * connect timeout: immutable constant; initialized to 3L.
         * 连接超时：不可变常量；初始值为 3L。
         */
        // HTTP settings
        // Http设置
        const val CONNECT_TIMEOUT = 3L

        /**
         * read timeout: immutable constant; initialized to 3L.
         * 读取超时：不可变常量；初始值为 3L。
         */
        const val READ_TIMEOUT = 3L

        /**
         * URL domain: immutable constant; initialized to "http://doramusic.site".
         * URL domain：不可变常量；初始值为 "http://doramusic.site"。
         */
        // Domain, shown only in the wallet, not validated; any value is fine
        // 域名，仅展示在钱包，不校验，随便写
        const val URL_DOMAIN = "http://doramusic.site"

        /**
         * URL common API: immutable constant; initialized to "http://dorachat.com:9696/api/".
         * URL common 接口：不可变常量；初始值为 "http://dorachat.com:9696/api/"。
         */
        const val URL_COMMON_API = "http://dorachat.com:9696/api/"

        /**
         * URL file server: immutable constant; initialized to "http://dorachat.com:9999".
         * URL 文件 server：不可变常量；初始值为 "http://dorachat.com:9999"。
         */
        const val URL_FILE_SERVER = "http://dorachat.com:9999"

        /**
         * URL auth server: immutable constant; initialized to URL_COMMON_API.
         * URL 鉴权 server：不可变常量；初始值为 URL_COMMON_API。
         */
        const val URL_AUTH_SERVER = URL_COMMON_API

        /**
         * URL chat server: immutable constant; initialized to URL_COMMON_API.
         * URL 聊天 server：不可变常量；初始值为 URL_COMMON_API。
         */
        const val URL_CHAT_SERVER = URL_COMMON_API

        /**
         * URL ad server: immutable constant; initialized to URL_COMMON_API.
         * URL 广告 server：不可变常量；初始值为 URL_COMMON_API。
         */
        const val URL_AD_SERVER = URL_COMMON_API

        /**
         * URL feedback server: immutable constant; initialized to URL_COMMON_API.
         * URL 反馈 server：不可变常量；初始值为 URL_COMMON_API。
         */
        const val URL_FEEDBACK_SERVER = URL_COMMON_API

        /**
         * URL apk server: immutable constant; initialized to URL_COMMON_API.
         * URL apk server：不可变常量；初始值为 URL_COMMON_API。
         */
        const val URL_APK_SERVER = URL_COMMON_API

        /**
         * URL sys message server: immutable constant; initialized to URL_COMMON_API.
         * URL sys 消息 server：不可变常量；初始值为 URL_COMMON_API。
         */
        const val URL_SYS_MSG_SERVER = URL_COMMON_API

        /**
         * System message push.
         * 系统消息推送。
         */
        val URL_WS_SYS_MSG =
            "ws://dorachat.com:9696/api/ws/sysmsg?productName=${Uri.encode(PRODUCT_NAME)}"

        /**
         * Holds the current URL WebSocket chat.
         * 保存当前的URL WebSocket 聊天。
         */
        val URL_WS_CHAT =
            "ws://dorachat.com:9696/api/ws/chat?partitionId=${Uri.encode(PRODUCT_NAME)}"

        /**
         * dora fund access key: immutable constant; initialized to "vs42INhGWDnq".
         * Dora fund access 键：不可变常量；初始值为 "vs42INhGWDnq"。
         */
        // api key (unused)
        // api key（没有使用到）
        const val DORA_FUND_ACCESS_KEY = "vs42INhGWDnq"

        /**
         * dora fund secret key: immutable constant; initialized to "".
         * Dora fund 密钥键：不可变常量；初始值为 ""。
         */
        // api secret (unused)
        // api secret（没有使用到）
        const val DORA_FUND_SECRET_KEY = ""

        /**
         * discord group invite code: immutable constant; initialized to "HUx8dDSZaP".
         * discord group invite 代码：不可变常量；初始值为 "HUx8dDSZaP"。
         */
        const val DISCORD_GROUP_INVITE_CODE = "HUx8dDSZaP"

        /**
         * media service: immutable constant.
         * 媒体服务：不可变常量。
         */
        // Intent & Action
        // Intent 与 Action
        const val MEDIA_SERVICE = "site.doramusic.app.service.MEDIA_SERVICE"

        /**
         * action previous: immutable constant; initialized to "site.doramusic.app.intent.ACTION_PREV".
         * 操作上一首：不可变常量；初始值为 "site.doramusic.app.intent.ACTION_PREV"。
         */
        const val ACTION_PREV = "site.doramusic.app.intent.ACTION_PREV"

        /**
         * action next: immutable constant; initialized to "site.doramusic.app.intent.ACTION_NEXT".
         * 操作下一首：不可变常量；初始值为 "site.doramusic.app.intent.ACTION_NEXT"。
         */
        const val ACTION_NEXT = "site.doramusic.app.intent.ACTION_NEXT"

        /**
         * action favorite: immutable constant.
         * 操作收藏：不可变常量。
         */
        const val ACTION_FAVORITE = "site.doramusic.app.intent.ACTION_FAVORITE"

        /**
         * action pause resume: immutable constant.
         * 操作暂停恢复：不可变常量。
         */
        const val ACTION_PAUSE_RESUME = "site.doramusic.app.intent.ACTION_PAUSE_RESUME"

        /**
         * extra is playing: immutable constant; initialized to "isPlaying".
         * extra 判断播放中：不可变常量；初始值为 "isPlaying"。
         */
        const val EXTRA_IS_PLAYING = "isPlaying"

        /**
         * extra title: immutable constant; initialized to "title".
         * extra 标题：不可变常量；初始值为 "title"。
         */
        const val EXTRA_TITLE = "title"

        /**
         * extra URL: immutable constant; initialized to "url".
         * extra URL：不可变常量；初始值为 "url"。
         */
        const val EXTRA_URL = "url"

        /**
         * extra URI: immutable constant; initialized to "uri".
         * extra URI：不可变常量；初始值为 "uri"。
         */
        const val EXTRA_URI = "uri"

        /**
         * extra erc 20: immutable constant; initialized to "erc20".
         * extra erc20：不可变常量；初始值为 "erc20"。
         */
        const val EXTRA_ERC20 = "erc20"
    
        /**
         * extra user ID: immutable constant; initialized to "userId".
         * extra 用户 ID：不可变常量；初始值为 "userId"。
         */
        const val EXTRA_USER_ID = "userId"

        /**
         * extra token: immutable constant; initialized to "token".
         * extra 令牌：不可变常量；初始值为 "token"。
         */
        const val EXTRA_TOKEN = "token"

        /**
         * log path: immutable constant; initialized to "DoraMusic/log".
         * 日志路径：不可变常量；初始值为 "DoraMusic/log"。
         */
        // Folder related
        // 文件夹相关
        const val LOG_PATH = "DoraMusic/log"

        /**
         * folder log: initialized to IoUtils.getSdRoot() + "/$LOG_PATH".
         * 文件夹日志：初始值为 IoUtils.getSdRoot() + "/$LOG_PATH"。
         */
        val FOLDER_LOG = IoUtils.getSdRoot() + "/$LOG_PATH" // log directory

        /**
         * folder lyric: initialized to IoUtils.getSdRoot() + "/DoraMusic/lrc".
         * 文件夹歌词：初始值为 IoUtils.getSdRoot() + "/DoraMusic/lrc"。
         */
        val FOLDER_LRC = IoUtils.getSdRoot() + "/DoraMusic/lrc" // lyric file directory

        /**
         * database name: immutable constant; initialized to "db_doramusic".
         * 数据库名称：不可变常量；初始值为 "db_doramusic"。
         */
        // Database related
        // 数据库相关
        const val DB_NAME = "db_doramusic"

        /**
         * database version.
         * 数据库版本。
         */
        const val DB_VERSION = 11

        /**
         * column order ID: immutable constant; initialized to "order_id".
         * 列 order ID：不可变常量；初始值为 "order_id"。
         */
        const val COLUMN_ORDER_ID = "order_id"

        /**
         * column token amount: immutable constant; initialized to "token_amount".
         * 列令牌 amount：不可变常量；初始值为 "token_amount"。
         */
        const val COLUMN_TOKEN_AMOUNT = "token_amount"

        /**
         * column token symbol: immutable constant; initialized to "token_symbol".
         * 列令牌 symbol：不可变常量；初始值为 "token_symbol"。
         */
        const val COLUMN_TOKEN_SYMBOL = "token_symbol"

        /**
         * column timestamp: immutable constant; initialized to "timestamp".
         * 列 timestamp：不可变常量；初始值为 "timestamp"。
         */
        const val COLUMN_TIMESTAMP = "timestamp"

        /**
         * column pending: immutable constant; initialized to "pending".
         * 列待处理：不可变常量；初始值为 "pending"。
         */
        const val COLUMN_PENDING = "pending"

        /**
         * column transaction hash: immutable constant; initialized to "transaction_hash".
         * 列 transaction hash：不可变常量；初始值为 "transaction_hash"。
         */
        const val COLUMN_TRANSACTION_HASH = "transaction_hash"

        /**
         * route start from local: immutable constant; initialized to 1.
         * route 启动从本地：不可变常量；初始值为 1。
         */
        // Page routing
        // 页面路由
        const val ROUTE_START_FROM_LOCAL = 1

        /**
         * route start from artist: immutable constant; initialized to 2.
         * route 启动从歌手：不可变常量；初始值为 2。
         */
        const val ROUTE_START_FROM_ARTIST = 2

        /**
         * route start from album: immutable constant; initialized to 3.
         * route 启动从专辑：不可变常量；初始值为 3。
         */
        const val ROUTE_START_FROM_ALBUM = 3

        /**
         * route start from folder: immutable constant; initialized to 4.
         * route 启动从文件夹：不可变常量；初始值为 4。
         */
        const val ROUTE_START_FROM_FOLDER = 4

        /**
         * route start from favorite: immutable constant; initialized to 5.
         * route 启动从收藏：不可变常量；初始值为 5。
         */
        const val ROUTE_START_FROM_FAVORITE = 5

        /**
         * route start from latest: immutable constant; initialized to 6.
         * route 启动从 latest：不可变常量；初始值为 6。
         */
        const val ROUTE_START_FROM_LATEST = 6

        /**
         * route artist to local: immutable constant; initialized to 7.
         * route 歌手转为本地：不可变常量；初始值为 7。
         */
        const val ROUTE_ARTIST_TO_LOCAL = 7

        /**
         * route album to local: immutable constant; initialized to 8.
         * route 专辑转为本地：不可变常量；初始值为 8。
         */
        const val ROUTE_ALBUM_TO_LOCAL = 8

        /**
         * route folder to local: immutable constant; initialized to 9.
         * route 文件夹转为本地：不可变常量；初始值为 9。
         */
        const val ROUTE_FOLDER_TO_LOCAL = 9

        /**
         * Started from the notification bar.
         * 从通知栏启动。
         */
        const val LAUNCH_FROM_NOTIFICATION = "launch_from_notification"

        /**
         * mps no file: immutable constant; initialized to -1.
         * mps no 文件：不可变常量；初始值为 -1。
         */
        // Playback state
        // 播放状态
        // no music files
        // 没有音乐文件
        const val MPS_NO_FILE = -1

        /**
         * mps invalid: immutable constant; initialized to 0.
         * mps invalid：不可变常量；初始值为 0。
         */
        // the current music file is invalid
        // 当前音乐文件无效
        const val MPS_INVALID = 0

        /**
         * mps prepare: immutable constant; initialized to 1.
         * mps prepare：不可变常量；初始值为 1。
         */
        // ready
        // 已就绪
        const val MPS_PREPARE = 1

        /**
         * mps playing: immutable constant; initialized to 2.
         * mps 播放中：不可变常量；初始值为 2。
         */
        // playing
        // 播放中
        const val MPS_PLAYING = 2

        /**
         * mps pause: immutable constant; initialized to 3.
         * mps 暂停：不可变常量；初始值为 3。
         */
        // paused
        // 已暂停
        const val MPS_PAUSE = 3

        /**
         * mpm playlist loop: immutable constant; initialized to 0x1.
         * mpm 播放队列 loop：不可变常量；初始值为 0x1。
         */
        // Play mode
        // 播放模式
        // list loop
        // 列表循环
        const val MPM_PLAYLIST_LOOP = 0x1

        /**
         * mpm sequential playback: immutable constant; initialized to 0x2.
         * mpm sequential playback：不可变常量；初始值为 0x2。
         */
        // sequential
        // 顺序播放
        const val MPM_SEQUENTIAL_PLAYBACK = 0x2

        /**
         * mpm shuffle playback: immutable constant; initialized to 0x3.
         * mpm shuffle playback：不可变常量；初始值为 0x3。
         */
        // shuffle
        // 随机播放
        const val MPM_SHUFFLE_PLAYBACK = 0x3

        /**
         * mpm single track loop: immutable constant; initialized to 0x4.
         * mpm 单击埋点 loop：不可变常量；初始值为 0x4。
         */
        // single repeat
        // 单曲循环
        const val MPM_SINGLE_TRACK_LOOP = 0x4

        /**
         * scanner filter size: immutable constant; initialized to 1024 * 1024.
         * 扫描器过滤大小：不可变常量；初始值为 1024 * 1024。
         */
        // Scanner filter
        // 扫描器过滤器
        // 1MB
        // 1 兆字节
        const val SCANNER_FILTER_SIZE = 1024 * 1024

        /**
         * scanner filter duration: immutable constant; initialized to 60 * 1000.
         * 扫描器过滤时长：不可变常量；初始值为 60 * 1000。
         */
        // 1 minute
        // 1 分钟
        const val SCANNER_FILTER_DURATION = 60 * 1000

        /**
         * music list max list: immutable constant; initialized to 1000.
         * 歌曲列表最大列表：不可变常量；初始值为 1000。
         */
        // Basic configuration
        // 基本配置
        // maximum playlist size
        // 播放队列最大长度
        const val MUSIC_LIST_MAX_LIST = 1000

        /**
         * max recent music number: immutable constant; initialized to 100.
         * 最大 recent 歌曲数量：不可变常量；初始值为 100。
         */
        // maximum recently played size
        // 最近播放最大数量
        const val MAX_RECENT_MUSIC_NUM = 100

        /**
         * music menu pad grid column number: immutable constant; initialized to 6.
         * 歌曲 menu pad 网格列数量：不可变常量；初始值为 6。
         */
        // entries per row in the feature grid on landscape tablets
        // 横屏平板功能网格每行条目数
        const val MUSIC_MENU_PAD_GRID_COLUMN_NUM = 6

        /**
         * music menu grid column number: immutable constant; initialized to 3.
         * 歌曲 menu 网格列数量：不可变常量；初始值为 3。
         */
        // number of entries per row in the feature grid
        // 功能网格每行条目数
        const val MUSIC_MENU_GRID_COLUMN_NUM = 3

        /**
         * color theme: immutable constant; initialized to "skin_theme_color".
         * 颜色主题：不可变常量；初始值为 "skin_theme_color"。
         */
        // Change skin
        // 换肤
        const val COLOR_THEME = "skin_theme_color" // skin key for the primary color

        /**
         * gallery rain forest: immutable constant; initialized to "gallery_rain_forest".
         * 图鉴 rain forest：不可变常量；初始值为 "gallery_rain_forest"。
         */
        const val GALLERY_RAIN_FOREST = "gallery_rain_forest" // Rainforest

        /**
         * gallery desert: immutable constant; initialized to "gallery_desert".
         * 图鉴 desert：不可变常量；初始值为 "gallery_desert"。
         */
        const val GALLERY_DESERT = "gallery_desert" // Desert

        /**
         * gallery city: immutable constant; initialized to "gallery_city".
         * 图鉴 city：不可变常量；初始值为 "gallery_city"。
         */
        const val GALLERY_CITY = "gallery_city" // City

        /**
         * gallery countryside: immutable constant; initialized to "gallery_countryside".
         * 图鉴 countryside：不可变常量；初始值为 "gallery_countryside"。
         */
        const val GALLERY_COUNTRYSIDE = "gallery_countryside" // Countryside

        /**
         * gallery plateau: immutable constant; initialized to "gallery_plateau".
         * 图鉴 plateau：不可变常量；初始值为 "gallery_plateau"。
         */
        const val GALLERY_PLATEAU = "gallery_plateau" // Plateau

        /**
         * gallery beach: immutable constant; initialized to "gallery_beach".
         * 图鉴 beach：不可变常量；初始值为 "gallery_beach"。
         */
        const val GALLERY_BEACH = "gallery_beach" // Beach

        /**
         * gallery glacier: immutable constant; initialized to "gallery_glacier".
         * 图鉴 glacier：不可变常量；初始值为 "gallery_glacier"。
         */
        const val GALLERY_GLACIER = "gallery_glacier" // Glacier

        /**
         * gallery mountain: immutable constant; initialized to "gallery_mountain".
         * 图鉴 mountain：不可变常量；初始值为 "gallery_mountain"。
         */
        const val GALLERY_MOUNTAIN = "gallery_mountain" // Mountain

        /**
         * gallery undersea: immutable constant; initialized to "gallery_undersea".
         * 图鉴 undersea：不可变常量；初始值为 "gallery_undersea"。
         */
        const val GALLERY_UNDERSEA = "gallery_undersea" // Undersea

        /**
         * gallery highway: immutable constant; initialized to "gallery_highway".
         * 图鉴 highway：不可变常量；初始值为 "gallery_highway"。
         */
        const val GALLERY_HIGHWAY = "gallery_highway" // Highway

        /**
         * request code draw card: immutable constant; initialized to 0.
         * 请求代码抽卡卡片：不可变常量；初始值为 0。
         */
        const val REQUEST_CODE_DRAW_CARD = 0

        /**
         * key total play minutes: immutable constant; initialized to "total_play_minutes".
         * 键总计播放 minutes：不可变常量；初始值为 "total_play_minutes"。
         */
        const val KEY_TOTAL_PLAY_MINUTES = "total_play_minutes"

        /**
         * key play count: immutable constant; initialized to "play_count".
         * 键播放数量：不可变常量；初始值为 "play_count"。
         */
        const val KEY_PLAY_COUNT = "play_count"

        /**
         * key sign streak: immutable constant; initialized to "sign_streak".
         * 键签名连续：不可变常量；初始值为 "sign_streak"。
         */
        const val KEY_SIGN_STREAK = "sign_streak"

        /**
         * key sign total: immutable constant; initialized to "sign_total_days".
         * 键签名总计：不可变常量；初始值为 "sign_total_days"。
         */
        const val KEY_SIGN_TOTAL = "sign_total_days"

        /**
         * key fully played: immutable constant; initialized to "fully_played_songs".
         * 键 fully played：不可变常量；初始值为 "fully_played_songs"。
         */
        const val KEY_FULLY_PLAYED = "fully_played_songs"

        /**
         * key skipped: immutable constant; initialized to "skipped_songs".
         * 键 skipped：不可变常量；初始值为 "skipped_songs"。
         */
        const val KEY_SKIPPED = "skipped_songs"

        /**
         * key draw count: immutable constant; initialized to "gallery_draw_count".
         * 键抽卡数量：不可变常量；初始值为 "gallery_draw_count"。
         */
        const val KEY_DRAW_COUNT = "gallery_draw_count"

        /**
         * key gallery done: immutable constant; initialized to "gallery_completed_count".
         * 键图鉴 done：不可变常量；初始值为 "gallery_completed_count"。
         */
        const val KEY_GALLERY_DONE = "gallery_completed_count"

        /**
         * key gallery book max: immutable constant; initialized to "gallery_book_max_".
         * 键图鉴 book 最大：不可变常量；初始值为 "gallery_book_max_"。
         */
        const val KEY_GALLERY_BOOK_MAX = "gallery_book_max_"

        /**
         * key explore flag: immutable constant; initialized to "explore_flag_".
         * 键探索标记：不可变常量；初始值为 "explore_flag_"。
         */
        const val KEY_EXPLORE_FLAG = "explore_flag_"

        /**
         * key explore count: immutable constant; initialized to "explore_count_".
         * 键探索数量：不可变常量；初始值为 "explore_count_"。
         */
        const val KEY_EXPLORE_COUNT = "explore_count_"

        /**
         * shared preferences achievement: immutable constant; initialized to "dora_music_achievement".
         * 偏好设置成就：不可变常量；初始值为 "dora_music_achievement"。
         */
        const val SP_ACHIEVEMENT = "dora_music_achievement"

        /**
         * key rows: immutable constant; initialized to "rows_json".
         * 键数据行：不可变常量；初始值为 "rows_json"。
         */
        const val KEY_ROWS = "rows_json"
        
        /**
         * shared preferences rows: immutable constant; initialized to "dora_music_achievement_rows".
         * 偏好设置数据行：不可变常量；初始值为 "dora_music_achievement_rows"。
         */
        const val SP_ROWS = "dora_music_achievement_rows"
    }
}
