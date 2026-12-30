/**
 * File: FileService.kt
 * 文件：FileService.kt
 * Package: site.doramusic.app.http.service
 * 包名：site.doramusic.app.http.service
 * Responsibility: File service interface: resolves the real access path of files through an IPFS gateway (ipfsEmu/ipfsGet).
 * 职责：文件服务接口：通过 IPFS 网关获取文件的真实访问路径（ipfsEmu/ipfsGet）。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http.service

import dora.http.retrofit.ApiService
import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query
import site.doramusic.app.http.ApiResult

/**
 * FileService — Network / protocol.
 * FileService — 网络与协议。
 * File service interface: resolves the real access path of files through an IPFS gateway (ipfsEmu/ipfsGet).
 * 文件服务接口：通过 IPFS 网关获取文件的真实访问路径（ipfsEmu/ipfsGet）。
 * Main members: ipfsEmu, ipfsGet.
 * 主要成员：ipfsEmu、ipfsGet。
 */
interface FileService : ApiService {

    /**
     * Handles IPFS emu.
     * 处理IPFS emu。
     */
    @Multipart
    @POST("ipfsEmu")
    fun emulateIpfsRequest(@Part part: MultipartBody.Part): Call<ApiResult<String>>

    /**
     * Get the real path of a file.
     * 获取文件的真实路径。
     */
    @GET("ipfsGet")
    fun getFromIpfs(@Query("cid") cid: String): Call<ApiResult<String>>
}