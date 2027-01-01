/**
 * File: DownloadService.kt
 * 文件：DownloadService.kt
 * Package: site.doramusic.app.service
 * 包名：site.doramusic.app.service
 * Responsibility: Download service: runs DownloadTasks on a thread pool and task queue, maintains state, resume points and progress broadcasts, and exposes listeners/builders through IDownloadManager/OnDownloadListener.
 * 职责：下载服务：以线程池与任务队列执行 DownloadTask，维护任务状态、断点与进度广播，并通过 IDownloadManager/OnDownloadListener 对外暴露监听与构建器。
 * Role: System integration
 * 角色：系统交互
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.service

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.text.TextUtils
import dora.db.dao.DaoFactory
import dora.util.RxBus
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import site.doramusic.app.event.DeleteResponseEvent
import site.doramusic.app.event.DeleteTaskEvent
import site.doramusic.app.event.DownloadEvent
import site.doramusic.app.model.DownloadTask
import java.util.Collections
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * DownloadService — System integration.
 * DownloadService — 系统交互。
 * Download service: runs DownloadTasks on a thread pool and task queue, maintains state, resume points and progress broadcasts, and exposes listeners/builders through IDownloadManager/OnDownloadListener.
 * 下载服务：以线程池与任务队列执行 DownloadTask，维护任务状态、断点与进度广播，并通过 IDownloadManager/OnDownloadListener 对外暴露监听与构建器。
 * Main members: disposable, singleExecutor, downloadTaskQueue, handler, downloadTaskList, downloadListener, isBusy, isCancel.
 * 主要成员：disposable、singleExecutor、downloadTaskQueue、handler、downloadTaskList、downloadListener、isBusy、isCancel。
 * Key behavior: Reads or writes the local ORM/SQLite database; Talks to the system or other components via Intent or broadcast.
 * 关键行为：读写本地 ORM/SQLite 数据库；通过 Intent 或广播与系统及其他组件通信。
 */
class DownloadService : Service() {

    /**
     * disposable: used by getInstance; initialized to null; type CompositeDisposable?.
     * disposable：被 getInstance 使用；初始值为 null；类型为 CompositeDisposable?。
     */
    private var disposable: CompositeDisposable? = null

    /**
     * single executor: used by newSingleThreadExecutor; initialized to Executors.newSingleThreadExecutor(); type ExecutorService.
     * 单击 executor：被 newSingleThreadExecutor 使用；初始值为 Executors.newSingleThreadExecutor()；类型为 ExecutorService。
     */
    // Thread pool
    // 线程池
    private val singleExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    /**
     * download task queue: used by synchronizedList; type MutableList<DownloadTask>.
     * 下载任务队列：被 synchronizedList 使用；类型为 MutableList<DownloadTask>。
     */
    // Loading queue
    // 加载队列
    private val downloadTaskQueue: MutableList<DownloadTask> = Collections.synchronizedList(
        ArrayList<DownloadTask>()
    )

    /**
     * handler: type Handler.
     * 处理器：类型为 Handler。
     */
    // Handler
    private lateinit var handler: Handler

    /**
     * download task list: used by getDao, selectAll, toMutableList, iterator; initialized to null; type MutableList<DownloadTask>?.
     * 下载任务列表：被 getDao、selectAll、toMutableList、iterator 使用；初始值为 null；类型为 MutableList<DownloadTask>?。
     */
    // Contains all DownloadTasks
    // 包含所有的DownloadTask
    private var downloadTaskList: MutableList<DownloadTask>? = null

    /**
     * download listener: initialized to null; type OnDownloadListener?.
     * 下载监听器：初始值为 null；类型为 OnDownloadListener?。
     */
    private var downloadListener: OnDownloadListener? = null
    /**
     * is busy: initialized to false.
     * 判断 busy：初始值为 false。
     */
    private var isBusy = false
    /**
     * is cancel: initialized to false.
     * 判断取消：初始值为 false。
     */
    private var isCancel = false

    /**
     * Callback for create.
     * 创建的回调。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate() {
        super.onCreate()
        handler = Handler(mainLooper)
        // Fetch all tasks from the database
        // 从数据库中获取所有的任务
        downloadTaskList = DaoFactory.getDao(DownloadTask::class.java).selectAll().toMutableList()
        // Accepts the created DownloadTask
        // 接受创建的DownloadTask
        val disposable: Disposable = RxBus.getInstance()
            .toObservable(DownloadTask::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe { task ->
                // Check whether the task is a polling flag
                // 判断任务是否为轮询标志
                // Check whether the task exists and update it
                // 判断任务是否存在，并修改任务
                if (TextUtils.isEmpty(task.getTaskName())
                    || !checkAndAlterDownloadTask(task)
                ) {
                    addToExecutor(task)
                }
            }
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(disposable)

        // Whether to delete data
        // 是否删除数据的问题
        val deleteDisposable: Disposable = RxBus.getInstance()
            .toObservable(DeleteTaskEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe { task ->
                // Check whether the data exists in the loading list
                // 判断是否该数据存在加载列表中
                var isDelete = true
                for (bean in downloadTaskQueue) {
                }
                // Remove the task from the list if it does not exist
                // 如果不存在则删除List中的task
                if (isDelete) {
                    val taskIt: Iterator<DownloadTask> =
                        downloadTaskList!!.iterator()
                    while (taskIt.hasNext()) {
                        val task: DownloadTask = taskIt.next()
                    }
                }
                // Return state
                // 返回状态
                RxBus.getInstance().post(DeleteResponseEvent(isDelete, task.music))
            }
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(deleteDisposable)
    }

    /**
     * Callback for bind.
     * 绑定的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @return the resulting i binder
     * @return 返回i binder
     */
    override fun onBind(intent: Intent?): IBinder {
        return TaskBuilder()
    }

    /**
     * Callback for start command.
     * 启动 command的回调。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @param flags flags collection
     * @param flags flags集合
     * @param startId start ID (Int)
     * @param startId 启动 ID（Int）
     * @return the resulting int
     * @return 返回int
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Subscriptions are registered once in onCreate; repeated start commands must not duplicate them
        // 订阅在 onCreate 中只注册一次，重复的 start 命令不得重复注册
        return super.onStartCommand(intent, flags, startId)
    }


    /**
     * 1. Check whether the task already exists
     * 1. 查看是否任务已存在
     * 2. Update the DownloadTask's taskName and list
     * 2. 修改DownloadTask的 taskName 和 list
     *
     * @return
     * 返回值
     *
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param newTask new task (DownloadTask)
     * @param newTask new 任务（DownloadTask）
     */
    private fun checkAndAlterDownloadTask(newTask: DownloadTask): Boolean {
        var isExist = false
        for (downloadTask in downloadTaskList!!) {
            // Stop here if they differ; execution continues only when they match
            // 如果不相同则不往下执行，往下执行都是存在相同的情况
            if (!downloadTask.getTaskName().equals(newTask.getTaskName())) continue

            if (downloadTask.status == DownloadTask.STATUS_FINISH) {

            } else {
                isExist = true
                // Send back: already in the loading queue
                // 发送回去：已经在加载队列中
                postMessage("Task exists")
            }
        }
        // Reset the name
        // 重置名字
        if (!isExist) {
            postMessage("Added to queue successfully")
        }
        return isExist
    }

    /**
     * Adds to executor.
     * 添加转为 executor。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param task task (DownloadTask)
     * @param task 任务（DownloadTask）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addToExecutor(task: DownloadTask) {
        // Check whether it is a polling request
        // 判断是否为轮询请求
        if (!TextUtils.isEmpty(task.getTaskName())) {
            if (!downloadTaskList!!.contains(task)) {
                // Added to the master list, meaning created
                // 加入总列表中，表示创建
                downloadTaskList!!.add(task)
            }
            // Add to the download queue
            // 添加到下载队列
            downloadTaskQueue.add(task)
        }
        // Pop the first task from the queue to download
        // 从队列顺序取出第一条下载
        if (downloadTaskQueue.size > 0 && !isBusy) {
            isBusy = true
            executeTask(downloadTaskQueue[0])
        }
    }

    /**
     * Handles execute task.
     * 处理execute 任务。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param task task (DownloadTask)
     * @param task 任务（DownloadTask）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun executeTask(task: DownloadTask) {
        val runnable = Runnable {
            task.status = DownloadTask.STATUS_LOADING
            var result = LOAD_NORMAL
            if (result == LOAD_NORMAL) {
                // Store the state of DownloadTask
                // 存储DownloadTask的状态
                task.status = DownloadTask.STATUS_FINISH
                // Send completion state
                // 发送完成状态
                postDownloadChange(task, DownloadTask.STATUS_FINISH, "Download Complete")
            } else if (result == LOAD_ERROR) {
                task.status = DownloadTask.STATUS_ERROR
                // Task loading failed
                // 任务加载失败
                postDownloadChange(task, DownloadTask.STATUS_ERROR, "Resource error")
            } else if (result == LOAD_PAUSE) {
                task.status = DownloadTask.STATUS_PAUSE
                postDownloadChange(task, DownloadTask.STATUS_PAUSE, "Pause to load")
            } else if (result == LOAD_DELETE) {
            }

            // Store state
            // 存储状态
            DaoFactory.getDao(DownloadTask::class.java).insertOrUpdate(task)

            // Polls for the next event; RxBus keeps events on the main thread
            // 轮询下一个事件，用RxBus用来保证事件是在主线程

            // Remove completed tasks
            // 移除完成的任务
            downloadTaskQueue.remove(task)
            // Set to idle
            // 设置为空闲
            isBusy = false
            // Polling
            // 轮询
            post(DownloadTask())
        }
        singleExecutor.execute(runnable)
    }

    /**
     * Posts download change.
     * 投递下载切换。
     * @param task task (DownloadTask)
     * @param task 任务（DownloadTask）
     * @param status the state to apply
     * @param status 要设置的状态
     * @param msg message text or object
     * @param msg 消息文本或对象
     * @return the resulting fun
     * @return 返回函数
     */
    private fun postDownloadChange(task: DownloadTask, status: Int, msg: String) {
        if (downloadListener != null) {
            val position = downloadTaskList!!.indexOf(task)
            // Switch back to the main thread via a handler
            // 通过handler，切换回主线程
            handler.post {
                downloadListener!!.onDownloadChange(
                    position, status, msg
                )
            }
        }
    }

    /**
     * Posts message.
     * 投递消息。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param msg message text or object
     * @param msg 消息文本或对象
     * @return the resulting fun
     * @return 返回函数
     */
    private fun postMessage(msg: String) {
        RxBus.getInstance().post(DownloadEvent(msg))
    }

    /**
     * Posts the target.
     * 投递目标。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param task task (DownloadTask)
     * @param task 任务（DownloadTask）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun post(task: DownloadTask) {
        RxBus.getInstance().post(task)
    }


    /**
     * Callback for unbind.
     * 解绑的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    override fun onUnbind(intent: Intent?): Boolean {
        downloadListener = null
        return super.onUnbind(intent)
    }

    /**
     * TaskBuilder — System integration.
     * TaskBuilder — 系统交互。
     * Download service: runs DownloadTasks on a thread pool and task queue, maintains state, resume points and progress broadcasts, and exposes listeners/builders through IDownloadManager/OnDownloadListener.
     * 下载服务：以线程池与任务队列执行 DownloadTask，维护任务状态、断点与进度广播，并通过 IDownloadManager/OnDownloadListener 对外暴露监听与构建器。
     * Main members: downloadTaskList, setOnDownloadListener, setDownloadStatus, i, bean, it, position, setAllDownloadStatus.
     * 主要成员：downloadTaskList、setOnDownloadListener、setDownloadStatus、i、bean、it、position、setAllDownloadStatus。
     */
    inner class TaskBuilder : Binder(), IDownloadManager {
        /**
         * download task list: used by unmodifiableList, indexOf; type List<Any> get().
         * 下载任务列表：被 unmodifiableList、indexOf 使用；类型为 List<Any> get()。
         */
        override val downloadTaskList: List<Any>
            get() = Collections.unmodifiableList(this@DownloadService.downloadTaskList)

        /**
         * Sets on download listener.
         * 设置on 下载监听器。
         * @param listener listener that receives the result or state change
         * @param listener 接收结果或状态变化的监听器
         * @return the resulting fun
         * @return 返回函数
         */
        override fun setOnDownloadListener(listener: OnDownloadListener) {
            downloadListener = listener
        }

        /**
         * Sets download status.
         * 设置下载状态。
         * - Branches into 4 conditional paths for the different states.
         * - 根据状态分为 4 个条件分支。
         * @param taskName task name (String)
         * @param taskName 任务名称（String）
         * @param status the state to apply
         * @param status 要设置的状态
         * @return the resulting fun
         * @return 返回函数
         */
        override fun setDownloadStatus(taskName: String, status: Int) {
            // Update the state of one task
            // 修改某个Task的状态
            when (status) {
                DownloadTask.STATUS_WAIT -> {
                    var i = 0
                    while (i < this@DownloadService.downloadTaskList!!.size) {
                        val bean: DownloadTask = this@DownloadService.downloadTaskList!![i]
                        if (taskName == bean.getTaskName()) {
                            bean.status = DownloadTask.STATUS_WAIT
                            downloadListener!!.onDownloadResponse(i, DownloadTask.STATUS_WAIT)
                            addToExecutor(bean)
                            break
                        }
                        ++i
                    }
                }

                DownloadTask.STATUS_PAUSE -> {
                    val it: Iterator<DownloadTask> = downloadTaskQueue.iterator()
                    while (it.hasNext()) {
                        val bean: DownloadTask = it.next()
                        if (bean.getTaskName().equals(taskName)) {
                            if (bean.status == DownloadTask.STATUS_LOADING
                                && bean.getTaskName().equals(taskName)
                            ) {
                                isCancel = true
                                break
                            } else {
                                bean.status = DownloadTask.STATUS_PAUSE
                                downloadTaskQueue.remove(bean)
                                val position = this@DownloadService.downloadTaskList!!.indexOf(bean)
                                downloadListener!!.onDownloadResponse(
                                    position,
                                    DownloadTask.STATUS_PAUSE
                                )
                                break
                            }
                        }
                    }
                }
            }
        }

        /**
         * Sets all download status.
         * 设置全部下载状态。
         * @param status the state to apply
         * @param status 要设置的状态
         * @return the resulting fun
         * @return 返回函数
         */
        override fun setAllDownloadStatus(status: Int) {
            // Update the state of all tasks
            // 修改所有Task的状态
        }
        // First check whether it is in the loading queue.
        // 首先判断是否在加载队列中。
        // If it is in the loading queue, first check whether it is already downloading,
        // 如果在加载队列中首先判断是否正在下载，
        // then check whether it is in the completion queue.
        // 然后判断是否在完成队列中。
    }

    /**
     * IDownloadManager — System integration.
     * IDownloadManager — 系统交互。
     * Download service: runs DownloadTasks on a thread pool and task queue, maintains state, resume points and progress broadcasts, and exposes listeners/builders through IDownloadManager/OnDownloadListener.
     * 下载服务：以线程池与任务队列执行 DownloadTask，维护任务状态、断点与进度广播，并通过 IDownloadManager/OnDownloadListener 对外暴露监听与构建器。
     * Main members: downloadTaskList, setOnDownloadListener, setDownloadStatus, setAllDownloadStatus.
     * 主要成员：downloadTaskList、setOnDownloadListener、setDownloadStatus、setAllDownloadStatus。
     */
    interface IDownloadManager {

        /**
         * download task list: type List<Any>.
         * 下载任务列表：类型为 List<Any>。
         */
        val downloadTaskList: List<Any>

        /**
         * Sets on download listener.
         * 设置on 下载监听器。
         * @param listener listener that receives the result or state change
         * @param listener 接收结果或状态变化的监听器
         */
        fun setOnDownloadListener(listener: OnDownloadListener)

        /**
         * Sets download status.
         * 设置下载状态。
         * @param taskName task name (String)
         * @param taskName 任务名称（String）
         * @param status the state to apply
         * @param status 要设置的状态
         */
        fun setDownloadStatus(taskName: String, status: Int)

        /**
         * Sets all download status.
         * 设置全部下载状态。
         * @param status the state to apply
         * @param status 要设置的状态
         */
        fun setAllDownloadStatus(status: Int)
    }

    /**
     * OnDownloadListener — System integration.
     * OnDownloadListener — 系统交互。
     * Download service: runs DownloadTasks on a thread pool and task queue, maintains state, resume points and progress broadcasts, and exposes listeners/builders through IDownloadManager/OnDownloadListener.
     * 下载服务：以线程池与任务队列执行 DownloadTask，维护任务状态、断点与进度广播，并通过 IDownloadManager/OnDownloadListener 对外暴露监听与构建器。
     * Main members: onDownloadChange, onDownloadResponse.
     * 主要成员：onDownloadChange、onDownloadResponse。
     */
    interface OnDownloadListener {

        /**
         * @param pos    : position of the Task in the item
         * @param pos    : Task在item中的位置
         * @param status : Task state
         * @param status : Task的状态
         * @param msg:   the Msg being delivered
         * @param msg:   传送的Msg
         */
        fun onDownloadChange(pos: Int, status: Int, msg: String?)

        /**
         * Reply
         * 回复
         *
         * @param pos position of the item in the list
         * @param pos 条目在列表中的位置
         * @param status the state to apply
         * @param status 要设置的状态
         */
        fun onDownloadResponse(pos: Int, status: Int)
    }

    /**
     * Companion object — System integration.
     * 伴生对象 — 系统交互。
     * Download service: runs DownloadTasks on a thread pool and task queue, maintains state, resume points and progress broadcasts, and exposes listeners/builders through IDownloadManager/OnDownloadListener.
     * 下载服务：以线程池与任务队列执行 DownloadTask，维护任务状态、断点与进度广播，并通过 IDownloadManager/OnDownloadListener 对外暴露监听与构建器。
     * Main members: TAG, LOAD_ERROR, LOAD_NORMAL, LOAD_PAUSE, LOAD_DELETE, STATUS_RESUME, STATUS_PAUSE.
     * 主要成员：TAG、LOAD_ERROR、LOAD_NORMAL、LOAD_PAUSE、LOAD_DELETE、STATUS_RESUME、STATUS_PAUSE。
     */
    companion object {
        /**
         * tag: immutable constant; initialized to "DownloadService".
         * 标签：不可变常量；初始值为 "DownloadService"。
         */
        private const val TAG = "DownloadService"

        /**
         * load error: immutable constant; initialized to -1.
         * 加载错误：不可变常量；初始值为 -1。
         */
        // Loading state
        // 加载状态
        private const val LOAD_ERROR = -1
        /**
         * load normal: immutable constant; initialized to 0.
         * 加载 normal：不可变常量；初始值为 0。
         */
        private const val LOAD_NORMAL = 0
        /**
         * load pause: immutable constant; initialized to 1.
         * 加载暂停：不可变常量；初始值为 1。
         */
        private const val LOAD_PAUSE = 1
        /**
         * load delete: immutable constant; initialized to 2.
         * 加载删除：不可变常量；初始值为 2。
         */
        private const val LOAD_DELETE = 2

        /**
         * status resume: initialized to DownloadTask.STATUS_LOADING; type Int.
         * 状态恢复：初始值为 DownloadTask.STATUS_LOADING；类型为 Int。
         */
        // Download status
        // 下载状态
        val STATUS_RESUME: Int = DownloadTask.STATUS_LOADING
        /**
         * status pause: initialized to DownloadTask.STATUS_PAUSE; type Int.
         * 状态暂停：初始值为 DownloadTask.STATUS_PAUSE；类型为 Int。
         */
        val STATUS_PAUSE: Int = DownloadTask.STATUS_PAUSE
    }

    /**
     * Adds disposable.
     * 添加disposable。
     * @param disposable disposable (Disposable?)
     * @param disposable disposable 参数（类型 Disposable?）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addDisposable(disposable: Disposable?) {
        if (this.disposable == null) {
            this.disposable = CompositeDisposable()
        }
        this.disposable!!.add(disposable!!)
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Release subscriptions, pending handler messages and the worker thread pool before destruction
        // 销毁前释放订阅、待处理的 Handler 消息与工作线程池
        disposable?.dispose()
        disposable = null
        handler.removeCallbacksAndMessages(null)
        singleExecutor.shutdownNow()
        downloadTaskList = null
        downloadListener = null
        super.onDestroy()
    }
}
