/**
 * File: BettingDialog.kt
 * 文件：BettingDialog.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Quiz betting dialog: selects an option and chips, then submits the bet request.
 * 职责：竞猜下注对话框：选择选项与筹码并确认提交投注请求。
 * Role: Dialog UI
 * 角色：弹窗界面
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.TextView
import site.doramusic.app.R

/**
 * BettingDialog — Dialog UI.
 * BettingDialog — 弹窗界面。
 * Quiz betting dialog: selects an option and chips, then submits the bet request.
 * 竞猜下注对话框：选择选项与筹码并确认提交投注请求。
 * Main members: betTitle, optionName, odds, onConfirm, onCreate, view, title, content.
 * 主要成员：betTitle、optionName、odds、onConfirm、onCreate、view、title、content。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class BettingDialog(
    context: Context,
    private val betTitle: String,
    private val optionName: String,
    private val odds: String,
    private val onConfirm: (Long) -> Unit
) : Dialog(context) {

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestWindowFeature(Window.FEATURE_NO_TITLE)

        val view = LayoutInflater.from(context)
            .inflate(R.layout.dialog_bet, null)

        setContentView(view)

        window?.apply {

            // Transparent background
            // 背景透明
            setBackgroundDrawableResource(android.R.color.transparent)

            // Width
            // 宽度
            setLayout(
                (context.resources.displayMetrics.widthPixels * 0.88f).toInt(),
                WindowManager.LayoutParams.WRAP_CONTENT
            )
        }

        val title = view.findViewById<TextView>(R.id.tv_title)
        val content = view.findViewById<TextView>(R.id.tv_content)
        val oddsTv = view.findViewById<TextView>(R.id.tv_odds)
        val input = view.findViewById<EditText>(R.id.et_amount)
        val confirm = view.findViewById<TextView>(R.id.btn_confirm)

        title.text = betTitle
        content.text = "我的选择：$optionName"
        oddsTv.text = "赔率：$odds"

        confirm.setOnClickListener {

            val amount = input.text.toString()
                .toLongOrNull() ?: 0L

            if (amount > 0) {
                onConfirm(amount)
                dismiss()
            }
        }
    }
}