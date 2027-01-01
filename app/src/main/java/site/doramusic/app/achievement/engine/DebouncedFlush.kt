/**
 * File: DebouncedFlush.kt
 * 文件：DebouncedFlush.kt
 * Package: site.doramusic.app.achievement.engine
 * 包名：site.doramusic.app.achievement.engine
 * Responsibility: Coroutine Job based debounced write coalescer: requests inside the jitter window join one batch capped by maxDelay, and a shared scope, lock and Mutex keep the timer and flushNow from writing the same dirty rows at once.
 * 职责：协程 Job 版防抖合并写盘器：抖动窗口内的多次请求并入同一批且受 maxDelay 上限约束，通过共享 scope、锁与 Mutex 保证定时器与 flushNow 不并发写同一批脏行。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.engine

import dora.util.LogUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Merged flush (Job version): new requests within a [delay] ms jitter join the same batch, at most [maxDelay].
 * 合并写盘（Job 版）：抖动 [delay] 毫秒内的新请求并入同一批，最长不超过 [maxDelay]。
 *
 * Still exposes `schedule` / `flushNow`, so it can replace the original implementation directly. Key points:
 * 对外仍是 `schedule` / `flushNow` 两个入口，可直接替换原实现。关键点：
 * - The whole class shares one [scope]; do not new a scope on every schedule (jobs leak and cannot be cancelled);
 * - 全类共用一个 [scope]，不在 schedule 里反复 new scope（否则 Job 泄漏且取消不掉）；
 * - `job / firstAt` are read and written only inside [lock], so concurrent schedules cannot scramble the window;
 * - `job / firstAt` 只在 [lock] 内读写，避免多线程 schedule 把窗口算乱；
 * - `block()` runs serially under [execLock], so flushNow and the scheduled task never write the same dirty rows at once;
 * - `block()` 由 [execLock] 串行执行，flushNow 与定时任务不会同时写同一批脏行；
 * - `flushNow` does not cancel the running job, avoiding a half-written flush being aborted.
 * - `flushNow` 不 cancel 正在执行的那个 Job，避免写盘写一半被取消。
 *
 * Coroutine Job based debounced write coalescer: requests inside the jitter window join one batch capped by maxDelay, and a shared scope, lock and Mutex keep the timer and flushNow from writing the same dirty rows at once.
 * 协程 Job 版防抖合并写盘器：抖动窗口内的多次请求并入同一批且受 maxDelay 上限约束，通过共享 scope、锁与 Mutex 保证定时器与 flushNow 不并发写同一批脏行。
 * Main members: delay, maxDelay, block, scope, lock, execLock, job, firstAt.
 * 主要成员：delay、maxDelay、block、scope、lock、execLock、job、firstAt。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work; Guards shared state for multi-threaded access.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务；保护多线程访问下的共享状态。
 */
class DebouncedFlush(
    private val delay: Long,
    private val maxDelay: Long,
    private val block: suspend () -> Unit,
) {

    /**
     * scope: used by cancel.
     * 作用域：被 cancel 使用。
     */
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * lock: initialized to Any().
     * 锁：初始值为 Any()。
     */
    private val lock = Any()

    /**
     * exec lock: initialized to Mutex().
     * exec 锁：初始值为 Mutex()。
     */
    private val execLock = Mutex()

    /**
     * job: used by cancel; initialized to null; type Job?.
     * 协程任务：被 cancel 使用；初始值为 null；类型为 Job?。
     */
    private var job: Job? = null

    /**
     * first at: initialized to 0L.
     * 首个 at：初始值为 0L。
     */
    private var firstAt = 0L

    /**
     * closed: volatile flag visible across threads; initialized to false.
     * closed：跨线程可见的 volatile 标志；初始值为 false。
     */
    // Memory visibility: makes this flag immediately visible to other threads
    // 内存可见性：使该标志对其他线程立即可见
    @Volatile
    private var closed = false

    /**
     * Handles schedule.
     * 处理schedule。
     * Notes:
     * 说明：
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * - Debounces or delays repeated input.
     * - 对重复输入做防抖或延时处理。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    fun schedule() {
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        synchronized(lock) {
            if (closed) return
            val now = System.currentTimeMillis()
            if (firstAt == 0L) firstAt = now

            // A round is already waiting: do not stack jobs, let it pick up the new dirty rows too
            // 已有一轮在等：不再叠任务，让这一轮把新脏行一起带走
            if (job?.isActive == true) return

            val elapsed = now - firstAt
            val wait = minOf(delay, (maxDelay - elapsed).coerceAtLeast(1L))
            job = scope.launch {
                // Waits for the given duration as part of debouncing or a timer
                // 等待指定时长，用于防抖或定时控制
                delay(wait)
                // Critical section: shared state is read and written here to avoid races
                // 临界区：此处读写共享状态，避免多线程竞争
                synchronized(lock) {
                    job = null
                    firstAt = 0L
                }
                exec()
            }
        }
    }

    /**
     * Flush immediately; used in onStop / onCleared / process wrap-up to avoid loss
     * 立即刷盘；用于 onStop / onCleared / 进程收尾，避免数据丢失
     * Notes:
     * 说明：
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * @return the resulting fun
     * @return 返回函数
     */
    suspend fun flushNow() {
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        synchronized(lock) { firstAt = 0L }
        exec()
    }

    /**
     * Releases the coroutine when the engine calls cancel()
     * 引擎调用 cancel() 时释放协程
     * Notes:
     * 说明：
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     */
    fun close() {
        closed = true
        synchronized(lock) {
            job?.cancel()
            job = null
        }
        scope.cancel()
    }

    /**
     * Handles exec.
     * 处理exec。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @return the resulting suspend fun
     * @return 返回suspend 函数
     */
    private suspend fun exec() {
        execLock.withLock {
            runCatching { block() }.onFailure {
                // The pending flag has already been cleared, so a failed flush is logged instead of retried immediately
                // 待刷盘标记已清除，因此刷盘失败时记录日志，而不是立即重试
                LogUtils.e("DebouncedFlush", "flush pending data failed", it)
            }
        }
    }
}
