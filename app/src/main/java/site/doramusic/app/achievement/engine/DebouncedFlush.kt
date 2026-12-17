package site.doramusic.app.achievement.engine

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
 * 合并写盘（Job 版）：抖动 [delay] 毫秒内的新请求并入同一批，最长不超过 [maxDelay]。
 *
 * 对外仍是 `schedule` / `flushNow` 两个入口，可直接替换原实现。关键点：
 * - 全类共用一个 [scope]，不在 schedule 里反复 new scope（否则 Job 泄漏且取消不掉）；
 * - `job / firstAt` 只在 [lock] 内读写，避免多线程 schedule 把窗口算乱；
 * - `block()` 由 [execLock] 串行执行，flushNow 与定时任务不会同时写同一批脏行；
 * - `flushNow` 不 cancel 正在执行的那个 Job，避免写盘写一半被取消。
 */
class DebouncedFlush(
    private val delay: Long,
    private val maxDelay: Long,
    private val block: suspend () -> Unit,
) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val lock = Any()
    private val execLock = Mutex()

    private var job: Job? = null
    private var firstAt = 0L

    @Volatile
    private var closed = false

    fun schedule() {
        synchronized(lock) {
            if (closed) return
            val now = System.currentTimeMillis()
            if (firstAt == 0L) firstAt = now

            // 已有一轮在等：不再叠任务，让这一轮把新脏行一起带走
            if (job?.isActive == true) return

            val elapsed = now - firstAt
            val wait = minOf(delay, (maxDelay - elapsed).coerceAtLeast(1L))
            job = scope.launch {
                delay(wait)
                synchronized(lock) {
                    job = null
                    firstAt = 0L
                }
                exec()
            }
        }
    }

    /** 立即刷一次；用于 onStop / onCleared / 进程收尾防丢 */
    suspend fun flushNow() {
        synchronized(lock) { firstAt = 0L }
        exec()
    }

    /** 引擎 cancel() 时释放协程 */
    fun close() {
        closed = true
        synchronized(lock) {
            job?.cancel()
            job = null
        }
        scope.cancel()
    }

    private suspend fun exec() {
        execLock.withLock {
            runCatching { block() }
        }
    }
}
