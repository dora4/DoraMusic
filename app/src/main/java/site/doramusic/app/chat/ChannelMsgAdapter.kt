/**
 * File: ChannelMsgAdapter.kt
 * 文件：ChannelMsgAdapter.kt
 * Package: site.doramusic.app.chat
 * 包名：site.doramusic.app.chat
 * Responsibility: Adapter for the chat room message list: renders channel message entries per message type and displays their content.
 * 职责：聊天室消息列表适配器：根据消息类型渲染频道消息条目并展示消息内容。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.chat

import android.view.View
import android.widget.LinearLayout
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R

/**
 * ChannelMsgAdapter — List adapter.
 * ChannelMsgAdapter — 列表适配器。
 * Adapter for the chat room message list: renders channel message entries per message type and displays their content.
 * 聊天室消息列表适配器：根据消息类型渲染频道消息条目并展示消息内容。
 * Main members: erc20, showMsg, convert, isLeft.
 * 主要成员：erc20、showMsg、convert、isLeft。
 */
class ChannelMsgAdapter(val erc20: String) :
    BaseQuickAdapter<DoraChannelMsg, BaseViewHolder>(
        R.layout.item_channel_msg
    ) {

    /**
     * Shows message.
     * 显示消息。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param isShow is show (Boolean)
     * @param isShow 判断显示（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showMsg(holder: BaseViewHolder, isShow: Boolean) {
        if (isShow) {
            holder.getView<View>(R.id.ll_content).layoutParams.width =
                LinearLayout.LayoutParams.MATCH_PARENT
            holder.getView<View>(R.id.ll_content).layoutParams.height =
                LinearLayout.LayoutParams.WRAP_CONTENT
        } else {
            holder.getView<View>(R.id.ll_content).layoutParams.width = 0
            holder.getView<View>(R.id.ll_content).layoutParams.height = 0
        }
    }

    /**
     * Converts the target.
     * 转换目标。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (DoraChannelMsg)
     * @param item 条目（DoraChannelMsg）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: DoraChannelMsg) {
        val isLeft = item.senderId != erc20
        if (isLeft) {
            holder.setVisible(R.id.rl_left_content, true)
            holder.setGone(R.id.rl_right_content, true)
            holder.setText(R.id.tv_left_name, item.senderId)
            holder.setText(
                R.id.tv_left_content,
                if (item.msgType == 100) context.getString(R.string.recalled_a_message) else item.msgContent
            )
        } else {
            holder.setGone(R.id.rl_left_content, true)
            holder.setVisible(R.id.rl_right_content, true)
            holder.setText(
                R.id.tv_right_content,
                if (item.msgType == 100) context.getString(R.string.recalled_a_message) else item.msgContent
            )
        }
        showMsg(holder, item.recall == 0)
    }
}
