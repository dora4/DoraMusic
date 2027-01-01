/**
 * File: AchievementUnlockPresenter.kt
 * 文件：AchievementUnlockPresenter.kt
 * Package: site.doramusic.app.achievement
 * 包名：site.doramusic.app.achievement
 * Responsibility: Stream consumer for unlock prompts: collects AchievementUnlockBus events, maintains the display queue, drives the queue dialog and entry badge, and handles page attach/detach and showing the next item after a dialog closes.
 * 职责：解锁提示的流消费者：collect AchievementUnlockBus 事件、维护展示队列、驱动队列弹窗与入口红点刷新，并处理页面绑定/解绑与弹窗关闭后的下一条展示。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Handler
import android.os.Looper
import dora.util.LogUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import site.doramusic.app.achievement.event.AchToast
import site.doramusic.app.achievement.event.AchievementUnlockBus
import site.doramusic.app.achievement.ui.AchievementQueueDialog
import java.lang.ref.WeakReference

/**
 * **Stream consumer** for unlock prompts: collects [AchievementUnlockBus.events] -> maintains a display queue -> shows cards one by one.
 * 解锁提示的**流消费者**：collect [AchievementUnlockBus.events] → 维护展示队列 → 逐个弹卡片。
 *
 * Why the consumer queues itself: the event stream is a broadcast, and pages, analytics and debug panels may all subscribe;
 * 为什么消费方自己排队：事件流是「广播」，页面/埋点/调试面板都可能订阅；
 * Dialogs can only be shown serially, so the queue belongs to the Presenter rather than the Bus (a Deque in the Bus would just degrade into callbacks).
 * 弹窗只能串行展示，所以队列属于 Presenter，而不是塞回 Bus 里（Bus 里再放 Deque 就退化成回调了）。
 *
 * Lifecycle: the page attaches in onPostResume and detaches in onPause; detach closes the current dialog and clears pending items,
 * 生命周期：页面 onPostResume attach / onPause detach；detach 会关掉当前弹窗并清空待展示，
 * Avoids showing a dialog with a stale Window after the Activity is destroyed.
 * 避免 Activity 销毁后还拿着旧 Window 去 show。
 *
 * Stream consumer for unlock prompts: collects AchievementUnlockBus events, maintains the display queue, drives the queue dialog and entry badge, and handles page attach/detach and showing the next item after a dialog closes.
 * 解锁提示的流消费者：collect AchievementUnlockBus 事件、维护展示队列、驱动队列弹窗与入口红点刷新，并处理页面绑定/解绑与弹窗关闭后的下一条展示。
 * Main members: BOOT_DELAY_MS, MAX_PENDING, main, scope, host, dialog, attachedAt, pending.
 * 主要成员：BOOT_DELAY_MS、MAX_PENDING、main、scope、host、dialog、attachedAt、pending。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work; Clamps values to safe bounds.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务；对数值做安全边界钳制。
 */
object AchievementUnlockPresenter {

    /**
     * boot delay ms: used by postDelayed, currentTimeMillis; immutable constant; initialized to 800L.
     * boot 延时 ms：被 postDelayed、currentTimeMillis 使用；不可变常量；初始值为 800L。
     */
    private const val BOOT_DELAY_MS = 800L

    /**
     * max pending: used by removeFirst; immutable constant; initialized to 8.
     * 最大待处理：被 removeFirst 使用；不可变常量；初始值为 8。
     */
    private const val MAX_PENDING = 8

    /**
     * main: used by getMainLooper, postDelayed, removeCallbacksAndMessages; initialized to Handler(Looper.getMainLooper()).
     * main：被 getMainLooper、postDelayed、removeCallbacksAndMessages 使用；初始值为 Handler(Looper.getMainLooper())。
     */
    private val main = Handler(Looper.getMainLooper())

    /**
     * Holds the current scope.
     * 保存当前的作用域。
     */
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /**
     * host: used by get; initialized to null; type WeakReference<Activity>?.
     * host：被 get 使用；初始值为 null；类型为 WeakReference<Activity>?。
     */
    private var host: WeakReference<Activity>? = null

    /**
     * dialog: used by dismiss; initialized to null; type AchievementQueueDialog?.
     * 对话框：被 dismiss 使用；初始值为 null；类型为 AchievementQueueDialog?。
     */
    @SuppressLint("StaticFieldLeak")
    private var dialog: AchievementQueueDialog? = null

    /**
     * attached at: used by currentTimeMillis; initialized to 0L.
     * attached at：被 currentTimeMillis 使用；初始值为 0L。
     */
    private var attachedAt = 0L

    /**
     * pending: used by clear, removeFirst, addLast, toList; initialized to ArrayDeque<AchieveToast>(MAX_PENDING).
     * 待处理：被 clear、removeFirst、addLast、toList 使用；初始值为 ArrayDeque<AchieveToast>(MAX_PENDING)。
     */
    private val pending = ArrayDeque<AchToast>(MAX_PENDING)

    /**
     * claimable: used by asStateFlow; initialized to MutableStateFlow(0).
     * 可领取：被 asStateFlow 使用；初始值为 MutableStateFlow(0)。
     */
    private val _claimable = MutableStateFlow(0)

    /**
     * claimable: used by asStateFlow; initialized to _claimable.asStateFlow(); type StateFlow<Int>.
     * 可领取：被 asStateFlow 使用；初始值为 _claimable.asStateFlow()；类型为 StateFlow<Int>。
     */
    val claimable: StateFlow<Int> = _claimable.asStateFlow()

    /**
     * provider: initialized to null; type (() -> Int)?.
     * 提供者：初始值为 null；类型为 (() -> Int)?。
     */
    private var provider: (() -> Int)? = null

    init {
        // The single consumer of the event stream: unlock -> enqueue -> show immediately if a host exists
        // 事件流唯一消费入口：解锁 → 入队 → 有宿主就立刻尝试展示
        // Guarded with runCatching: JVM unit tests or environments without a Main dispatcher must not crash the main thread on a failed subscription
        // 用 runCatching 兜底：JVM 单测/无 Main 调度器的环境不应因为订阅失败直接崩主线程
        runCatching {
            // Launches a coroutine so the caller is not blocked
            // 启动协程执行，避免阻塞调用方
            scope.launch {
                AchievementUnlockBus.events.collect { onToast(it) }
            }
        }.onFailure {
            // A missing Main dispatcher means no unlock toast can be shown; keep the app alive and log it
            // 缺少 Main 调度器时无法展示解锁提示；保证应用不崩溃并记录原因
            LogUtils.w("AchievementUnlockPresenter", "start unlock toast collector failed", it)
        }
    }

    /**
     * Binds claimable provider.
     * 绑定可领取提供者。
     * @param p parameter of type () -> Int
     * @param p 类型为 () -> Int 的参数
     */
    fun bindClaimableProvider(p: () -> Int) {
        provider = p
        refreshClaimableAchievements()
    }

    /**
     * Refreshes claimable.
     * 刷新可领取。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     */
    fun refreshClaimableAchievements() {
        provider?.let {
            runCatching { _claimable.value = it() }.onFailure { error ->
                // The badge count stays at its previous value when the provider fails
                // provider 失败时徽标数量保持上一次的值
                LogUtils.w("AchievementUnlockPresenter", "refresh claimable count failed", error)
            }
        }
    }

    /**
     * Notifies claimable changed.
     * 通知可领取变化。
     * @param count number of items
     * @param count 条目数量
     */
    fun notifyClaimableChanged(count: Int) {
        _claimable.value = count
    }

    /**
     * Handles attach.
     * 处理附着。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     */
    fun attach(activity: Activity) {
        host = WeakReference(activity)
        attachedAt = System.currentTimeMillis()
        refreshClaimableAchievements()
        // Remove a pending delayed show from a previous attach to avoid duplicate dialogs
        // 移除上一次 attach 遗留的延迟展示任务，避免重复弹窗
        main.removeCallbacksAndMessages(null)
        // Cold-start guard: avoids fighting the entry animation for focus right after the page opens
        // 冷启动保护：避免刚进页面就和入场动画抢焦点
        main.postDelayed({ tryShow() }, BOOT_DELAY_MS)
    }

    /**
     * Handles detach.
     * 处理分离。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     */
    fun detach(activity: Activity) {
        if (host?.get() !== activity) return
        host = null
        dialog?.dismiss()
        dialog = null
        pending.clear()
        main.removeCallbacksAndMessages(null)
    }

    /** Called after the engine unlocks: only refreshes the entry badge; dialogs are driven by the event stream, not pulled from a queue */
    /** 引擎解锁后调用：只刷新入口红点；弹窗由事件流驱动，不再从队列取 */
    fun notifyUnlocked() {
        refreshClaimableAchievements()
    }

    /**
     * Callback for toast.
     * toast的回调。
     * @param t parameter of type AchieveToast
     * @param t 类型为 AchieveToast 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun onToast(t: AchToast) {
        val current = dialog
        if (current?.isShowing == true) {
            // A dialog is already showing: append to the current queue tail as the next page
            // 已有弹窗在展示：追加到当前队列末尾，作为可翻到的「下一个」
            current.append(listOf(t))
            return
        }
        if (pending.size >= MAX_PENDING) pending.removeFirst()
        pending.addLast(t)
        tryShow()
    }

    /**
     * Handles try show.
     * 处理try 显示。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun tryShow() {
        val act = host?.get() ?: return
        if (act.isFinishing) return
        if (dialog?.isShowing == true) return
        if (System.currentTimeMillis() - attachedAt < BOOT_DELAY_MS) return
        // Hands the whole pending batch to the dialog at once and pages inside it, instead of closing and reopening per card
        // 把当前待展示的一批一次性交给弹窗，在弹窗内翻页，不再逐张关闭重弹
        val batch = pending.toList()
        pending.clear()
        if (batch.isEmpty()) return
        val d = AchievementQueueDialog(act, batch) { onDialogClosed() }
        dialog = d
        d.show()
    }

    /**
     * After the dialog closes, clears the reference and tries to show the next batch; while detached the host is null and tryShow returns immediately
     * 对话框关闭后清理引用并尝试展示下一批；未附着时宿主为空，tryShow 会立即返回
     * @return the resulting fun
     * @return 返回函数
     */
    private fun onDialogClosed() {
        dialog = null
        tryShow()
    }
}
