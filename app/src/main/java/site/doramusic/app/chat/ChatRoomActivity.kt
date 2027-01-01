/**
 * File: ChatRoomActivity.kt
 * 文件：ChatRoomActivity.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Chat room page: fetches the newest page on entry, loads history on scroll up, handles recall events and starts/stops the WebSocket with the lifecycle.
 * 职责：聊天室页面：进入时拉取最新一页消息、上滑加载历史、处理撤回事件与生命周期内 WebSocket 连接启停。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.alibaba.android.arouter.facade.annotation.Route
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.listener.OnItemChildLongClickListener
import com.dorachat.auth.ApiCode
import dora.http.DoraHttp.net
import dora.http.DoraHttp.rxResult
import dora.util.DensityUtils
import dora.util.IntentUtils
import dora.util.RxBus
import dora.util.StatusBarUtils
import dora.util.ViewUtils
import dora.widget.DoraPopupWindow
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_ERC20
import site.doramusic.app.conf.AppConfig.Companion.PRODUCT_NAME
import site.doramusic.app.databinding.ActivityChatRoomBinding
import site.doramusic.app.http.SecureRequestBuilder
import site.doramusic.app.ui.activity.BaseSkinActivity
import site.doramusic.app.util.ThemeSelector

/**
 * ChatRoomActivity — UI screen (Activity).
 * ChatRoomActivity — 界面（Activity）。
 * Chat room page: fetches the newest page on entry, loads history on scroll up, handles recall events and starts/stops the WebSocket with the lifecycle.
 * 聊天室页面：进入时拉取最新一页消息、上滑加载历史、处理撤回事件与生命周期内 WebSocket 连接启停。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: erc20, adapter, loadingHistory, noMoreHistory, lastMsgSeq, getLayoutId, onSetStatusBar, skinThemeColor.
 * 主要成员：erc20、adapter、loadingHistory、noMoreHistory、lastMsgSeq、getLayoutId、onSetStatusBar、skinThemeColor。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_CHAT_ROOM)
class ChatRoomActivity : BaseSkinActivity<ActivityChatRoomBinding>() {

    /**
     * erc 20: used by getStringExtra; type String.
     * erc20：被 getStringExtra 使用；类型为 String。
     */
    private lateinit var erc20: String

    /**
     * adapter: used by setData; type ChannelMsgAdapter.
     * 适配器：被 setData 使用；类型为 ChannelMsgAdapter。
     */
    private lateinit var adapter: ChannelMsgAdapter

    /**
     * loading history: initialized to false.
     * loading history：初始值为 false。
     */
    private var loadingHistory = false

    /**
     * no more history: initialized to false.
     * no more history：初始值为 false。
     */
    private var noMoreHistory = false

    /**
     * last message seq: initialized to null; type Long?.
     * 最后一个消息 seq：初始值为 null；类型为 Long?。
     */
    private var lastMsgSeq: Long? = null

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_chat_room
    }

    /**
     * Callback for set status bar.
     * 设置状态栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetStatusBar() {
        val skinThemeColor = ThemeSelector.getThemeColor(this)
        StatusBarUtils.setStatusBarColor(this, skinThemeColor)
    }

    /**
     * Callback for get extras.
     * 获取 extras的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param action action (String?)
     * @param action 操作（String?）
     * @param bundle data bundle
     * @param bundle 数据 Bundle
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onGetExtras(action: String?, bundle: Bundle?, intent: Intent) {
        erc20 = IntentUtils.getStringExtra(intent, EXTRA_ERC20)
    }

    /**
     * Callback for create.
     * 创建的回调。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the chat screen awake
        // 保持聊天界面不熄屏
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onCreate(savedInstanceState)
    }

    /**
     * Callback for start.
     * 启动的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onStart() {
        super.onStart()
        ChatWsManager.connect(AppConfig.URL_WS_CHAT)
    }

    /**
     * Callback for stop.
     * 停止的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onStop() {
        super.onStop()
        ChatWsManager.close()
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        super.onDestroy()
        // fallback only, not part of the main logic
        // 仅作兜底，不属于主逻辑
        ChatWsManager.close()
    }

    /**
     * Handles recall event.
     * 处理recall 事件。
     * @param chatMsg chat message (DoraChannelMsg)
     * @param chatMsg 聊天消息（DoraChannelMsg）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun handleRecallEvent(chatMsg: DoraChannelMsg) {
        val recalledMsgId = chatMsg.msgContent.toLongOrNull() ?: return
        runOnUiThread {
            val list = adapter.data
            for (i in list.indices) {
                val target = list[i]
                if (target.msgId == recalledMsgId) {
                    target.recall = 1
                    target.msgContent = getString(R.string.msg_recalled)
                    adapter.setData(i, target)
                    break
                }
            }
        }
    }

    /**
     * Checks whether auto dispose.
     * 判断是否自动 dispose。
     * @return true when auto dispose holds
     * @return 当自动 dispose成立时为 true
     */
    override fun isAutoDispose(): Boolean {
        return true
    }

    /**
     * On first entry, fetch the newest page.
     * 首次进入，拉最新一页。
     *
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadLatestData() {
        loadingHistory = true
        net {
            val req = ReqChannelMsgList(roomId = PRODUCT_NAME, cursor = null, limit = 20)
            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                ?: return@net
            val data = rxResult(ChatService::class) {
                getChannelMessageList(body.toRequestBody())
            }?.data
            val list = data?.list ?: emptyList()
            if (list.isNotEmpty()) {
                val uiList = list.reversed()
                ChannelMsgDispatcher.initializeMaxSequence(
                    uiList.maxOf { it.msgSeq }
                )
                // records the earliest entry
                // 记录最早的一条
                lastMsgSeq = uiList.first().msgSeq
                adapter.setList(uiList)
                mBinding.recyclerView.scrollToPosition(adapter.itemCount - 1)
            } else {
                noMoreHistory = true
            }
            loadingHistory = false
        }
    }

    /**
     * Fetch message history.
     * 拉历史消息。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadPlaybackHistory() {
        if (lastMsgSeq == null) return
        loadingHistory = true
        net {
            val req = ReqChannelMsgList(roomId = PRODUCT_NAME, cursor = lastMsgSeq, limit = 20)
            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                ?: return@net
            val data = rxResult(ChatService::class) {
                getChannelMessageList(body.toRequestBody())
            }?.data
            val list = data?.list ?: emptyList()
            if (list.isEmpty()) {
                noMoreHistory = true
            } else {
                val uiList = list.reversed()
                runOnUiThread {
                    val oldFirstPos =
                        (mBinding.recyclerView.layoutManager as LinearLayoutManager)
                            .findFirstVisibleItemPosition()
                    adapter.addData(0, uiList)
                    lastMsgSeq = uiList.first().msgSeq
                    // Keep the visual position from jumping
                    // 保持视觉位置不跳
                    mBinding.recyclerView.scrollToPosition(oldFirstPos + uiList.size)
                }
            }
            loadingHistory = false
        }
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityChatRoomBinding)
     * @param binding 绑定（ActivityChatRoomBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityChatRoomBinding) {
        // First thing on entering a room: reset seq
        // 进房间第一件事，重置seq
        ChannelMsgDispatcher.reset()
        ThemeSelector.applyViewThemeStyle(binding.titlebar)
        adapter = ChannelMsgAdapter(erc20)
        binding.recyclerView.layoutManager = LinearLayoutManager(this).apply {
            // starts from the bottom like a chat
            // 像聊天一样从底部开始
            stackFromEnd = true
        }
        binding.recyclerView.adapter = adapter
        binding.recyclerView.itemAnimator = null
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val lm = recyclerView.layoutManager as LinearLayoutManager
                if (lm.findFirstVisibleItemPosition() == 0 &&
                    !loadingHistory &&
                    !noMoreHistory
                ) {
                    loadPlaybackHistory()
                }
            }
        })
        loadLatestData()
        adapter.addChildLongClickViewIds(R.id.rl_left_content, R.id.rl_right_content)
        adapter.setOnItemChildLongClickListener(object : OnItemChildLongClickListener {
            override fun onItemChildLongClick(
                adapter: BaseQuickAdapter<*, *>,
                view: View,
                position: Int
            ): Boolean {
                val popup = DoraPopupWindow.create(this@ChatRoomActivity)
                    .contentView(R.layout.view_popup_msg_op)
                    .cornerRadius(12f)
                    .backgroundColor(Color.WHITE)
                    .build()
                popup.show(view, DensityUtils.DP60, -DensityUtils.DP60)
                val tvMsgRecall = popup.contentView.findViewById<TextView>(R.id.tv_msg_recall)
                val tvMsgDelete = popup.contentView.findViewById<TextView>(R.id.tv_msg_delete)
                tvMsgRecall.setOnClickListener(object : View.OnClickListener {
                    override fun onClick(v: View?) {
                        popup.dismiss()
                        net {
                            val msg = adapter.getItem(position) as DoraChannelMsg
                            val req = ReqRecallChannelMsg(roomId = PRODUCT_NAME, msgId = msg.msgId)
                            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                                ?: return@net
                            val resp = rxResult(ChatService::class) { recallMessage(body.toRequestBody()) }
                            if (resp != null) {
                                if (resp.code != ApiCode.SUCCESS) {
                                    showLongToast(resp.msg)
                                }
                            }
                        }
                    }
                })
                tvMsgDelete.setOnClickListener(object : View.OnClickListener {
                    override fun onClick(v: View?) {
                        popup.dismiss()
                        net {
                            val msg = adapter.getItem(position) as DoraChannelMsg
                            val req = ReqDeleteChannelMsg(roomId = PRODUCT_NAME, msgId = msg.msgId)
                            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                                ?: return@net
                            val resp = rxResult(ChatService::class) { deleteMessage(body.toRequestBody()) }
                            if (resp != null) {
                                if (resp.code != ApiCode.SUCCESS) {
                                    showLongToast(resp.msg)
                                } else {
                                    val ok = resp.data as Boolean
                                    if (ok) {
                                        runOnUiThread {
                                            adapter.removeAt(position)
                                        }
                                    }
                                }
                            }
                        }
                    }
                })
                return true
            }
        })
        binding.recyclerView.scrollToPosition(adapter.itemCount - 1)
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(RxBus.getInstance()
            .toObservable(ChannelMsgEvent::class.java)
            .subscribe { event ->
                val msg = event.msg
                // Not the current room, ignore; in chat rooms everything belongs to the current room 😂
                // 不是当前房间，直接忽略，聊天室这里都是当前房间的😂
                if (msg.sessionId != PRODUCT_NAME) return@subscribe
                // Recall event
                // 撤回事件
                if (msg.msgType == 100) {
                    handleRecallEvent(msg)
                }
                // Own messages are not accepted
                // 自己发送的不收
                if (msg.senderId == erc20 && msg.msgType != 100) return@subscribe
                val uiMsg = DoraChannelMsg(
                    msgId = msg.msgId,
                    msgSeq = msg.msgSeq,
                    chatType = 2,
                    sessionId = msg.sessionId,
                    senderId = msg.senderId,
                    senderName = msg.senderName,
                    senderAvatar = msg.senderAvatar,
                    senderRole = msg.senderRole,
                    msgType = msg.msgType,
                    msgContent = msg.msgContent,
                    // only kept for logical completeness; if a push arrives the message was not recalled
                    // 仅为逻辑完整性保留；若收到推送说明消息未被撤回
                    recall = msg.recall,
                    // only kept for logical completeness, currently unused
                    // 仅为逻辑完整性保留，当前未使用
                    atUserIds = msg.atUserIds,
                    // only kept for logical completeness, currently unused
                    // 仅为逻辑完整性保留，当前未使用
                    replyMsgId = msg.replyMsgId,
                    // the server timestamp wins
                    // 以服务端时间戳为准
                    ts = msg.ts
                )
                runOnUiThread {
                    adapter.addData(uiMsg)
                    binding.recyclerView.scrollToPosition(adapter.itemCount - 1)
                }
            })
        binding.btnSend.setOnClickListener {
            val content = ViewUtils.getText(binding.etInput)
            if (content.isBlank()) return@setOnClickListener
            val req = ReqSendChannelMsg(roomId = PRODUCT_NAME, msgType = 0, msgContent = content)
            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC)
                ?: return@setOnClickListener
            net {
                val result = rxResult(ChatService::class) { sendMessage(body.toRequestBody()) }?.data
                if (result != null) {
                    val localMsg = DoraChannelMsg(
                        msgId = result.msgId,
                        msgSeq = result.msgSeq,
                        chatType = 2,
                        sessionId = PRODUCT_NAME,
                        senderId = erc20,
                        // taken from UserManager, not considered for now
                        // 取自 UserManager，暂不考虑
                        senderName = erc20,
                        senderAvatar = "", // taken from UserManager, not considered for now
                        senderRole = 0,
                        msgType = 0,
                        msgContent = content,
                        recall = 0,
                        ts = System.currentTimeMillis()
                    )
                    adapter.addData(localMsg)
                    binding.recyclerView.scrollToPosition(adapter.itemCount - 1)
                    // Clear the input field
                    // 清空输入框的内容
                    binding.etInput.setText("")
                } else {
                    showLongToast(getString(R.string.msg_not_sent))
                }
            }
        }
    }
}