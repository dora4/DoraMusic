/**
 * File: ProxyPlayActivity.kt
 * 文件：ProxyPlayActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Relay page for external music files / NFC cards: parses the doramusic://play?url=... protocol and NDEF tags, and starts the foreground service to bring up the floating player.
 * 职责：外部音乐文件/NFC 卡片中转页：解析 doramusic://play?url=... 协议与 NDEF 标签，兼容启动前台服务拉起悬浮播放器。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import dora.util.IntentUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_URI
import site.doramusic.app.media.FloatingPlayer
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import java.nio.charset.StandardCharsets
import androidx.core.net.toUri
import dora.util.LogUtils
import site.doramusic.app.R

/**
 * Relay screen for tapping a music file / NFC music card, used to start the floating player. NFC write protocol: doramusic://play?url=xxx.
 * 点击音乐文件/NFC音乐卡片的中转的界面，用于启动悬浮播放器。NFC卡片写卡协议：doramusic://play?url=xxx。
 *
 * Relay page for external music files / NFC cards: parses the doramusic://play?url=... protocol and NDEF tags, and starts the foreground service to bring up the floating player.
 * 外部音乐文件/NFC 卡片中转页：解析 doramusic://play?url=... 协议与 NDEF 标签，兼容启动前台服务拉起悬浮播放器。
 * Main members: nfcAdapter, pendingIntent, hasNfcSupport, onCreate, initNfc, onResume, ndefFilter, intentFilters.
 * 主要成员：nfcAdapter、pendingIntent、hasNfcSupport、onCreate、initNfc、onResume、ndefFilter、intentFilters。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
class ProxyPlayActivity : Activity() {

    /**
     * NFC adapter: used by getDefaultAdapter, enableForegroundDispatch, disableForegroundDispatch; initialized to null; type NfcAdapter?.
     * nfc 适配器：被 getDefaultAdapter、enableForegroundDispatch、disableForegroundDispatch 使用；初始值为 null；类型为 NfcAdapter?。
     */
    private var nfcAdapter: NfcAdapter? = null

    /**
     * pending intent: used by getActivity, enableForegroundDispatch; type PendingIntent.
     * 待处理 Intent：被 getActivity、enableForegroundDispatch 使用；类型为 PendingIntent。
     */
    private lateinit var pendingIntent: PendingIntent
    
    /**
     * has NFC support: initialized to false.
     * 判断是否具有 nfc support：初始值为 false。
     */
    private var hasNfcSupport = false

    /**
     * scope: owns tracking requests launched by this relay page; type CoroutineScope.
     * 作用域：承载该中转页发起的埋点请求；类型为 CoroutineScope。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initializeNfc()
        handleIntent(intent)
    }

    /**
     * Initializes NFC.
     * 初始化nfc。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initializeNfc() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        hasNfcSupport = nfcAdapter != null
        if (!hasNfcSupport) {
            return
        }
        pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, javaClass).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
        )
    }

    /**
     * Callback for resume.
     * 恢复的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onResume() {
        super.onResume()
        if (hasNfcSupport && nfcAdapter?.isEnabled == true) {
            val ndefFilter = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED).apply {
                addDataScheme("doramusic")
            }
            val intentFilters = arrayOf(ndefFilter)
            val techLists = arrayOf(arrayOf(Ndef::class.java.name))
            nfcAdapter?.enableForegroundDispatch(this, pendingIntent, intentFilters, techLists)
        }
    }

    /**
     * Callback for pause.
     * 暂停的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    /**
     * Callback for new intent.
     * new Intent的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /**
     * Handles intent.
     * 处理Intent。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun handleIntent(intent: Intent?) {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (intent?.action) {
            Intent.ACTION_VIEW -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_PROXY_PLAYBACK,
                    mapOf(
                        "type" to "file"
                    )
                )
                val uri = intent.data ?: return
                startPlaybackFromUri(uri)
                finish()
            }
            NfcAdapter.ACTION_NDEF_DISCOVERED,
            NfcAdapter.ACTION_TAG_DISCOVERED,
            NfcAdapter.ACTION_TECH_DISCOVERED -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_PROXY_PLAYBACK,
                    mapOf(
                        "type" to "nfc"
                    )
                )
                if (!hasNfcSupport) {
                    Toast.makeText(this, getString(R.string.not_support_nfc), Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
                if (nfcAdapter?.isEnabled == false) {
                    Toast.makeText(this, getString(R.string.please_turn_on_nfc), Toast.LENGTH_SHORT).show()
                    val nfcSetting = Intent(android.provider.Settings.ACTION_NFC_SETTINGS)
                    startActivity(nfcSetting)
                    finish()
                    return
                }
                val tag: Tag? = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
                tag?.let { readNdefTag(it) }
                finish()
            }
            else -> {
                finish()
            }
        }
    }
    /**
     * Reads ndef tag.
     * 读取ndef 标签。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param tag tag (Tag)
     * @param tag 标签（Tag）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun readNdefTag(tag: Tag) {
        val ndef = Ndef.get(tag) ?: run {
            Toast.makeText(this@ProxyPlayActivity,
                getString(R.string.not_an_ndef_tag), Toast.LENGTH_SHORT).show()
            return
        }
        try {
            ndef.connect()
            val msg = ndef.ndefMessage ?: return
            ndef.close()
            msg.records.forEach { record ->
                if (record.tnf == NdefRecord.TNF_WELL_KNOWN
                    && record.type.contentEquals(NdefRecord.RTD_URI)
                ) {
                    val payload = record.payload
                    val prefix = payload[0].toInt()
                    val body = String(payload.copyOfRange(1, payload.size), StandardCharsets.UTF_8)
                    val fullUri = when (prefix) {
                        0x01 -> "http://www.$body"
                        0x02 -> "https://www.$body"
                        0x03 -> "http://$body"
                        0x04 -> "https://$body"
                        else -> body
                    }
                    // Supports doramusic:// as well as http/https
                    // 同时支持doramusic://和http/https
                    if (fullUri.startsWith("doramusic://")
                        || fullUri.startsWith("http://")
                        || fullUri.startsWith("https://")) {
                        val uri = fullUri.toUri()
                        startPlaybackFromUri(uri)
                    }
                }
            }
        } catch (e: Exception) {
            // Malformed intent data: tell the user the link could not be parsed and log the cause
            // Intent 数据格式错误：提示用户链接无法解析，并记录原因
            LogUtils.e("ProxyPlayActivity", "handle intent failed: $intent", e)
            Toast.makeText(this, getString(R.string.failed_to_read_tag), Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Starts play by URI.
     * 启动播放按 URI。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * @param uri URI (Uri)
     * @param uri URI 参数（类型 Uri）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun startPlaybackFromUri(uri: Uri) {
        if (IntentUtils.hasOverlayPermission(this)) {
            val serviceIntent = Intent(this, FloatingPlayer::class.java).apply {
                putExtra(EXTRA_URI, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startForegroundServiceCompat(serviceIntent)
        } else {
            startActivity(IntentUtils.getRequestOverlayPermissionIntent(packageName))
        }
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Cancel tracking requests so the finished relay page is not retained
        // 取消埋点请求，避免已结束的中转页被持有
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Starts foreground service compat.
     * 启动foreground 服务 compat。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun startForegroundServiceCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Starts a foreground or background service to keep playback or downloads alive
            // 启动前台或后台服务，维持播放或下载任务
            startForegroundService(intent)
        } else {
            // Starts a foreground or background service to keep playback or downloads alive
            // 启动前台或后台服务，维持播放或下载任务
            startService(intent)
        }
    }
}