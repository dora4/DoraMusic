/**
 * File: SysMsgService.kt
 * 文件：SysMsgService.kt
 * Package: site.doramusic.app.sysmsg
 * 包名：site.doramusic.app.sysmsg
 * Responsibility: System message service interface exposing the announcement list endpoint.
 * 职责：系统消息服务接口，提供拉取系统公告列表的能力。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sysmsg

import dora.http.retrofit.ApiService
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query
import site.doramusic.app.http.ApiResult

/**
 * Generic system message.
 * 通用系统消息。
 *
 * System message service interface exposing the announcement list endpoint.
 * 系统消息服务接口，提供拉取系统公告列表的能力。
 * Main members: getSysMsgList.
 * 主要成员：getSysMsgList。
 */
interface SysMsgService : ApiService {

    /**
     * Get system announcements.
     * 获取系统公告。
     */
    @GET("sysmsg/list")
    fun getSystemMessageList(@Query("productName") productName: String): Call<ApiResult<MutableList<DoraSysMsg>>>
}