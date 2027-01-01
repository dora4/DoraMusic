/**
 * File: ChatWsManager.kt
 * 文件：ChatWsManager.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Chat WebSocket connection manager: implements the connection state machine, message sending, and backfills missing messages by sequence after reconnecting so none are lost.
 * 职责：聊天 WebSocket 连接管理器：实现连接状态机、消息发送，并在断线重连后按序号补拉缺失消息以避免遗漏。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import android.os.Handler
import android.os.Looper
import com.dorachat.auth.AuthManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import dora.http.DoraHttp.net
import dora.http.DoraHttp.rxResult
import dora.util.LogUtils
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.http.SecureRequestBuilder
import java.util.concurrent.TimeUnit

/**
 * The chat WebSocket needs a state machine.
 * 聊天用的WebSocket要有状态机。
 *
 * Chat WebSocket connection manager: implements the connection state machine, message sending, and backfills missing messages by sequence after reconnecting so none are lost.
 * 聊天 WebSocket 连接管理器：实现连接状态机、消息发送，并在断线重连后按序号补拉缺失消息以避免遗漏。
 * Main members: state, lock, webSocket, handler, gson, wsUrl, connect, client.
 * 主要成员：state、lock、webSocket、handler、gson、wsUrl、connect、client。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Guards shared state for multi-threaded access; Logs the outcome or shows a user-facing hint.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；保护多线程访问下的共享状态；记录日志或向用户展示提示。
 */
object ChatWsManager {

    /**
     * state: used by close; volatile flag visible across threads; initialized to WsState.IDLE.
     * 状态：被 close 使用；跨线程可见的 volatile 标志；初始值为 WsState.IDLE。
     */
    // Memory visibility: makes this flag immediately visible to other threads
    // 内存可见性：使该标志对其他线程立即可见
    @Volatile
    private var state = WsState.IDLE

    /**
     * lock: initialized to Any().
     * 锁：初始值为 Any()。
     */
    private val lock = Any()

    /**
     * web socket: used by newWebSocket; initialized to null; type WebSocket?.
     * web 套接字：被 newWebSocket 使用；初始值为 null；类型为 WebSocket?。
     */
    private var webSocket: WebSocket? = null

    /**
     * handler: used by getMainLooper; initialized to Handler(Looper.getMainLooper()).
     * 处理器：被 getMainLooper 使用；初始值为 Handler(Looper.getMainLooper())。
     */
    private val handler = Handler(Looper.getMainLooper())

    /**
     * gson: used by fromJson; initialized to Gson().
     * gson：被 fromJson 使用；初始值为 Gson()。
     */
    private val gson = Gson()
    
    /**
     * WebSocket URL: initialized to null; type String?.
     * WebSocket URL：初始值为 null；类型为 String?。
     */
    private var wsUrl: String? = null

    /**
     * Handles connect.
     * 处理连接。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     */
    fun connect(url: String) {
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        synchronized(lock) {
            if (state == WsState.CONNECTED || state == WsState.CONNECTING) {
                return
            }
            state = WsState.CONNECTING
            wsUrl = url
        }
        val client = OkHttpClient.Builder()
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
        // The right way to authenticate a WebSocket: do not send the token in headers
        // 认证ws的正确方式，不要使用头包发token
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${AuthManager.getAccessToken()}")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(ws: WebSocket, response: Response) {
                // Critical section: shared state is read and written here to avoid races
                // 临界区：此处读写共享状态，避免多线程竞争
                synchronized(lock) {
                    if (state != WsState.CONNECTING) {
                        ws.close(1000, "invalid state")
                        return
                    }
                    state = WsState.CONNECTED
                }
                LogUtils.d("chat ws 已连接")
                // Backfill missing messages after a successful reconnect
                // 重连成功后补缺失消息
                appendMessage()
            }

            override fun onMessage(ws: WebSocket, text: String) {
                LogUtils.d("chat ws 收到消息：$text")
                try {
                    val type = object : TypeToken<WsPacket<JsonObject>>() {}.type
                    val packet: WsPacket<JsonObject> = gson.fromJson(text, type)
                    // Branches by state or type to handle each case
                    // 按状态或类型分支处理不同场景
                    when (packet.type) {
                        "channel_msg" -> handleChatMessage(packet)
                    }
                } catch (e: Exception) {
                    // Malformed packet from the server: keep the socket alive and log the raw payload for diagnosis
                    // 服务端下发的包格式异常：保持连接不断开，并记录原始负载便于排查
                    LogUtils.e("ChatWsManager", "parse chat ws message failed: $text", e)
                }
            }

            private fun handleChatMessage(packet: WsPacket<JsonObject>) {
                val msg = gson.fromJson(packet.data,
                    DoraChannelMsg::class.java)
                if (msg == null || msg.msgContent.isBlank()) {
                    return
                }
                ChannelMsgDispatcher.dispatch(msg)
            }

            override fun onFailure(ws: WebSocket, t: Throwable, r: Response?) {
                // A broken connection is expected on mobile networks: log the cause and schedule the reconnect below
                // 移动网络下连接断开属于正常情况：记录原因，下方继续安排重连
                LogUtils.w("ChatWsManager", "chat ws disconnected, reconnect in 5s", t)
                // Critical section: shared state is read and written here to avoid races
                // 临界区：此处读写共享状态，避免多线程竞争
                synchronized(lock) {
                    if (state == WsState.CLOSED) return
                    state = WsState.IDLE
                }
                handler.postDelayed({
                    wsUrl?.let { connect(it) }
                }, 5000)
            }
        })
    }

    /**
     * Backfill missing messages after reconnecting. A whole century passed here while you were away 😂.
     * 断线重连后补缺失消息。你离开那会，这里已经过去一个世纪😂。
     *
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun appendMessage() {
        var fromSeq = ChannelMsgDispatcher.getMaxSeq()
        if (fromSeq <= 0) return
        net {
            while (true) {
                val req = ReqChannelMsgList(
                    roomId = PRODUCT_NAME,
                    cursor = null,
                    msgSeq = fromSeq,
                    limit = 50
                )
                val body = SecureRequestBuilder.build(
                    req,
                    SecureRequestBuilder.SecureMode.ENC
                ) ?: break
                val data = rxResult(ChatService::class) {
                    getChannelMessageList(body.toRequestBody())
                }?.data ?: break
                val list = data.list
                if (list.isEmpty()) break
                list.forEach {
                    ChannelMsgDispatcher.dispatch(it)
                }
                // Update the anchor
                // 更新锚点
                fromSeq = list.maxOf { it.msgSeq }
                // Fewer than limit means there are no more pages
                // 少于limit，说明拉完了
                if (list.size < 50) break
            }
        }
    }

    /**
     * Sends the target.
     * 发送目标。
     * Notes:
     * 说明：
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * @param text text (String)
     * @param text 文本（String）
     */
    fun send(text: String) {
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        synchronized(lock) {
            if (state != WsState.CONNECTED) return
            webSocket?.send(text)
        }
    }

    /**
     * Closes the current target.
     * 关闭当前目标。
     * Notes:
     * 说明：
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     */
    fun close() {
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        synchronized(lock) {
            state = WsState.CLOSED
            handler.removeCallbacksAndMessages(null)
            webSocket?.close(1000, "chat ws close")
        }
    }

    /**
     * WsState — Data model.
     * WsState — 数据模型。
     * Chat WebSocket connection manager: implements the connection state machine, message sending, and backfills missing messages by sequence after reconnecting so none are lost.
     * 聊天 WebSocket 连接管理器：实现连接状态机、消息发送，并在断线重连后按序号补拉缺失消息以避免遗漏。
     */
    enum class WsState {
        IDLE,
        CONNECTING,
        CONNECTED,
        /**
         * enum_entry — Network / protocol.
         * enum_entry — 网络与协议。
         * Chat WebSocket connection manager: implements the connection state machine, message sending, and backfills missing messages by sequence after reconnecting so none are lost.
         * 聊天 WebSocket 连接管理器：实现连接状态机、消息发送，并在断线重连后按序号补拉缺失消息以避免遗漏。
         */
        CLOSED
    }
}
