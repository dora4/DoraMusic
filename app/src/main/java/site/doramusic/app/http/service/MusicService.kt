/**
 * File: MusicService.kt
 * 文件：MusicService.kt
 * Package: site.doramusic.app.http.service
 * 包名：site.doramusic.app.http.service
 * Responsibility: Lyrics and music info service: searches lyrics by song info, fetches lyric text and reports saved music info.
 * 职责：歌词与音乐信息服务接口：按歌曲信息搜索歌词、拉取歌词正文及上报保存音乐信息。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http.service

import dora.http.retrofit.ApiService
import retrofit2.Call
import retrofit2.http.*
import site.doramusic.app.http.ApiResult
import site.doramusic.app.lrc.DoraLyric

/**
 * MusicService — Network / protocol.
 * MusicService — 网络与协议。
 * Lyrics and music info service: searches lyrics by song info, fetches lyric text and reports saved music info.
 * 歌词与音乐信息服务接口：按歌曲信息搜索歌词、拉取歌词正文及上报保存音乐信息。
 * Main members: searchLrc, lyric, saveMusicInfo.
 * 主要成员：searchLrc、lyric、saveMusicInfo。
 */
interface MusicService : ApiService {

    /**
     * Searches lyric.
     * 搜索歌词。
     */
    @GET("searchLrc")
    fun searchLrc(@Query("musicName") musicName: String,
                  @Query("musicArtist") musicArtist: String): Call<ApiResult<DoraLyric>>

    /**
     * Handles lyric.
     * 处理歌词。
     */
    @FormUrlEncoded
    @POST("lyric")
    fun lyric(@Field("id") id: Long): Call<ApiResult<DoraLyric>>

    /**
     * Saves music info.
     * 保存歌曲信息。
     */
    @FormUrlEncoded
    @POST("saveMusicInfo")
    fun saveMusicMetadata(@Field("erc20Address") uploader: String, @Field("cid") cid: String) :
            Call<ApiResult<Boolean>>
}