/**
 * File: NicknameDialog.kt
 * 文件：NicknameDialog.kt
 * Package: site.doramusic.app.ui.dialog
 * 包名：site.doramusic.app.ui.dialog
 * Responsibility: Quiz nickname dialog: validates the entered nickname and submits it to GuessingService.
 * 职责：竞猜昵称设置对话框：输入并校验昵称后提交 GuessingService。
 * Role: Dialog UI
 * 角色：弹窗界面
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.dialog

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.TextView
import site.doramusic.app.R

/**
 * NicknameDialog — Dialog UI.
 * NicknameDialog — 弹窗界面。
 * Quiz nickname dialog: validates the entered nickname and submits it to GuessingService.
 * 竞猜昵称设置对话框：输入并校验昵称后提交 GuessingService。
 * Main members: currentNickname, onConfirm, onCreate, view, title, input, confirm, nickname.
 * 主要成员：currentNickname、onConfirm、onCreate、view、title、input、confirm、nickname。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class NicknameDialog(
    context: Context,
    private val currentNickname: String,
    private val onConfirm: (String) -> Unit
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
            .inflate(R.layout.dialog_set_nickname, null)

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
        val input = view.findViewById<EditText>(R.id.et_nickname)
        val confirm = view.findViewById<TextView>(R.id.btn_confirm)

        title.text = context.getString(R.string.set_nickname)

        input.setText(currentNickname)
        input.setSelection(currentNickname.length)
        input.filters = arrayOf(InputFilter.LengthFilter(16))

        confirm.setOnClickListener {

            val nickname = input.text.toString()
                .trim()

            if (nickname.isEmpty()) {
                input.error = "昵称不能为空"
                return@setOnClickListener
            }

            onConfirm(nickname)
            dismiss()
        }
    }
}