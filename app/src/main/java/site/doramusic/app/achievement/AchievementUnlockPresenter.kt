package site.doramusic.app.achievement

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import site.doramusic.app.achievement.event.AchieveToast
import site.doramusic.app.achievement.event.AchievementUnlockBus
import site.doramusic.app.achievement.ui.AchievementQueueDialog
import java.lang.ref.WeakReference

/**
 * 解锁提示的**流消费者**：collect [AchievementUnlockBus.events] → 维护展示队列 → 逐个弹卡片。
 *
 * 为什么消费方自己排队：事件流是「广播」，页面/埋点/调试面板都可能订阅；
 * 弹窗只能串行展示，所以队列属于 Presenter，而不是塞回 Bus 里（Bus 里再放 Deque 就退化成回调了）。
 *
 * 生命周期：页面 onPostResume attach / onPause detach；detach 会关掉当前弹窗并清空待展示，
 * 避免 Activity 销毁后还拿着旧 Window 去 show。
 */
object AchievementUnlockPresenter {

    private const val BOOT_DELAY_MS = 800L
    private const val MAX_PENDING = 8

    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var host: WeakReference<Activity>? = null
    @SuppressLint("StaticFieldLeak")
    private var dialog: AchievementQueueDialog? = null
    private var attachedAt = 0L

    private val pending = ArrayDeque<AchieveToast>(MAX_PENDING)

    private val _claimable = MutableStateFlow(0)
    val claimable: StateFlow<Int> = _claimable.asStateFlow()

    private var provider: (() -> Int)? = null

    init {
        // 事件流唯一消费入口：解锁 → 入队 → 有宿主就立刻尝试展示
        // 用 runCatching 兜底：JVM 单测/无 Main 调度器的环境不应因为订阅失败直接崩主线程
        runCatching {
            scope.launch {
                AchievementUnlockBus.events.collect { onToast(it) }
            }
        }
    }

    fun bindClaimableProvider(p: () -> Int) {
        provider = p
        refreshClaimable()
    }

    fun refreshClaimable() {
        provider?.let { runCatching { _claimable.value = it() } }
    }

    fun notifyClaimableChanged(count: Int) {
        _claimable.value = count
    }

    fun attach(activity: Activity) {
        host = WeakReference(activity)
        attachedAt = System.currentTimeMillis()
        refreshClaimable()
        // 冷启动保护：避免刚进页面就和入场动画抢焦点
        main.postDelayed({ tryShow() }, BOOT_DELAY_MS)
    }

    fun detach(activity: Activity) {
        if (host?.get() !== activity) return
        host = null
        dialog?.dismiss()
        dialog = null
        pending.clear()
        main.removeCallbacksAndMessages(null)
    }

    /** 引擎解锁后调用：只刷新入口红点；弹窗由事件流驱动，不再从队列取 */
    fun notifyUnlocked() {
        refreshClaimable()
    }

    private fun onToast(t: AchieveToast) {
        val current = dialog
        if (current?.isShowing == true) {
            // 已有弹窗在展示：追加到当前队列末尾，作为可翻到的「下一个」
            current.append(listOf(t))
            return
        }
        if (pending.size >= MAX_PENDING) pending.removeFirst()
        pending.addLast(t)
        tryShow()
    }

    private fun tryShow() {
        val act = host?.get() ?: return
        if (act.isFinishing) return
        if (dialog?.isShowing == true) return
        if (System.currentTimeMillis() - attachedAt < BOOT_DELAY_MS) return
        // 把当前待展示的一批一次性交给弹窗，在弹窗内翻页，不再逐张关闭重弹
        val batch = pending.toList()
        pending.clear()
        if (batch.isEmpty()) return
        val d = AchievementQueueDialog(act, batch) { onDialogClosed() }
        dialog = d
        d.show()
    }

    /** 弹窗关闭后清引用并尝试展示下一批；detach 期间 host 已空，tryShow 会直接返回 */
    private fun onDialogClosed() {
        dialog = null
        tryShow()
    }
}
