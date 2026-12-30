/**
 * File: ApkService.kt
 * 文件：ApkService.kt
 * Package: site.doramusic.app.upgrade
 * 包名：site.doramusic.app.upgrade
 * Responsibility: App update service interface querying the latest version from the backend.
 * 职责：版本更新服务接口，向服务端查询最新版本信息。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.upgrade

import dora.http.retrofit.ApiService
import retrofit2.Call
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import site.doramusic.app.http.ApiResult

/**
 * ApkService — Network / protocol.
 * ApkService — 网络与协议。
 * App update service interface querying the latest version from the backend.
 * 版本更新服务接口，向服务端查询最新版本信息。
 * Main members: checkUpdate.
 * 主要成员：checkUpdate。
 */
interface ApkService : ApiService {

    /**
     * Check for version updates.
     * 检测版本更新。
     */
    @POST("checkUpdateApk")
    @FormUrlEncoded
    fun checkForAppUpdate(@Field("productName") productName: String,
                    @Field("channel") channel: String = ""): Call<ApiResult<DoraAppInfo>>
}