package site.doramusic.app.perf

import android.content.Context
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.TestAudioFactory
import site.doramusic.app.db.Music
import java.io.File

/**
 * 性能测试用的 MediaManager 辅助客户端：
 *  - 生成测试 WAV 并灌进播放列表起播
 *  - 轮询等待条件成立
 */
object MediaTestClient {

    /** 默认轮询间隔（毫秒） */
    private const val POLL_INTERVAL_MS = 50L

    /**
     * 生成 2 首测试 WAV，刷新到 MediaManager 播放列表并从第 0 首起播。
     * @param tag 文件名前缀，避免不同用例产物互相覆盖
     * @return 当前播放列表
     */
    fun playTestWav(context: Context, tag: String): List<Music> {
        val f1 = TestAudioFactory.createWav(context, "${tag}_1.wav", 2, 440.0)
        val f2 = TestAudioFactory.createWav(context, "${tag}_2.wav", 2, 660.0)
        val list = listOf(
            TestAudioFactory.musicOf(9001, f1),
            TestAudioFactory.musicOf(9002, f2)
        )
        MediaManager.refreshPlaylist(list.toMutableList())
        MediaManager.setPlayMode(AppConfig.MPM_PLAYLIST_LOOP)
        MediaManager.play(0)
        return list
    }

    /**
     * 生成单文件路径对应的 Music 并起播。
     * 注意：MediaManager.playByPath 在 AIDL 中返回 Unit，
     * 这里改为「调用后等待进入播放/准备态」再返回 Boolean，供断言使用。
     */
    fun playByPath(context: Context, file: File, songId: Int = 9500): Boolean {
        val list = listOf(TestAudioFactory.musicOf(songId, file))
        MediaManager.refreshPlaylist(list.toMutableList())
        MediaManager.playByPath(file.absolutePath)
        return waitUntilPlayable(3000)
    }

    /**
     * 轮询等待 [condition] 成立，最多 [timeoutMs]。
     * @return 是否在超时前成立
     */
    fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            try {
                Thread.sleep(POLL_INTERVAL_MS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return condition()
            }
        }
        return condition()
    }

    /** 当前是否处于播放态 */
    fun isPlaying(): Boolean = MediaManager.getPlayState() == AppConfig.MPS_PLAYING

    /** 等待进入播放态（含 PREPARE），便于连续切歌后断言 */
    fun waitUntilPlayable(timeoutMs: Long = 3000): Boolean = waitUntil(timeoutMs) {
        val st = MediaManager.getPlayState()
        st == AppConfig.MPS_PLAYING || st == AppConfig.MPS_PREPARE
    }
}
