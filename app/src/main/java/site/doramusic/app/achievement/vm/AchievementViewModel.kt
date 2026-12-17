package site.doramusic.app.achievement.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import site.doramusic.app.achievement.AchievementRegistry
import site.doramusic.app.achievement.AchievementState
import site.doramusic.app.achievement.data.UserAchievement
import site.doramusic.app.achievement.engine.AchievementEngine

/**
 * 页面 ViewModel：首帧装载 + 增量补丁 + 领取。
 *
 * 用 [AndroidViewModel] 的 Application 拿 context，不要在 init 里调用需要外部传入 context 的
 * `bootstrap(context)`，也不要依赖 Koin 的 GlobalContext —— 后台/多进程创建 VM 会崩。
 */
class AchievementViewModel(app: Application) : AndroidViewModel(app) {

    private val engine: AchievementEngine by lazy { AchievementEngine.get(getApplication()) }

    private val _state = MutableStateFlow(AchievementState.initial())
    val state: StateFlow<AchievementState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.Default) { bootstrap() }
        // 引擎补丁按条应用：引擎侧已经 500ms 合并落库，这里不需要再 debounce
        viewModelScope.launch {
            engine.patches.collect { patches ->
                _state.value = AchievementMerger.apply(_state.value, patches)
            }
        }
    }

    private suspend fun bootstrap() {
        AchievementRegistry.ensureLoaded(getApplication())
        // 首帧骨架：结构先出来，避免 loading 空屏
        val skeleton = AchievementRegistry.all().map { it.toSkeletonVM() }
        _state.value = _state.value.copy(
            items = skeleton,
            tabs = AchievementMerger.tabsOf(emptyMap()),
            loading = false,
        )
        // 真实进度回填（DB → 内存 → 合并等级/Tab）
        val rows = engine.loadStates().associateBy { it.key }
        _state.value = AchievementMerger.merge(rows)
    }

    fun onCategoryPicked(cat: String) {
        _state.value = _state.value.copy(currentCategory = cat)
    }

    fun setHighlight(key: String?) {
        _state.value = _state.value.copy(highlightKey = key)
    }

    fun claim(key: String) {
        viewModelScope.launch {
            if (!engine.claim(key)) return@launch
            val st = _state.value
            val old = st.rows[key] ?: UserAchievement(key = key)
            val row = old.copy(status = AchieveStatus.CLAIMED, claimedAt = System.currentTimeMillis())
            _state.value = AchievementMerger.merge(st.rows + (key to row)).copy(
                currentCategory = st.currentCategory,
                highlightKey = st.highlightKey,
            )
        }
    }
}
