/**
 * File: MusicPlayReceiver.kt
 * 文件：MusicPlayReceiver.kt
 * Package: site.doramusic.app.receiver
 * 包名：site.doramusic.app.receiver
 * Responsibility: Notification control receiver: handles play/pause/prev/next/favorite taps from the notification and persists the favorite state.
 * 职责：通知栏控制广播接收器：处理通知栏上的播放/暂停/上下曲/收藏等点击动作并保存收藏状态。
 * Role: System integration
 * 角色：系统交互
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.table.OrmTable
import dora.firebase.SpmUtils
import dora.util.LogUtils
import dora.util.RxBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.AppConfig.Companion.ACTION_FAVORITE
import site.doramusic.app.conf.AppConfig.Companion.ACTION_PAUSE_RESUME
import site.doramusic.app.conf.AppConfig.Companion.ACTION_NEXT
import site.doramusic.app.conf.AppConfig.Companion.ACTION_PREV
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_IS_PLAYING
import site.doramusic.app.db.Music
import site.doramusic.app.event.RefreshFavoriteEvent
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.MediaService.Companion.NOTIFICATION_NAME
import site.doramusic.app.media.MediaService.Companion.NOTIFICATION_TITLE
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.MusicUtils

/**
 * Notification bar control broadcast.
 * 通知栏控制广播。
 *
 * Notification control receiver: handles play/pause/prev/next/favorite taps from the notification and persists the favorite state.
 * 通知栏控制广播接收器：处理通知栏上的播放/暂停/上下曲/收藏等点击动作并保存收藏状态。
 * Main members: scope, onReceive, title, name, music, defaultArtwork, bitmap, curMusic.
 * 主要成员：scope、onReceive、title、name、music、defaultArtwork、bitmap、curMusic。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running; Runs through coroutines/dispatchers to stay off the main thread.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行；通过协程/调度器执行，避免占用主线程。
 */
class MusicPlayReceiver : BroadcastReceiver() {

    /**
     * scope: used by report.
     * 作用域：被 report 使用。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Callback for receive.
     * 接收的回调。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onReceive(context: Context, intent: Intent) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (intent.action) {
            ACTION_PAUSE_RESUME -> {
                if (intent.getBooleanExtra(EXTRA_IS_PLAYING, false)) {
                    MediaManager.pause()
                } else {
                    MediaManager.resume()
                }
                val title = intent.getStringExtra(NOTIFICATION_TITLE) ?: ""
                val name = intent.getStringExtra(NOTIFICATION_NAME) ?: ""
                val music = MediaManager.curMusic
                if (music != null) {
                    val defaultArtwork = BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.bottom_bar_cover_bg
                    )
                    try {
                        val bitmap = MusicUtils.getCachedArtwork(
                            context, music.albumId.toLong(),
                            defaultArtwork
                        )
                        MediaManager.updateNotification(bitmap, title, name)
                    } catch (e: UnsupportedOperationException) {
                        // Some devices reject albumart content URIs; show the default artwork instead
                        // 部分设备不支持 albumart content URI：改用默认封面
                        MediaManager.updateNotification(defaultArtwork, title, name)
                        LogUtils.w("MusicPlayReceiver", "update notification artwork failed: albumId=${music.albumId}", e)
                    }
                }
            }

            ACTION_NEXT -> MediaManager.next()
            ACTION_PREV -> MediaManager.prev()
            ACTION_FAVORITE -> {
                val curMusic = MediaManager.curMusic ?: return
                curMusic.let {
                    if (it.favorite == 1) {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_STAR_MUSIC,
                            mapOf("source" to "notification")
                        )
                        SpmUtils.selectContent(context, "通知栏取消收藏歌曲")
                        it.favorite = 0
                    } else {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_UNSTAR_MUSIC,
                            mapOf("source" to "notification")
                        )
                        SpmUtils.selectContent(context, "通知栏收藏歌曲")
                        it.favorite = 1
                    }
                    MediaManager.updateFavorite(it.favorite)
                    saveFavorite(it, it.favorite)
                    AchHelper.onFavoriteChanged(context, it.favorite)
                    RxBus.getInstance().post(RefreshFavoriteEvent())
                }
            }
//                ACTION_CANCEL -> {
//                    cancelNotification()
//                    killAllOtherProcess(context)
//                    android.os.Process.killProcess(android.os.Process.myPid())
//                }
        }
    }

    /**
     * Saves favorite.
     * 保存收藏。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @param favorite favorite (Int)
     * @param favorite 收藏（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun saveFavorite(music: Music, favorite: Int) {
        music.favorite = favorite
        DaoFactory.getDao(Music::class.java).update(WhereBuilder.create().addWhereEqualTo(OrmTable.INDEX_ID, music.id), music)
    }
}