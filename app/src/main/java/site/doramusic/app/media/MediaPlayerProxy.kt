/**
 * File: MediaPlayerProxy.kt
 * 文件：MediaPlayerProxy.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Local HTTP proxy player (reference for streaming while downloading): rewrites network audio URLs to the 127.0.0.1 local proxy, forwards real socket requests and caches progress and files; not wired into the main flow.
 * 职责：本地 HTTP 代理播放器实现（边下边播参考代码）：把网络音频 URL 重写为 127.0.0.1 本地代理地址、转发真实 socket 请求并缓存进度与文件，当前未接入主流程。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.media.MediaPlayer
import android.os.SystemClock
import dora.util.IoUtils
import dora.util.LogUtils
import dora.util.TextUtils
import java.io.*
import java.net.*
import java.nio.charset.Charset
import java.util.*
import java.util.regex.Pattern

/**
 * Local player proxy for streaming while downloading; reference only, not used.
 * 本地播放器代理，用于边下边播，仅供参考，没有使用到。
 *
 * Local HTTP proxy player (reference for streaming while downloading): rewrites network audio URLs to the 127.0.0.1 local proxy, forwards real socket requests and caches progress and files; not wired into the main flow.
 * 本地 HTTP 代理播放器实现（边下边播参考代码）：把网络音频 URL 重写为 127.0.0.1 本地代理地址、转发真实 socket 请求并缓存进度与文件，当前未接入主流程。
 * Main members: constructor, audioCachePath, needCacheAudio, localProxyPort, bufferingMusicUrlList, onCachedProgressUpdateListener, latestProxyId, currProxyId.
 * 主要成员：constructor、audioCachePath、needCacheAudio、localProxyPort、bufferingMusicUrlList、onCachedProgressUpdateListener、latestProxyId、currProxyId。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Drives the audio player or playback service.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；驱动音频播放器或播放服务。
 */
// whether to cache the playback file
// 是否缓存播放文件
class MediaPlayerProxy private constructor(private var audioCachePath: String,
                                           private var needCacheAudio: Boolean = true) : MediaPlayer() {

    /**
     * local proxy port: initialized to 9090.
     * 本地代理 port：初始值为 9090。
     */
    private var localProxyPort = 9090

    /**
     * buffering music URL list: used by add; initialized to ArrayList(); type MutableList<String>.
     * buffering 歌曲 URL 列表：被 add 使用；初始值为 ArrayList()；类型为 MutableList<String>。
     */
    // network music URL being cached
    // 正在缓存的网络音乐 URL
    private var bufferingMusicUrlList: MutableList<String> = ArrayList()

    /**
     * on cached progress update listener: initialized to null; type OnCachedProgressUpdateListener?.
     * on cached 进度更新监听器：初始值为 null；类型为 OnCachedProgressUpdateListener?。
     */
    private var onCachedProgressUpdateListener: OnCachedProgressUpdateListener? = null

    /**
     * latest proxy ID: initialized to 0; type Long.
     * latest 代理 ID：初始值为 0；类型为 Long。
     */
    // latest proxy ID
    // 最新的代理 ID
    private var latestProxyId: Long = 0

    /**
     * curr proxy ID: initialized to 0; type Long.
     * curr 代理 ID：初始值为 0；类型为 Long。
     */
    // current proxy ID
    // 当前代理 ID
    private var currProxyId: Long = 0

    /**
     * local server socket: initialized to null; type ServerSocket?.
     * 本地 server 套接字：初始值为 null；类型为 ServerSocket?。
     */
    private var localServerSocket: ServerSocket? = null

    /**
     * remote host and port: initialized to "".
     * 远程 host and port：初始值为 ""。
     */
    private var remoteHostAndPort = "" // used to replace the local address when the time comes

    /**
     * remote address: initialized to null; type SocketAddress?.
     * 远程 address：初始值为 null；类型为 SocketAddress?。
     */
    private var remoteAddress: SocketAddress? = null

    /**
     * socket request info str: initialized to "".
     * 套接字请求信息 str：初始值为 ""。
     */
    private var socketRequestInfoStr = "" // remote socket request address of the music

    /**
     * remote URL: used by add; initialized to "".
     * 远程 URL：被 add 使用；初始值为 ""。
     */
    private var remoteUrl = "" // remote music URL

    /**
     * music key: initialized to "".
     * 歌曲键：初始值为 ""。
     */
    private val musicKey = "" // key of the music object

    /**
     * curr play degree: initialized to 0.
     * curr 播放 degree：初始值为 0。
     */
    // current playback position
    // 当前播放位置
    private var currPlayDegree = 0

    /**
     * cached file length: initialized to 0; type Long.
     * cached 文件长度：初始值为 0；类型为 Long。
     */
    // length of the cached file
    // 已缓存文件长度
    private var cachedFileLength: Long = 0

    /**
     * file total length: initialized to 0; type Long.
     * 文件总计长度：初始值为 0；类型为 Long。
     */
    // total length of the file to cache
    // 待缓存文件总长度
    private var fileTotalLength: Long = 0

    /**
     * curr music cached progress: initialized to 0.
     * curr 歌曲 cached 进度：初始值为 0。
     */
    // current buffered value of the song (buffer on the seek bar)
    // 当前歌曲缓冲值（进度条上的缓冲）
    private var currMusicCachedProgress = 0
    
    /**
     * music control interface: initialized to null; type MusicControlInterface?.
     * 歌曲 control interface：初始值为 null；类型为 MusicControlInterface?。
     */
    private var musicControlInterface: MusicControlInterface? = null

    constructor() : this("", false)

    /**
     * Sets audio cache path.
     * 设置音频缓存路径。
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     */
    fun setAudioCacheDirectoryPath(path: String) {
        audioCachePath = path
    }

    /**
     * Sets need cache audio.
     * 设置need 缓存音频。
     * @param isNeedCacheAudio is need cache audio (Boolean)
     * @param isNeedCacheAudio 判断 need 缓存音频（Boolean）
     */
    fun setAudioCacheEnabled(isNeedCacheAudio: Boolean) {
        needCacheAudio = isNeedCacheAudio
    }

    /**
     * Converts the network URL into a local URL, replacing the host with 127.0.0.1 and setting the remote socket address.
     * 把网络URL转为本地URL，127.0.0.1替换网络域名，且设置远程的socket连接地址。
     *
     * @param url network URL
     * @param url 网络URL
     * @return local URL
     * @return 本地URL
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     */
    fun getLocalURLAndSetRemoteSocketAddress(url: String): String {
        return try {
            remoteUrl = url
            if (needCacheAudio) {
                bufferingMusicUrlList.add(remoteUrl)
            }
            var localProxyUrl = ""
            val originalURI = URI.create(url)
            val remoteHost = originalURI.host
            if (TextUtils.isNotEmpty(remoteHost)) {
                // URL with port
                // 带端口的 URL
                if (originalURI.port != -1) {
                    Thread {
                        remoteAddress = InetSocketAddress(
                            remoteHost,
                            originalURI.port
                        )
                    }.start()
                    localProxyUrl = url.replace(remoteHost + ":" + originalURI.port,
                            "$LOCALHOST:$localProxyPort")
                    remoteHostAndPort = remoteHost + ":" + originalURI.port
                // URL without port
                // 不带端口的 URL
                } else {
                    if (TextUtils.isNotEmpty(remoteHost)) {
                        Thread(Runnable {
                            // use port 80
                            // 使用 80 端口
                            remoteAddress = InetSocketAddress(remoteHost, HTTP_PORT)
                        }).start()
                        localProxyUrl = url.replace(remoteHost, "$LOCALHOST:$localProxyPort")
                        remoteHostAndPort = remoteHost
                    }
                }
            }
            localProxyUrl
        } catch (e: Exception) {
            // Keep the original URL when rewriting fails; the caller can still try to play it directly
            // 重写失败时保留原始 URL，调用方仍可尝试直接播放
            LogUtils.e("MediaPlayerProxy", "rewrite local proxy URL failed: $url", e)
            ""
        }
    }

    /**
     * Obtain the real socket request info.
     * 获得真实的socket请求信息。
     *
     * @param localSocket
     * 本地套接字
     * @throws Exception
     * 可能抛出 Exception 异常
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    @Throws(Exception::class)
    fun getTrueSocketRequestInfo(localSocket: Socket) {
        val inLocalSocket = localSocket.getInputStream()
        var trueSocketRequestInfoStr = "" // saves MediaPlayer's real HTTP requests
        val localRequest = ByteArray(1024)
        while (inLocalSocket.read(localRequest) != -1) {
            val str = String(localRequest)
            trueSocketRequestInfoStr += str
            if (trueSocketRequestInfoStr.contains("GET")
                    && trueSocketRequestInfoStr.contains("\r\n\r\n")) {
                // Replaces the local ip in the request with the remote ip
                // 把request中的本地ip改为远程ip
                trueSocketRequestInfoStr = trueSocketRequestInfoStr
                        .replace("$LOCALHOST:$localProxyPort", remoteHostAndPort)
                socketRequestInfoStr = trueSocketRequestInfoStr
                // If the user dragged the seek bar and a Range remains, the local song is not fully cached, so stop saving
                // 如果用户拖动了进度条，因为拖动了滚动条还有Range则表示本地歌曲还未缓存完，不再保存
                if (trueSocketRequestInfoStr.contains("Range")) {
                    needCacheAudio = false
                }
                break
            }
        }
    }

    /**
     * Sends a remote request over a remote socket and returns remote_socket.
     * 通过远程socket连接远程请求，并返回remote_socket。
     *
     * @return
     * 返回值
     * @throws Exception
     * 可能抛出 Exception 异常
     */
    @Throws(Exception::class)
    // creates a remote socket for network requests
    // 创建用于网络请求的远程 socket
    fun sendRemoteRequest(): Socket {
        val remoteSocket = Socket()
        remoteSocket.connect(remoteAddress, SOCKET_TIMEOUT)
        remoteSocket.getOutputStream().write(socketRequestInfoStr.toByteArray())
        remoteSocket.getOutputStream().flush()
        return remoteSocket
    }

    /**
     * Handles real requests, forwarding the network server's response to MediaPlayer: server -> proxy server -> MediaPlayer.
     * 处理真实请求信息，把网络服务器的反馈发到MediaPlayer，网络服务器->代理服务器->MediaPlayer。
     *
     * @param remoteSocket
     * 远程套接字
     * @param localSocket
     * 本地套接字
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    // instance declaration for writing to a local file
    // 写入本地文件的实例声明
    private fun processTrueRequestInfo(remoteSocket: Socket, localSocket: Socket) {
        var fileOutputStream: FileOutputStream? = null
        var file: File? = null
        // fetches the music's network data
        // 拉取音乐的网络数据
        try {
            val inRemoteSocket = remoteSocket.getInputStream() ?: return
            val outLocalSocket = localSocket.getOutputStream() ?: return
            // Configure the relevant instances if writing to a file
            // 如果要写入文件，配置相关实例
            if (needCacheAudio) {
                file = File(audioCachePath)
                fileOutputStream = FileOutputStream(file)
            }
            try {
                var readLength: Int
                val remoteReply = ByteArray(4096)
                // whether this is the first data received in the loop
                // 是否为循环中收到的第一段数据
                var firstData = true
                // While remote data is still available and the player has not switched to another online track
                // 当从远程还能取到数据且播放器还没切换另一首网络音乐
                while (inRemoteSocket.read(remoteReply, 0, remoteReply.size).also
                        // first get the total file length from the data
                        // 先从数据中获取文件总长度
                        { readLength = it } != -1 && currProxyId == latestProxyId) {
                    try {
                        if (firstData) {
                            firstData = false
                            val str = String(remoteReply, Charset.forName("utf-8"))
                            val pattern = Pattern.compile("Content-Length:\\s*(\\d+)")
                            val matcher = pattern.matcher(str)
                            // gets the data size
                            // 获取数据大小
                            if (matcher.find()) {
                                fileTotalLength = matcher.group(1)?.toLong() ?: 0
                            }
                        }
                    } catch (e: Exception) {
                        // Header parsing is best-effort; keep streaming even when Content-Length is missing
                        // 响应头解析是尽力而为，缺少 Content-Length 也继续转发数据流
                        LogUtils.w("MediaPlayerProxy", "parse buffered response header failed", e)
                    }
                    // Writes data received from the remote socket into the local socket for the media player to play
                    // 把远程socket拿到的数据用本地socket写到media player中播放
                    try {
                        outLocalSocket.write(remoteReply, 0, readLength)
                        outLocalSocket.flush()
                    } catch (e: Exception) {
                        // The player may have stopped and closed its socket; keep the loop tolerant and let the next read decide
                        // 播放器可能已停止并关闭 socket，保持循环容错，由下一次读取决定是否结束
                        LogUtils.w("MediaPlayerProxy", "write to local socket failed", e)
                    }
                    // Computes the buffered value on the seek bar for the current playback and refreshes the progress bar
                    // 计算当前播放时，其在seek bar上的缓冲值,并刷新进度条
                    try {
                        cachedFileLength += readLength.toLong()
                        if (fileTotalLength > 0 && currProxyId == latestProxyId) {
                            currMusicCachedProgress = (cachedFileLength * 100.0f / fileTotalLength).toInt()
                            if (onCachedProgressUpdateListener != null && currMusicCachedProgress <= 100) {
                                onCachedProgressUpdateListener!!.updateCachedProgress(currMusicCachedProgress)
                            }
                        }
                    } catch (e: Exception) {
                        // Progress callbacks must never break the forwarding loop
                        // 进度回调绝不能中断转发循环
                        LogUtils.e("MediaPlayerProxy", "notify cached progress failed", e)
                    }
                    // Cache locally when local caching is needed
                    // 如果需要缓存数据到本地，就缓存到本地
                    if (needCacheAudio) {
                        try {
                            fileOutputStream?.write(remoteReply, 0, readLength)
                        } catch (e: Exception) {
                            // Cache write failures are not fatal; the player can keep streaming
                            // 缓存写入失败并不致命，播放器仍可继续边下边播
                            LogUtils.w("MediaPlayerProxy", "write audio cache file failed", e)
                        }
                    }
                }
                fileOutputStream!!.flush()
                if (onCachedProgressUpdateListener != null) {
                    onCachedProgressUpdateListener!!.updateCachedProgress(100)
                }
                // If the loop exited because of a song switch and the current progress is less than 1/4 of the seek bar maximum, clear the locally cached data for that song
                // 如果是因为切换音乐跳出循环的，当前音乐播放进度，小于 seek bar最大值的1/4，就把当前音乐缓存在本地的数据清除了
                if (currProxyId != latestProxyId && currPlayDegree < 25) {
                    bufferingMusicUrlList.remove(remoteUrl)
                    IoUtils.delete(file)
                }
            } catch (e: Exception) {
                // Stop and clean up when the client disconnects or a socket fails mid-stream
                // 客户端断开或 socket 中途失败时，停止转发并清理本次缓存
                LogUtils.w("MediaPlayerProxy", "stream forwarded data failed: $remoteUrl", e)
                if (file != null) {
                    IoUtils.delete(file)
                }
                bufferingMusicUrlList.remove(remoteUrl)
            } finally {
                inRemoteSocket.close()
                outLocalSocket.close()
                if (fileOutputStream != null) {
                    fileOutputStream.close()
                    // Handle after the audio file finishes caching
                    // 音频文件缓存完后处理
                    if (file != null && file.exists()) {
                        convertToRightAudioFile(file)
                        if (musicControlInterface != null) {
                            musicControlInterface!!.updateBufferFinishMusicPath(musicKey, file.path)
                            bufferingMusicUrlList.remove(remoteUrl)
                        }
                    }
                }
                localSocket.close()
                remoteSocket.close()
            }
        } catch (e: Exception) {
            // Reaching here means the proxy request could not even be established
            // 走到这里说明代理请求在建立阶段就失败了
            LogUtils.e("MediaPlayerProxy", "prepare proxy request failed: $remoteUrl", e)
            if (file != null) {
                IoUtils.delete(file)
            }
            bufferingMusicUrlList.remove(remoteUrl)
        }
    }

    /**
     * MusicControlInterface — Media playback.
     * MusicControlInterface — 媒体播放。
     * Local HTTP proxy player (reference for streaming while downloading): rewrites network audio URLs to the 127.0.0.1 local proxy, forwards real socket requests and caches progress and files; not wired into the main flow.
     * 本地 HTTP 代理播放器实现（边下边播参考代码）：把网络音频 URL 重写为 127.0.0.1 本地代理地址、转发真实 socket 请求并缓存进度与文件，当前未接入主流程。
     * Main members: updateBufferFinishMusicPath.
     * 主要成员：updateBufferFinishMusicPath。
     */
    interface MusicControlInterface {
        /**
         * Updates buffer finish music path.
         * 更新buffer finish 歌曲路径。
         * @param musicKey music key (String?)
         * @param musicKey 歌曲键（String?）
         * @param localPath local path (String?)
         * @param localPath 本地路径（String?）
         */
        fun updateBufferFinishMusicPath(musicKey: String?, localPath: String?)
    }

    /**
     * OnCachedProgressUpdateListener — Media playback.
     * OnCachedProgressUpdateListener — 媒体播放。
     * Local HTTP proxy player (reference for streaming while downloading): rewrites network audio URLs to the 127.0.0.1 local proxy, forwards real socket requests and caches progress and files; not wired into the main flow.
     * 本地 HTTP 代理播放器实现（边下边播参考代码）：把网络音频 URL 重写为 127.0.0.1 本地代理地址、转发真实 socket 请求并缓存进度与文件，当前未接入主流程。
     * Main members: updateCachedProgress.
     * 主要成员：updateCachedProgress。
     */
    interface OnCachedProgressUpdateListener {
        /**
         * Updates cached progress.
         * 更新cached 进度。
         * @param progress target progress value
         * @param progress 目标进度值
         */
        fun updateCachedProgress(progress: Int)
    }

    /**
     * Sets on cached progress update listener.
     * 设置on cached 进度更新监听器。
     * @param listener listener that receives the result or state change
     * @param listener 接收结果或状态变化的监听器
     */
    fun setCachedProgressUpdateListener(listener: OnCachedProgressUpdateListener?) {
        onCachedProgressUpdateListener = listener
    }

    /**
     * Releases the proxy player together with the local proxy server and cached state.
     * 释放代理播放器，同时关闭本地代理服务器并清理缓存状态。
     * Overrides MediaPlayer.release so exit() also closes the listening socket and drops callbacks.
     * 重写 MediaPlayer.release，使 exit() 同时关闭监听 socket 并清除回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun release() {
        // Close the proxy server socket so its accept() thread can exit
        // 关闭代理服务器 socket，使其 accept() 线程可以退出
        try {
            localServerSocket?.close()
        } catch (e: Exception) {
            // Closing is best-effort: the socket may already be closed by the accept thread
            // 关闭操作尽力而为：socket 可能已被 accept 线程关闭
            LogUtils.w("MediaPlayerProxy", "close local proxy socket failed", e)
        }
        localServerSocket = null
        // Drop buffering records and listener references
        // 清空缓冲记录与监听器引用
        bufferingMusicUrlList.clear()
        onCachedProgressUpdateListener = null
        super.release()
    }

    /**
     * Start the proxy server.
     * 启动代理服务器。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    fun startProxy() {
        Thread(Runnable {
            // listens for MediaPlayer requests: MediaPlayer -> proxy server
            // 监听 MediaPlayer 的请求：MediaPlayer -> 代理服务器
            try {
                val localSocket = localServerSocket!!.accept()
                // Obtain the real request info
                // 获得真实请求信息
                getTrueSocketRequestInfo(localSocket)
                // Ensure the remote socket address is created before continuing
                // 保证创建了远程socket地址再进行下一步
                while (remoteAddress == null) {
                    SystemClock.sleep(25)
                }
                // Sends a real socket request and returns remote_socket
                // 发送真实socket请求，并返回remote_socket
                val remoteSocket = sendRemoteRequest()
                // Handles real request info
                // 处理真实请求信息
                processTrueRequestInfo(remoteSocket, localSocket)
            } catch (e: Exception) {
                // A closed socket or a client disconnect ends this proxy request; cleanup happens in finally
                // 关闭 socket 或客户端断开都会结束本次代理请求，收尾在 finally 中完成
                LogUtils.w("proxy request ended: ${e.message}")
            } finally {
                if (localServerSocket != null) {
                    try {
                        localServerSocket!!.close()
                        localServerSocket = null
                    } catch (e: IOException) {
                        // Already closed by release() or the system; nothing left to clean up
                        // 可能已被 release() 或系统关闭，无需继续清理
                        LogUtils.w("MediaPlayerProxy", "close local proxy socket in finally failed", e)
                    }
                }
            }
        }).start()
    }

    /**
     * Convert into a valid audio file.
     * 转换为正确的音频文件。
     *
     * @param file
     * 目标文件
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun convertToRightAudioFile(file: File?) {
        var inputStream: InputStream? = null
        var fos: FileOutputStream? = null
        try {
            inputStream = FileInputStream(file)
            var read = 0
            while (read > -1) {
                val newRead = inputStream.read()
                if (read == 0 && newRead == 0) {
                    val bs = ByteArray(inputStream.available() + 2)
                    inputStream.read(bs, 2, bs.size - 2)
                    fos = FileOutputStream(file)
                    fos.write(bs)
                    fos.flush()
                    break
                }
                read = newRead
            }
        } catch (e: Exception) {
            // Conversion is optional: the original cache file stays usable when it fails
            // 转换属于可选优化：失败时保留原始缓存文件，仍可正常播放
            LogUtils.e("MediaPlayerProxy", "convert cached audio file failed: ${file?.path}", e)
        } finally {
            try {
                inputStream?.close()
                fos?.close()
            } catch (e: Exception) {
                // Streams are already leaving scope; only log the failed close
                // 流对象即将离开作用域，仅记录关闭失败
                LogUtils.w("MediaPlayerProxy", "close conversion streams failed", e)
            }
        }
    }

    /**
     * Companion object — Media playback.
     * 伴生对象 — 媒体播放。
     * Local HTTP proxy player (reference for streaming while downloading): rewrites network audio URLs to the 127.0.0.1 local proxy, forwards real socket requests and caches progress and files; not wired into the main flow.
     * 本地 HTTP 代理播放器实现（边下边播参考代码）：把网络音频 URL 重写为 127.0.0.1 本地代理地址、转发真实 socket 请求并缓存进度与文件，当前未接入主流程。
     * Main members: LOCALHOST, HTTP_PORT, SOCKET_TIMEOUT.
     * 主要成员：LOCALHOST、HTTP_PORT、SOCKET_TIMEOUT。
     */
    companion object {
        /**
         * localhost: immutable constant; initialized to "127.0.0.1".
         * localhost：不可变常量；初始值为 "127.0.0.1"。
         */
        private const val LOCALHOST = "127.0.0.1"
        /**
         * http port: immutable constant; initialized to 80.
         * HTTP port：不可变常量；初始值为 80。
         */
        private const val HTTP_PORT = 80
        /**
         * socket timeout: immutable constant; initialized to 5000.
         * 套接字超时：不可变常量；初始值为 5000。
         */
        private const val SOCKET_TIMEOUT = 5000
    }

    init {
        try {
            if (localServerSocket == null || localServerSocket!!.isClosed) {
                // Creates a local socket server to listen for media player requests and serve it data
                // 创建本地socket服务器，用来监听media player请求和给media player提供数据
                localServerSocket = ServerSocket()
                localServerSocket!!.reuseAddress = true
                val socketAddress = InetSocketAddress(InetAddress.getByName(LOCALHOST), localProxyPort)
                localServerSocket!!.bind(socketAddress)
            }
        } catch (e: Exception) {
            // The preferred port may be occupied; fall back to the next port once
            // 首选端口可能被占用，回退尝试下一个端口一次
            LogUtils.w("MediaPlayerProxy", "bind preferred proxy port $localProxyPort failed, retrying on ${localProxyPort + 1}", e)
            try {
                localProxyPort++
                localServerSocket = ServerSocket(localProxyPort, 0, InetAddress.getByName(LOCALHOST))
                localServerSocket!!.reuseAddress = true
            } catch (retryError: Exception) {
                // Both ports are unavailable: leave the socket null so startProxy() fails gracefully
                // 两个端口都不可用：保持 socket 为空，让 startProxy() 优雅失败
                LogUtils.e("MediaPlayerProxy", "bind fallback proxy port $localProxyPort failed", retryError)
            }
        }
    }
}