/**
 * File: AchievementViewModel.kt
 * 文件：AchievementViewModel.kt
 * Package: site.doramusic.app.achievement.vm
 * 包名：site.doramusic.app.achievement.vm
 * Responsibility: ViewModel for the achievement center page: uses AndroidViewModel to hold the Application context and handles the first load, category switching, highlighting and claiming.
 * 职责：成就中心页面 ViewModel：借助 AndroidViewModel 持有 Application 上下文，负责首帧装载、分类切换、高亮与领取操作。
 * Role: State holder (ViewModel)
 * 角色：状态持有者（ViewModel）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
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
 * Page ViewModel: initial load + incremental patches + claiming.
 * 页面 ViewModel：首帧装载 + 增量补丁 + 领取。
 *
 * Use [AndroidViewModel]'s Application as context; do not call anything in init that requires an externally supplied context
 * 用 [AndroidViewModel] 的 Application 拿 context，不要在 init 里调用需要外部传入 context 的
 * `bootstrap(context)`, and do not rely on Koin's GlobalContext — creating the VM in the background or in another process would crash.
 * `bootstrap(context)`，也不要依赖 Koin 的 GlobalContext —— 后台/多进程创建 VM 会崩。
 *
 * ViewModel for the achievement center page: uses AndroidViewModel to hold the Application context and handles the first load, category switching, highlighting and claiming.
 * 成就中心页面 ViewModel：借助 AndroidViewModel 持有 Application 上下文，负责首帧装载、分类切换、高亮与领取操作。
 * Main members: engine, _state, state, bootstrap, skeleton, rows, onCategoryPicked, setHighlight.
 * 主要成员：engine、_state、state、bootstrap、skeleton、rows、onCategoryPicked、setHighlight。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work; Debounces or delays repeated input.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务；对重复输入做防抖或延时处理。
 */
class AchievementViewModel(app: Application) : AndroidViewModel(app) {

    /**
     * engine: used by get, loadStates, claim; type AchievementEngine by lazy.
     * 引擎：被 get、loadStates、claim 使用；类型为 AchievementEngine by lazy。
     */
    private val engine: AchievementEngine by lazy { AchievementEngine.get(getApplication()) }

    /**
     * state: used by initial, asStateFlow, copy, merge.
     * 状态：被 initial、asStateFlow、copy、merge 使用。
     */
    private val _state = MutableStateFlow(AchievementState.initial())

    /**
     * state: used by asStateFlow; initialized to _state.asStateFlow(); type StateFlow<AchievementState>.
     * 状态：被 asStateFlow 使用；初始值为 _state.asStateFlow()；类型为 StateFlow<AchievementState>。
     */
    val state: StateFlow<AchievementState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.Default) { bootstrap() }
        // Engine patches are applied entry by entry; the engine already coalesces flushes at 500ms, so no extra debounce here
        // 引擎补丁按条应用：引擎侧已经 500ms 合并落库，这里不需要再 debounce
        viewModelScope.launch {
            engine.patches.collect { patches ->
                _state.value = AchievementMerger.apply(_state.value, patches)
            }
        }
    }

    /**
     * Handles bootstrap.
     * 处理bootstrap。
     * @return the resulting suspend fun
     * @return 返回suspend 函数
     */
    private suspend fun bootstrap() {
        AchievementRegistry.ensureLoaded(getApplication())
        // First-frame skeleton: structure appears first, avoiding a blank loading screen
        // 首帧骨架：结构先出来，避免 loading 空屏
        val skeleton = AchievementRegistry.all().map { it.toSkeletonVM() }
        _state.value = _state.value.copy(
            items = skeleton,
            tabs = AchievementMerger.tabsOf(emptyMap()),
            loading = false,
        )
        // Real progress backfill (DB -> memory -> merge level/tabs)
        // 真实进度回填（DB → 内存 → 合并等级/Tab）
        val rows = engine.loadStates().associateBy { it.key }
        _state.value = AchievementMerger.merge(rows)
    }

    /**
     * Callback for category picked.
     * category picked的回调。
     * @param cat cat (String)
     * @param cat cat 参数（类型 String）
     */
    fun onCategoryPicked(cat: String) {
        _state.value = _state.value.copy(currentCategory = cat)
    }

    /**
     * Sets highlight.
     * 设置highlight。
     * @param key lookup key
     * @param key 查找键
     */
    fun setHighlightedText(key: String?) {
        _state.value = _state.value.copy(highlightKey = key)
    }

    /**
     * Handles claim.
     * 处理领取。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * @param key lookup key
     * @param key 查找键
     */
    fun claim(key: String) {
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        viewModelScope.launch {
            if (!engine.claim(key)) return@launch
            val st = _state.value
            val old = st.rows[key] ?: UserAchievement(key = key)
            val row = old.copy(status = AchStatus.CLAIMED, claimedAt = System.currentTimeMillis())
            _state.value = AchievementMerger.merge(st.rows + (key to row)).copy(
                currentCategory = st.currentCategory,
                highlightKey = st.highlightKey,
            )
        }
    }
}
