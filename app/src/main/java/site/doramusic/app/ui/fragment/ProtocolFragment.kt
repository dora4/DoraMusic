/**
 * File: ProtocolFragment.kt
 * 文件：ProtocolFragment.kt
 * Package: site.doramusic.app.ui.fragment
 * 包名：site.doramusic.app.ui.fragment
 * Responsibility: Privacy consent dialog fragment: shows the terms/privacy links with agree/decline callbacks and provides custom show/dismiss to work around a specific Fragment bug.
 * 职责：隐私协议确认对话框 Fragment：展示服务协议/隐私政策链接与同意/拒绝回调，并提供自定义 show/dismiss 以规避特定 Fragment bug。
 * Role: UI page (Fragment)
 * 角色：页面（Fragment）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.fragment

import android.app.DialogFragment
import android.app.FragmentManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.TextView

import site.doramusic.app.R
import androidx.core.graphics.drawable.toDrawable

/**
 * ProtocolFragment — UI page (Fragment).
 * ProtocolFragment — 页面（Fragment）。
 * Privacy consent dialog fragment: shows the terms/privacy links with agree/decline callbacks and provides custom show/dismiss to work around a specific Fragment bug.
 * 隐私协议确认对话框 Fragment：展示服务协议/隐私政策链接与同意/拒绝回调，并提供自定义 show/dismiss 以规避特定 Fragment bug。
 * Main members: callback, protocolCallback, tvProtocolPrivacyPolicy, tvProtocolServiceProtocol, tvProtocolDisagree, tvProtocolAgree, onCreateView, onViewCreated.
 * 主要成员：callback、protocolCallback、tvProtocolPrivacyPolicy、tvProtocolServiceProtocol、tvProtocolDisagree、tvProtocolAgree、onCreateView、onViewCreated。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class ProtocolFragment : DialogFragment(), View.OnClickListener {

    /**
     * callback: used by onAgree, onDisagree; initialized to null; type Callback?.
     * 回调：被 onAgree、onDisagree 使用；初始值为 null；类型为 Callback?。
     */
    private var callback: Callback? = null
    /**
     * protocol callback: used by onPrivacyPolicy, onServiceProtocol; initialized to null; type ProtocolCallback?.
     * 协议回调：被 onPrivacyPolicy、onServiceProtocol 使用；初始值为 null；类型为 ProtocolCallback?。
     */
    private var protocolCallback: ProtocolCallback? = null
    /**
     * tv protocol privacy policy: used by setOnClickListener; initialized to null; type TextView?.
     * tv 协议隐私 policy：被 setOnClickListener 使用；初始值为 null；类型为 TextView?。
     */
    private var tvProtocolPrivacyPolicy: TextView? = null
    /**
     * tv protocol service protocol: used by findViewById, setOnClickListener; initialized to null; type TextView?.
     * tv 协议服务协议：被 findViewById、setOnClickListener 使用；初始值为 null；类型为 TextView?。
     */
    private var tvProtocolServiceProtocol: TextView? = null
    /**
     * tv protocol disagree: used by setOnClickListener; initialized to null; type TextView?.
     * tv 协议 disagree：被 setOnClickListener 使用；初始值为 null；类型为 TextView?。
     */
    private var tvProtocolDisagree: TextView? = null
    /**
     * tv protocol agree: used by setOnClickListener; initialized to null; type TextView?.
     * tv 协议 agree：被 setOnClickListener 使用；初始值为 null；类型为 TextView?。
     */
    private var tvProtocolAgree: TextView? = null
    
    /**
     * Callback for create view.
     * 创建视图的回调。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * Annotations: @Deprecated.
     * 注解：@Deprecated。
     * @param Java" java ("Deprecated in)
     * @param Java" java" 参数（类型 "Deprecated in）
     */
    @Deprecated("Deprecated in Java")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        dialog!!.requestWindowFeature(Window.FEATURE_NO_TITLE)
        if (dialog!!.window != null) {
            dialog!!.window!!.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }
        return inflater.inflate(R.layout.fragment_protocol, container, false)
    }

    /**
     * Callback for view created.
     * 视图 created的回调。
     * Annotations: @Deprecated.
     * 注解：@Deprecated。
     * @param Java" java ("Deprecated in)
     * @param Java" java" 参数（类型 "Deprecated in）
     */
    @Deprecated("Deprecated in Java")
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)
        tvProtocolAgree =
            view.findViewById<View>(R.id.tv_protocol_agree) as TextView
        tvProtocolDisagree =
            view.findViewById<View>(R.id.tv_protocol_disagree) as TextView
        tvProtocolPrivacyPolicy = view.findViewById<TextView>(R.id.tv_protocol_privacy_policy)!!
        tvProtocolServiceProtocol = view.findViewById(R.id.tv_protocol_service_protocol)
        tvProtocolPrivacyPolicy!!.setOnClickListener(this)
        tvProtocolServiceProtocol!!.setOnClickListener(this)
        tvProtocolAgree!!.setOnClickListener(this)
        tvProtocolDisagree!!.setOnClickListener(this)
    }

    /**
     * Callback for start.
     * 启动的回调。
     * Annotations: @Deprecated.
     * 注解：@Deprecated。
     * @param Java" java ("Deprecated in)
     * @param Java" java" 参数（类型 "Deprecated in）
     */
    @Deprecated("Deprecated in Java")
    override fun onStart() {
        super.onStart()
        isCancelable = false
        val window = dialog!!.window
        window?.setLayout(
            (getLcdWidth(
                context
            ) * 0.9).toInt(),
            (getLcdHeight(
                context
            ) * 0.75).toInt()
        )
    }

    /**
     * Callback for click.
     * 点击的回调。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param v parameter of type View
     * @param v 类型为 View 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onClick(v: View) {
        if (v.id == R.id.tv_protocol_agree) {
            if (callback != null) {
                dismissDialog()
                callback!!.onAgree()
            }
        } else if (v.id == R.id.tv_protocol_disagree) {
            callback?.onDisagree()
        } else if (v.id == R.id.tv_protocol_privacy_policy) {
            protocolCallback?.onPrivacyPolicy()
        } else if (v.id == R.id.tv_protocol_service_protocol) {
            protocolCallback?.onServiceProtocol()
        }
    }

    /**
     * To work around mainActivity calling show after onSaveInstanceState,
     * 为了解决:mainActivity调用onSaveInstanceState以后又调用了show方法,
     * the "Can not perform this action after onSaveInstanceState" error
     * 出现的Can not perform this action after onSaveInstanceState
     * this exception (use commitAllowingStateLoss instead of commit)
     * 这个异常(不应该用commit ,而是用commitAllowingStateLoss)
     */
    
    /**
     * Shows the target.
     * 显示目标。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * Annotations: @Deprecated.
     * 注解：@Deprecated。
     * @param Java" java ("Deprecated in)
     * @param Java" java" 参数（类型 "Deprecated in）
     */
    @Deprecated("Deprecated in Java")
    override fun show(
        manager: FragmentManager,
        tag: String?
    ) {
        try {
            super.show(manager, tag)
        } catch (e: Exception) { //do nothing
        }
    }

    /**
     * Note: do not call super.dismiss(), same bug as show() above
     * 注意,不要用super.dismiss(), bug同上show()
     * super.onDismiss is fine
     * super.onDismiss就没问题
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun dismissDialog() {
        if (activity != null && !activity!!.isFinishing) {
            super.dismissAllowingStateLoss()
        }
    }

    /**
     * Callback — UI page (Fragment).
     * Callback — 页面（Fragment）。
     * Privacy consent dialog fragment: shows the terms/privacy links with agree/decline callbacks and provides custom show/dismiss to work around a specific Fragment bug.
     * 隐私协议确认对话框 Fragment：展示服务协议/隐私政策链接与同意/拒绝回调，并提供自定义 show/dismiss 以规避特定 Fragment bug。
     * Main members: onAgree, onDisagree.
     * 主要成员：onAgree、onDisagree。
     */
    interface Callback {
        /**
         * Callback for agree.
         * agree的回调。
         */
        fun onAgree()
        /**
         * Callback for disagree.
         * disagree的回调。
         */
        fun onDisagree()
    }

    /**
     * ProtocolCallback — UI page (Fragment).
     * ProtocolCallback — 页面（Fragment）。
     * Privacy consent dialog fragment: shows the terms/privacy links with agree/decline callbacks and provides custom show/dismiss to work around a specific Fragment bug.
     * 隐私协议确认对话框 Fragment：展示服务协议/隐私政策链接与同意/拒绝回调，并提供自定义 show/dismiss 以规避特定 Fragment bug。
     * Main members: onServiceProtocol, onPrivacyPolicy.
     * 主要成员：onServiceProtocol、onPrivacyPolicy。
     */
    interface ProtocolCallback {
        /**
         * Callback for service protocol.
         * 服务协议的回调。
         */
        fun onServiceProtocol()
        /**
         * Callback for privacy policy.
         * 隐私 policy的回调。
         */
        fun onPrivacyPolicy()
    }

    /**
     * Sets callback.
     * 设置回调。
     * @param callback callback that receives the result
     * @param callback 接收结果回调的对象
     */
    fun setCallback(callback: Callback) {
        this.callback = callback
    }

    /**
     * Sets protocol callback.
     * 设置协议回调。
     * @param protocolCallback protocol callback, receiving result or state-change notifications
     * @param protocolCallback 协议回调，用于接收结果或状态变化通知
     */
    fun setProtocolCallback(protocolCallback: ProtocolCallback?) {
        this.protocolCallback = protocolCallback
    }

    /**
     * Companion object — UI page (Fragment).
     * 伴生对象 — 页面（Fragment）。
     * Privacy consent dialog fragment: shows the terms/privacy links with agree/decline callbacks and provides custom show/dismiss to work around a specific Fragment bug.
     * 隐私协议确认对话框 Fragment：展示服务协议/隐私政策链接与同意/拒绝回调，并提供自定义 show/dismiss 以规避特定 Fragment bug。
     * Main members: getLcdWidth, getLcdHeight.
     * 主要成员：getLcdWidth、getLcdHeight。
     */
    companion object {

        /**
         * Returns lcd width.
         * 返回lcd width。
         * @param context Android Context used to reach resources and services
         * @param context Android 上下文，用于访问资源与系统服务
         * @return the resulting int
         * @return 返回int
         */
        fun getLcdWidth(context: Context): Int {
            return context.resources
                ?.displayMetrics
                ?.widthPixels ?: 0
        }

        /**
         * Returns lcd height.
         * 返回lcd height。
         * @param context Android Context used to reach resources and services
         * @param context Android 上下文，用于访问资源与系统服务
         * @return the resulting int
         * @return 返回int
         */
        fun getLcdHeight(context: Context): Int {
            return context.resources
                ?.displayMetrics
                ?.heightPixels ?: 0
        }
    }
}