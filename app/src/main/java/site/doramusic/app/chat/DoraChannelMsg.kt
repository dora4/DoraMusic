/**
 * File: DoraChannelMsg.kt
 * 文件：DoraChannelMsg.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Generic chat room message entity (chatType fixed to 2): carries sequence, content, sender, timestamp and recall/delete state.
 * 职责：聊天室消息通用实体（固定 chatType=2）：承载消息序号、内容、发送者、时间戳与撤回/删除状态。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

/**
 * Chat room message entity; this is really a generic entity with chatType fixed to 2.
 * 聊天室消息实体，这个其实是通用实体类，固定chatType=2。
 *
 * Generic chat room message entity (chatType fixed to 2): carries sequence, content, sender, timestamp and recall/delete state.
 * 聊天室消息通用实体（固定 chatType=2）：承载消息序号、内容、发送者、时间戳与撤回/删除状态。
 * Main members: msgId, msgSeq, chatType, sessionId, senderId, senderName, senderAvatar, senderRole.
 * 主要成员：msgId、msgSeq、chatType、sessionId、senderId、senderName、senderAvatar、senderRole。
 */
data class DoraChannelMsg(

    /**
     * Message ID, unique.
     * 消息ID，不重复。
     */
    var msgId: Long = 0,

    /**
     * Message sequence number, atomically incremented per sessionId; the backend guarantees thread safety.
     * 消息序号，同一sessionId下，原子递增，由后端保证线程安全。
     */
    val msgSeq: Long = 0,

    /**
     * Chat type, 0 - private, 1 - group, 2 - chat room, 3 - customer support.
     * 聊天类型，0-私聊，1-群聊，2-聊天室，3-客服。
     */
    val chatType: Int = 2,

    /**
     * Session ID, a higher-level abstraction than the original roomId design; for chat rooms simply use the room ID.
     * 会话ID，相较于原roomId的设计，是更高级别的抽象，聊天室这里固定使用房间ID即可。
     */
    val sessionId: String = "",

    /**
     * Sender's ERC20 address.
     * 发送者的ERC20地址。
     */
    val senderId: String = "",

    /**
     * Sender's nickname.
     * 发送者的昵称。
     */
    val senderName: String = "",

    /**
     * URL of the sender's avatar.
     * 发送者头像的URL。
     */
    val senderAvatar: String = "",

    /**
     * Sender role, 0 - regular member.
     * 发送者角色，0-普通成员。
     */
    val senderRole: Int = 0,

    /**
     * 0 - text message, 100 - recalled message.
     * 0-文字消息，100-撤回消息。
     */
    var msgType: Int = 0,

    /**
     * Message content.
     * 消息内容。
     */
    var msgContent: String = "",

    /**
     * 0 - normal, 1 - recalled (only messages sent within 2 minutes can be recalled).
     * 0-正常，1-已撤回（仅发送不超过2分钟的消息可被撤回）。
     */
    var recall: Int = 0,

    /**
     * ALL - all channels (requires role != 0), ERC20 addresses separated by commas.
     * ALL-全频道（需要role不为0），ERC20地址逗号隔开。
     */
    val atUserIds: String? = null,

    /**
     * ID of the quoted/replied message.
     * 引用/回复的消息ID。
     */
    val replyMsgId: Long = 0,

    /**
     * Message timestamp.
     * 消息时间戳。
     */
    val ts: Long = System.currentTimeMillis(),
)