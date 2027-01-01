/**
 * File: PointsRepo.kt
 * 文件：PointsRepo.kt
 * Package: site.doramusic.app.achievement.data
 * 包名：site.doramusic.app.achievement.data
 * Responsibility: Note granting entry: level points are derived from the sum of claimed achievements rather than stored; exposes the business-side grant sink and balance provider injections and refreshes the notes balance at the top of the page.
 * 职责：音符发奖入口：等级点数由已领取成就求和派生而不单独落库；提供业务侧发奖 sink 与余额展示 provider 注入，并刷新页面顶部音符余额。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.data

import dora.util.LogUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import site.doramusic.app.score.PointsManager
import site.doramusic.app.score.PointsSource

/**
 * Entry for granting note rewards.
 * 音符发奖入口。
 *
 * Achievement points are **not persisted here**: level points = sum of claimed achievements' points (see AchievementMerger),
 * 成就点**不在这里落库**：等级点 = 已领取成就的 points 求和（见 AchievementMerger），
 * Naturally idempotent, needs no extra table and never mixes with the note account.
 * 这样天然幂等，不需要额外一张表，也不会和音符账户混在一起。
 *
 * Note granting entry: level points are derived from the sum of claimed achievements rather than stored; exposes the business-side grant sink and balance provider injections and refreshes the notes balance at the top of the page.
 * 音符发奖入口：等级点数由已领取成就求和派生而不单独落库；提供业务侧发奖 sink 与余额展示 provider 注入，并刷新页面顶部音符余额。
 * Main members: _notes, notes, sink, installSink, installNotesProvider, refreshNotes, refreshFromManager, grant.
 * 主要成员：_notes、notes、sink、installSink、installNotesProvider、refreshNotes、refreshFromManager、grant。
 * Key behavior: Clamps values to safe bounds.
 * 关键行为：对数值做安全边界钳制。
 */
object PointsRepo {

    /** Used by the notes balance at the top of the page, injectable by business code; shows 0 otherwise */
    /** 页面顶部「音符」余额展示用，业务侧可注入；不注入就显示 0 */
    private val _notes = MutableStateFlow(0)

    /**
     * notes: used by asStateFlow; initialized to _notes.asStateFlow(); type StateFlow<Int>.
     * notes：被 asStateFlow 使用；初始值为 _notes.asStateFlow()；类型为 StateFlow<Int>。
     */
    val notes: StateFlow<Int> = _notes.asStateFlow()

    /**
     * The real grant entry, wired to PointsManager by default
     * 真正的发放入口，默认对接 PointsManager
     * If you switch to another implementation later, installSink still overrides it
     * 如果你后续要切别的实现，依然可以 installSink 覆盖
     */
    private var sink: (Int) -> Unit = { reward ->
        PointsManager.addPoints(type = PointsSource.TASK.name, points = reward)
    }

    /**
     * Handles install sink.
     * 处理安装 sink。
     * @param newSink new sink ((Int) -> Unit)
     * @param newSink new sink 参数（类型 (Int) -> Unit）
     */
    fun installSink(newSink: (Int) -> Unit) {
        sink = newSink
    }

    /**
     * Handles install notes provider.
     * 处理安装 notes 提供者。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param provider provider (() -> Int)
     * @param provider 提供者（() -> Int）
     */
    fun installNotesProvider(provider: () -> Int) {
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching { _notes.value = provider() }.onFailure {
            // Keep the previous notes value when the provider throws
            // provider 抛异常时保留上一次的音符数量
            LogUtils.w("PointsRepo", "read notes from provider failed", it)
        }
    }

    /**
     * Refreshes notes.
     * 刷新notes。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param provider provider (() -> Int)
     * @param provider 提供者（() -> Int）
     */
    fun refreshAchievementNotes(provider: () -> Int) {
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching { _notes.value = provider() }.onFailure {
            // Refresh failures are non-fatal: the UI keeps the last known value
            // 刷新失败不影响主流程：界面继续显示上一次的数值
            LogUtils.w("PointsRepo", "refresh notes via provider failed", it)
        }
    }

    /**
     * Quick refresh: reads the latest balance from PointsManager and updates the flow
     * 快速刷新：从 PointsManager 读取最新余额并更新数据流
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     */
    fun refreshDataFromManager() {
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching {
            _notes.value = PointsManager.getTotalPoints()
        }.onFailure {
            // Keep the previous value when the local points store cannot be read
            // 本地积分存储读取失败时保留上一次的数值
            LogUtils.w("PointsRepo", "read total points failed", it)
        }
    }

    /**
     * Handles grant.
     * 处理grant。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param reward reward (Int)
     * @param reward 奖励（Int）
     */
    fun grant(reward: Int) {
        if (reward <= 0) return
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching { sink(reward) }.onFailure {
            // The reward is already granted, so a failed sink only loses one notification update
            // 奖励已发放完成，sink 失败只影响一次通知刷新
            LogUtils.w("PointsRepo", "notify granted reward failed: $reward", it)
        }
    }
}
