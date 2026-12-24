package site.doramusic.app.media

/**
 * 曲库扫描 / 播放列表相关的纯数据结构与策略。
 * 无 Android 依赖，供单元测试与播放控制逻辑共用。
 */
object LibraryScanPolicy {

    /**
     * 播放列表条目的轻量视图（不依赖 ORM / Music 实体，便于纯 JVM 测试）。
     */
    data class Track(
        val songId: Int,
        val title: String,
        val artist: String,
        val album: String,
        val folder: String
    )
}
