/**
 * File: DownloadTask.kt
 * 文件：DownloadTask.kt
 * Package: site.doramusic.app.model
 * 包名：site.doramusic.app.model
 * Responsibility: Download task ORM/business model: stores the unique task name, owning musicId, download URL, progress and state, and provides the task name generation rule.
 * 职责：下载任务 ORM/业务模型：保存唯一任务名、所属 musicId、下载地址、进度与状态，并提供任务名生成规则。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.model

import dora.db.constraint.AssignType
import dora.db.constraint.PrimaryKey
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.Ignore
import dora.db.table.OrmTable
import dora.db.table.Table
import kotlin.concurrent.Volatile

/**
 * DownloadTask — Data model.
 * DownloadTask — 数据模型。
 * Download task ORM/business model: stores the unique task name, owning musicId, download URL, progress and state, and provides the task name generation rule.
 * 下载任务 ORM/业务模型：保存唯一任务名、所属 musicId、下载地址、进度与状态，并提供任务名生成规则。
 * Annotations: @Table, @Ignore.
 * 注解：@Table, @Ignore。
 * Main members: isUpgradeRecreated, migrations, taskName, musicId, status, size, getTaskName, setTaskName.
 * 主要成员：isUpgradeRecreated、migrations、taskName、musicId、status、size、getTaskName、setTaskName。
 * Key behavior: Guards shared state for multi-threaded access; Reads or writes the local ORM/SQLite database.
 * 关键行为：保护多线程访问下的共享状态；读写本地 ORM/SQLite 数据库。
 */
@Table("download_task")
class DownloadTask(
    @Ignore
    override val isUpgradeRecreated: Boolean = false,
    @Ignore
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {

    /**
     * task name: maps to database column task_name; primary key of the table; initialized to null; type String?.
     * 任务名称：映射到数据库列 task_name；表的主键；初始值为 null；类型为 String?。
     */
    //Task name -> unique, no duplicates
    //任务名称 -> 名称唯一不重复
    @Column("task_name")
    @PrimaryKey(AssignType.BY_MYSELF)
    private var taskName: String? = null

    /**
     * music ID: maps to database column music_id; initialized to null; type String?.
     * 歌曲 ID：映射到数据库列 music_id；初始值为 null；类型为 String?。
     */
    // Owning musicId (foreign key)
    // 所属的musicId（外健）
    @Column("music_id")
    var musicId: String? = null

    /**
     * status: maps to database column status; volatile flag visible across threads; initialized to STATUS_WAIT; type Int.
     * 状态：映射到数据库列 status；跨线程可见的 volatile 标志；初始值为 STATUS_WAIT；类型为 Int。
     */
    //Access happens from multiple threads, so synchronization is required
    //多线程访问的问题，所以需要同步机制
    //States: downloading, finished, paused, waiting, error.
    //状态:正在下载、下载完成、暂停、等待、下载错误。
    @Volatile
    @Column("status")
    var status: Int = STATUS_WAIT

    /**
     * size: maps to database column size; initialized to 0; type Long.
     * 大小：映射到数据库列 size；初始值为 0；类型为 Long。
     */
    // Total size -> (assigned only after completion)
    // 总大小 -> (完成之后才会赋值)
    @Column("size")
    var size: Long = 0

    /**
     * Returns task name.
     * 返回任务名称。
     * @return the resulting string, or null when unavailable
     * @return 返回string，不可用时为 null
     */
    fun getTaskName(): String? {
        return taskName
    }

    /**
     * Sets task name.
     * 设置任务名称。
     * @param taskName task name (String)
     * @param taskName 任务名称（String）
     */
    fun setTaskName(taskName: String) {
        this.taskName = taskName
    }

    /**
     * Companion object — Data model.
     * 伴生对象 — 数据模型。
     * Download task ORM/business model: stores the unique task name, owning musicId, download URL, progress and state, and provides the task name generation rule.
     * 下载任务 ORM/业务模型：保存唯一任务名、所属 musicId、下载地址、进度与状态，并提供任务名生成规则。
     * Main members: STATUS_LOADING, STATUS_WAIT, STATUS_PAUSE, STATUS_ERROR, STATUS_FINISH.
     * 主要成员：STATUS_LOADING、STATUS_WAIT、STATUS_PAUSE、STATUS_ERROR、STATUS_FINISH。
     */
    companion object {
        /**
         * status loading: immutable constant; initialized to 1; type Int.
         * 状态 loading：不可变常量；初始值为 1；类型为 Int。
         */
        const val STATUS_LOADING: Int = 1
        /**
         * status wait: immutable constant; initialized to 2; type Int.
         * 状态 wait：不可变常量；初始值为 2；类型为 Int。
         */
        const val STATUS_WAIT: Int = 2
        /**
         * status pause: immutable constant; initialized to 3; type Int.
         * 状态暂停：不可变常量；初始值为 3；类型为 Int。
         */
        const val STATUS_PAUSE: Int = 3
        /**
         * status error: immutable constant; initialized to 4; type Int.
         * 状态错误：不可变常量；初始值为 4；类型为 Int。
         */
        const val STATUS_ERROR: Int = 4
        /**
         * status finish: immutable constant; initialized to 5; type Int.
         * 状态 finish：不可变常量；初始值为 5；类型为 Int。
         */
        const val STATUS_FINISH: Int = 5
    }
}
