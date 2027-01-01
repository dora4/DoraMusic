/**
 * File: TrackService.kt
 * 文件：TrackService.kt
 * Package: site.doramusic.app.track
 * 包名：site.doramusic.app.track
 * Responsibility: Analytics service wrapper that posts ReqTrackEvent to the statistics backend.
 * 职责：埋点服务端接口封装：将 ReqTrackEvent 提交到统计后端。
 * Role: System integration
 * 角色：系统交互
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.track

import dora.http.retrofit.ApiService
import io.reactivex.Observable
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.POST
import site.doramusic.app.http.ApiResult

/**
 * TrackService — System integration.
 * TrackService — 系统交互。
 * Analytics service wrapper that posts ReqTrackEvent to the statistics backend.
 * 埋点服务端接口封装：将 ReqTrackEvent 提交到统计后端。
 * Main members: SERVER_URL, track.
 * 主要成员：SERVER_URL、track。
 */
interface TrackService : ApiService {

    /**
     * Companion object — System integration.
     * 伴生对象 — 系统交互。
     * Analytics service wrapper that posts ReqTrackEvent to the statistics backend.
     * 埋点服务端接口封装：将 ReqTrackEvent 提交到统计后端。
     * Main members: SERVER_URL.
     * 主要成员：SERVER_URL。
     */
    companion object {

        /**
         * server URL: immutable constant; initialized to "http://dorachat.com:9696/api/".
         * server URL：不可变常量；初始值为 "http://dorachat.com:9696/api/"。
         */
        const val SERVER_URL = "http://dorachat.com:9696/api/"
    }

    /**
     * @see site.doramusic.app.track.ReqTrackEvent
     */
    @POST("track/event")
    fun track(@Body body: RequestBody):
            Observable<ApiResult<Unit>>
}