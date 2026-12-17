package site.doramusic.app.achievement.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import site.doramusic.app.score.PointsManager
import site.doramusic.app.score.PointsSource

/**
 * 音符发奖入口。
 *
 * 成就点**不在这里落库**：等级点 = 已领取成就的 points 求和（见 AchievementMerger），
 * 这样天然幂等，不需要额外一张表，也不会和音符账户混在一起。
 */
object PointsRepo {

    /** 页面顶部「音符」余额展示用，业务侧可注入；不注入就显示 0 */
    private val _notes = MutableStateFlow(0)
    val notes: StateFlow<Int> = _notes.asStateFlow()

    /**
     * 真正的发放入口，默认对接 PointsManager
     * 如果你后续要切别的实现，依然可以 installSink 覆盖
     */
    private var sink: (Int) -> Unit = { reward ->
        PointsManager.addPoints(type = PointsSource.TASK.name, points = reward)
    }

    fun installSink(newSink: (Int) -> Unit) {
        sink = newSink
    }

    fun installNotesProvider(provider: () -> Int) {
        runCatching { _notes.value = provider() }
    }

    fun refreshNotes(provider: () -> Int) {
        runCatching { _notes.value = provider() }
    }

    /** 快捷刷新：直接从 PointsManager 读取最新余额更新 flow */
    fun refreshFromManager() {
        runCatching {
            _notes.value = PointsManager.getTotalPoints()
        }
    }

    fun grant(reward: Int) {
        if (reward <= 0) return
        runCatching { sink(reward) }
    }
}
