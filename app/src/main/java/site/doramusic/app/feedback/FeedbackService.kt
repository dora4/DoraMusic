/**
 * File: FeedbackService.kt
 * 文件：FeedbackService.kt
 * Package: site.doramusic.app.feedback
 * 包名：site.doramusic.app.feedback
 * Responsibility: Feedback submission service wrapper that posts ReqFeedback to the backend.
 * 职责：反馈提交服务接口封装，将 ReqFeedback 发送到后端。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.feedback

import dora.http.retrofit.ApiService
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST
import site.doramusic.app.http.ApiResult

/**
 * FeedbackService — Network / protocol.
 * FeedbackService — 网络与协议。
 * Feedback submission service wrapper that posts ReqFeedback to the backend.
 * 反馈提交服务接口封装，将 ReqFeedback 发送到后端。
 * Main members: commitFeedback.
 * 主要成员：commitFeedback。
 */
interface FeedbackService : ApiService {

    /**
     * Submit feedback suggestions.
     * 提交反馈建议。
     */
    @POST("feedback/add")
    fun submitFeedback(@Body req: RequestBody): Call<ApiResult<Boolean>>
}