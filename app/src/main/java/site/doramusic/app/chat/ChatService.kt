/**
 * File: ChatService.kt
 * 文件：ChatService.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Server API wrapper for chat rooms: join/leave channel, send, recall and delete messages and fetch the channel message list, one method per Req* model.
 * 职责：聊天室服务端接口封装：加入/离开频道、发送、撤回、删除消息与拉取频道消息列表，对应各类 Req* 请求模型。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import dora.http.retrofit.ApiService
import io.reactivex.Observable
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.POST
import site.doramusic.app.http.ApiResult

/**
 * ChatService — Network / protocol.
 * ChatService — 网络与协议。
 * Server API wrapper for chat rooms: join/leave channel, send, recall and delete messages and fetch the channel message list, one method per Req* model.
 * 聊天室服务端接口封装：加入/离开频道、发送、撤回、删除消息与拉取频道消息列表，对应各类 Req* 请求模型。
 * Main members: joinChannel, leaveChannel, sendMsg, recallMsg, deleteMsg, getChannelMsgList.
 * 主要成员：joinChannel、leaveChannel、sendMsg、recallMsg、deleteMsg、getChannelMsgList。
 */
interface ChatService : ApiService {

    /**
     * Join the chat room. Determines whether messages can be sent in this room.
     * 加入聊天室。影响是否可以在这个聊天室发送消息。
     *
     * @see ReqJoinChannel
     */
    @POST("chat/channel/join")
    fun joinChannel(@Body body: RequestBody): Observable<ApiResult<Boolean>>

    /**
     * Leave the chat room (unused, kept for design completeness). Determines whether messages can be sent in this room.
     * 离开聊天室（没有使用到，仅保留设计完整性）。影响是否可以在这个聊天室发送消息。
     *
     * @see ReqLeaveChannel
     */
    @POST("chat/channel/leave")
    fun leaveChannel(@Body body: RequestBody): Observable<ApiResult<Boolean>>

    /**
     * Send a message.
     * 发送消息。
     *
     * @see ReqSendChannelMsg
     */
    @POST("chat/channel/send")
    fun sendMessage(@Body body: RequestBody): Observable<ApiResult<SendMsgResult>>

    /**
     * Recall a message you sent.
     * 撤回自己发送的消息。
     *
     * @see ReqRecallChannelMsg
     */
    @POST("chat/channel/recall")
    fun recallMessage(@Body body: RequestBody): Observable<ApiResult<Boolean>>

    /**
     * Delete a message (hidden only for yourself); you can delete your own messages or harassing messages from others.
     * 删除消息（仅自己不可见），可删除自己发送的消息，也可删除别人的骚扰信息。
     *
     * @see ReqDeleteChannelMsg
     */
    @POST("chat/channel/msg/delete")
    fun deleteMessage(@Body body: RequestBody): Observable<ApiResult<Boolean>>

    /**
     * Fetch the channel message list.
     * 拉取频道消息列表。
     * Supports cursor+limit (paging up through history)
     * 支持cursor+limit（向上翻历史）
     *
     * @see ReqChannelMsgList
     */
    @POST("chat/channel/msg/list")
    fun getChannelMessageList(@Body body: RequestBody): Observable<ApiResult<DoraChannelMsgList>>
}