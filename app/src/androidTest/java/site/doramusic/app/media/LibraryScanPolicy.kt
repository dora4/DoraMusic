/**
 * File: LibraryScanPolicy.kt
 * 文件：LibraryScanPolicy.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Lightweight library-scan and playlist data structures shared by pure JVM tests, free of Android framework and ORM dependencies so they can be reused by JVM tests and playback policy code.
 * 职责：纯 JVM 测试共用的曲库扫描与播放列表轻量数据结构，不依赖 Android 框架与 ORM，便于在 JVM 单测与播放控制策略间复用。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

/**
 * Pure data structures and policies for library scanning / playlists.
 * 曲库扫描 / 播放列表相关的纯数据结构与策略。
 * No Android dependency, shared by unit tests and playback control logic.
 * 无 Android 依赖，供单元测试与播放控制逻辑共用。
 *
 * Lightweight library-scan and playlist data structures shared by pure JVM tests, free of Android framework and ORM dependencies so they can be reused by JVM tests and playback policy code.
 * 纯 JVM 测试共用的曲库扫描与播放列表轻量数据结构，不依赖 Android 框架与 ORM，便于在 JVM 单测与播放控制策略间复用。
 * Main members: songId, title, artist, album, folder.
 * 主要成员：songId、title、artist、album、folder。
 */
object LibraryScanPolicy {

    /**
     * Lightweight playlist item view (no ORM / Music entity dependency, convenient for pure JVM tests).
     * 播放列表条目的轻量视图（不依赖 ORM / Music 实体，便于纯 JVM 测试）。
     *
     * Lightweight library-scan and playlist data structures shared by pure JVM tests, free of Android framework and ORM dependencies so they can be reused by JVM tests and playback policy code.
     * 纯 JVM 测试共用的曲库扫描与播放列表轻量数据结构，不依赖 Android 框架与 ORM，便于在 JVM 单测与播放控制策略间复用。
     * Main members: songId, title, artist, album, folder.
     * 主要成员：songId、title、artist、album、folder。
     */
    data class Track(
        val songId: Int,
        val title: String,
        val artist: String,
        val album: String,
        val folder: String
    )
}
