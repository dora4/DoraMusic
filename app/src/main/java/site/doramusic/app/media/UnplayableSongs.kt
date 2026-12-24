package site.doramusic.app.media

import java.util.Collections
import java.util.HashSet

/**
 * 会话内记录「无法播放」的歌曲（以文件绝对路径为 key）。
 * 播放失败时标记，成功准备播放时清除，用于列表 item 变灰的直观提示。
 * 仅内存态：不阻塞点击，下次点击若可播会自动恢复正常显示。
 */
object UnplayableSongs {

    private val paths = Collections.synchronizedSet(HashSet<String>())

    /** 标记为无法播放，返回是否为新增状态 */
    @JvmStatic
    fun markUnplayable(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return paths.add(path)
    }

    /** 清除无法播放标记，返回是否确实发生了恢复 */
    @JvmStatic
    fun markPlayable(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return paths.remove(path)
    }

    @JvmStatic
    fun isUnplayable(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return paths.contains(path)
    }
}
