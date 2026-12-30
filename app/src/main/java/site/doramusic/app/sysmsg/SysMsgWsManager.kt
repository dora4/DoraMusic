/**
 * File: SysMsgWsManager.kt
 * 文件：SysMsgWsManager.kt
 * Package: site.doramusic.app.sysmsg
 * 包名：site.doramusic.app.sysmsg
 * Responsibility: System message WebSocket manager: opens/closes the long connection and receives server-pushed announcements.
 * 职责：系统消息 WebSocket 管理器：建立/关闭长连接并接收服务端推送的公告消息。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sysmsg

import android.os.Handler
import android.os.Looper
import com.google.gson.Gson
import dora.util.LogUtils
import dora.util.RxBus
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import site.doramusic.app.sysmsg.SysMsgEvent
import java.util.concurrent.TimeUnit

/**
 * SysMsgWsManager — Network / protocol.
 * SysMsgWsManager — 网络与协议。
 * System message WebSocket manager: opens/closes the long connection and receives server-pushed announcements.
 * 系统消息 WebSocket 管理器：建立/关闭长连接并接收服务端推送的公告消息。
 * Main members: webSocket, handler, connect, client, request, onOpen, onMessage, sysMsg.
 * 主要成员：webSocket、handler、connect、client、request、onOpen、onMessage、sysMsg。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running; Publishes an event to subscribers.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行；向订阅方发布事件。
 */
class SysMsgWsManager {

    /**
     * web socket: used by newWebSocket, close; initialized to null; type WebSocket?.
     * web 套接字：被 newWebSocket、close 使用；初始值为 null；类型为 WebSocket?。
     */
    private var webSocket: WebSocket? = null
    /**
     * handler: used by getMainLooper, postDelayed; initialized to Handler(Looper.getMainLooper()).
     * 处理器：被 getMainLooper、postDelayed 使用；初始值为 Handler(Looper.getMainLooper())。
     */
    private val handler = Handler(Looper.getMainLooper())

    /**
     * Handles connect.
     * 处理连接。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     */
    fun connect(url: String) {
        val client = OkHttpClient.Builder()
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder().url(url).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(ws: WebSocket, response: Response) {
                LogUtils.d("ws已连接")
            }

            override fun onMessage(ws: WebSocket, text: String) {
                try {
                    val sysMsg = Gson().fromJson(text, DoraSysMsg::class.java)
                    // Second check
                    // 二次校验
                    if (sysMsg == null || sysMsg.title.isBlank()) {
                        LogUtils.w("ws sysmsg invalid payload: $text")
                        return
                    }
                    RxBus.getInstance().post(SysMsgEvent(sysMsg))
                    LogUtils.d("ws 收到系统消息: ${sysMsg.title}")
                } catch (e: Exception) {
                    // Fallback: parse failures must not break the WebSocket
                    // 兜底：解析异常不能影响 WS
                    LogUtils.e("ws sysmsg parse error: $text\n${e.toString()}")
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, r: Response?) {
                LogUtils.e("ws断开，5 秒后重连\n${t.toString()}")
                handler.postDelayed({ connect(url) }, 5000)
            }
        })
    }

    /**
     * Closes the current target.
     * 关闭当前目标。
     */
    fun close() {
        webSocket?.close(1000, "ws close")
    }
}
