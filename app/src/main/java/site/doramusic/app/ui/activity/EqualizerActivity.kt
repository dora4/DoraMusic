/**
 * File: EqualizerActivity.kt
 * 文件：EqualizerActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: 5-band equalizer page: shows sliders ordered [low, low-mid, mid, high-mid, high] where positive boosts and negative cuts, with preset switching, decibel saving and description updates.
 * 职责：5 段均衡器设置页：按顺序 [低频,低中频,中频,中高频,高频] 展示滑块，正数增益/负数衰减，支持预设切换、保存分贝值与简介文案更新。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.media.audiofx.Equalizer
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.lifecycle.lifecycleScope
import com.alibaba.android.arouter.facade.annotation.Route
import dora.util.LogUtils
import dora.util.StatusBarUtils
import dora.widget.DoraEqualizerView
import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityEqualizerBinding
import site.doramusic.app.media.MediaManager
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.PrefsManager
import site.doramusic.app.util.ThemeSelector

/**
 * Equalizer screen. EQ presets: 5 bands, ordered [low, low-mid, mid, high-mid, high]
 * 均衡器界面。EQ预设：5段，顺序 [低频, 低中频, 中频, 中高频, 高频]
 * Positive = boost (slider down); negative = attenuation (slider up)
 * 正数 = 增益（滑块向下）；负数 = 衰减（滑块向上）
 * Range: -12 ~ +12 dB
 * 范围：-12 ~ +12 dB
 * Note: this control's UI direction is inverted versus a normal EQ! Pull up = attenuation, pull down = boost
 * 注意：本控件UI方向和常规EQ相反！上拉=衰减，下拉=增益
 *
 * 5-band equalizer page: shows sliders ordered [low, low-mid, mid, high-mid, high] where positive boosts and negative cuts, with preset switching, decibel saving and description updates.
 * 5 段均衡器设置页：按顺序 [低频,低中频,中频,中高频,高频] 展示滑块，正数增益/负数衰减，支持预设切换、保存分贝值与简介文案更新。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: prefsManager, eqDescMap, eqNameMap, applyingPreset, markEqUsed, getLayoutId, onSetStatusBar, getEqualizerFreq.
 * 主要成员：prefsManager、eqDescMap、eqNameMap、applyingPreset、markEqUsed、getLayoutId、onSetStatusBar、getEqualizerFreq。
 * Key behavior: Reads or writes persisted preferences.
 * 关键行为：读写本地持久化偏好设置。
 */
@Route(path = ARoutePath.ACTIVITY_EQUALIZER)
class EqualizerActivity : BaseSkinActivity<ActivityEqualizerBinding>(),
    DoraEqualizerView.OnUpdateDecibelListener {

    /**
     * preferences manager: type PrefsManager.
     * 偏好设置管理器：类型为 PrefsManager。
     */
    private lateinit var prefsManager: PrefsManager

    /** RadioButton id -> description text */
    /** RadioButton id -> 简介文案 */
    private val eqDescMap: Map<Int, Int> = mapOf(
        R.id.rb_equalizer_off to R.string.eq_desc_off,
        R.id.rb_equalizer_custom to R.string.eq_desc_custom,
        R.id.rb_equalizer_pop to R.string.eq_desc_pop,
        R.id.rb_equalizer_dance to R.string.eq_desc_dance,
        R.id.rb_equalizer_blues to R.string.eq_desc_blues,
        R.id.rb_equalizer_classical to R.string.eq_desc_classical,
        R.id.rb_equalizer_jazz to R.string.eq_desc_jazz,
        R.id.rb_equalizer_slow_rock to R.string.eq_desc_slow_rock,
        R.id.rb_equalizer_electronic to R.string.eq_desc_electronic,
        R.id.rb_equalizer_rock to R.string.eq_desc_rock,
        R.id.rb_equalizer_country to R.string.eq_desc_country
    )

    /** RadioButton id -> EQ type name (for analytics) */
    /** RadioButton id -> EQ 类型名（埋点用） */
    private val eqNameMap: Map<Int, String> = mapOf(
        R.id.rb_equalizer_off to "off",
        R.id.rb_equalizer_custom to "custom",
        R.id.rb_equalizer_pop to "pop",
        R.id.rb_equalizer_dance to "dance",
        R.id.rb_equalizer_blues to "blues",
        R.id.rb_equalizer_classical to "classical",
        R.id.rb_equalizer_jazz to "jazz",
        R.id.rb_equalizer_slow_rock to "slow rock",
        R.id.rb_equalizer_electronic to "electronic",
        R.id.rb_equalizer_rock to "rock",
        R.id.rb_equalizer_country to "country"
    )

    // ===================== achievement: sound engineer =====================
    // ===================== 成就：调音师 =====================

    /** Switching presets: onUpdateDecibel is triggered by code and does not count as manual tuning */
    /** 预设切换中：onUpdateDecibel 由代码触发，不算用户手动调音 */
    private var applyingPreset = false

    /**
     * Used the equalizer: tapping any non-Off tab counts once.
     * 用过均衡器：点任意非“关闭” tab 记一次。
     * Writes DataSource before pushing the event (evaluators read DataSource); no de-duplication, every tap counts.
     * 先写 DataSource 再推事件（评估器读的是 DataSource）；不去重，每点一次算一次。
     *
     * @param checkedId checked ID (Int)
     * @param checkedId checked ID 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun markEqualizerUsed(checkedId: Int) {
        if (checkedId == R.id.rb_equalizer_off) return
        AchHelper.onEqualizer(this)
    }

    // =====================================================

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_equalizer
    }

    /**
     * Callback for set status bar.
     * 设置状态栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetStatusBar() {
        StatusBarUtils.setTransparencyStatusBar(this)
    }

    /**
     * Get the frequencies supported by the equalizer.
     * 获取均衡器支持的频率。
     *
     * @return
     * 返回值
     */
    private fun getEqualizerFreq(): IntArray {
        val equalizer = Equalizer(0, 0)
        val bands = equalizer.numberOfBands
        val freqs = IntArray(bands.toInt())
        for (i in 0 until bands) {
            val centerFreq = equalizer.getCenterFreq(i.toShort()) / 1000
            freqs[i] = centerFreq
        }
        equalizer.release()
        return freqs
    }

    /**
     * Switch the description text
     * 切换描述文本
     * @param checkedId checked ID (Int)
     * @param checkedId checked ID 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateEqualizerDescription(checkedId: Int) {
        mBinding.tvEqualizerDesc.setText(eqDescMap[checkedId] ?: R.string.eq_desc_off)
    }

    /**
     * Safely parses the stored dB string, falling back to all zeros when the cache is empty or malformed, avoiding NumberFormatException
     * 安全解析存储的分贝字符串，缓存为空或格式错误时回退为全 0，避免 NumberFormatException
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param size number of elements
     * @param size 元素数量
     * @return the resulting int array
     * @return 返回int array
     */
    private fun parseSavedDecibels(size: Int): IntArray {
        val result = IntArray(size)
        val raw = prefsManager.getEqualizerDecibels()
        if (raw.isEmpty()) return result
        try {
            val parts = raw.split(",")
            for (i in 0 until minOf(parts.size, size)) {
                result[i] = parts[i].trim().toInt()
            }
        } catch (e: NumberFormatException) {
            // Saved value is corrupted: fall back to flat (all zero) bands instead of crashing
            // 已保存的数值损坏：回退到全 0 的平坦曲线，而不是崩溃
            LogUtils.w("EqualizerActivity", "parse saved equalizer decibels failed: $raw", e)
            return IntArray(size)
        }
        return result
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityEqualizerBinding)
     * @param binding 绑定（ActivityEqualizerBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityEqualizerBinding) {
        binding.statusbarEqualizer.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarEqualizer)
        ThemeSelector.applyViewThemeStyle(binding.titlebarEqualizer)
        prefsManager = PrefsManager(this)
        val equalizerFreq = getEqualizerFreq()
        val size = equalizerFreq.size
        val decibels = parseSavedDecibels(size)
        val allZero = decibels.all { it == 0 }
        if (allZero) {
            // Select the first by default
            // 默认选中第一个
            binding.rgEqualizer.check(R.id.rb_equalizer_off)
            updateEqualizerDescription(R.id.rb_equalizer_off)
            binding.evEqualizer.setDecibels(intArrayOf(0, 0, 0, 0, 0))
            onUpdateDecibel(intArrayOf(0, 0, 0, 0, 0))
            binding.evEqualizer.setTouchable(false)
            binding.evEqualizer.resetState()
        } else {
            // Restores the matching tab from the saved preset type; falls back to custom when nothing matches (including old versions that only stored decibel values)
            // 按保存的预设类型恢复对应 tab；无匹配（含老版本仅存分贝值）回退到自定义
            val savedPreset = prefsManager.getEqualizerPreset()
            val checkedId = eqNameMap.entries.firstOrNull { it.value == savedPreset }?.key
                ?: R.id.rb_equalizer_custom
            binding.rgEqualizer.check(checkedId)
            updateEqualizerDescription(checkedId)
            binding.evEqualizer.setDecibels(decibels)
            onUpdateDecibel(decibels)
            binding.evEqualizer.setTouchable(checkedId == R.id.rb_equalizer_custom)
            binding.evEqualizer.resetState()
        }
        binding.rbEqualizerOff.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerCustom.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerPop.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerDance.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerBlues.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerClassical.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerJazz.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerSlowRock.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerElectronic.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerRock.buttonDrawable = BitmapDrawable()
        binding.rbEqualizerCountry.buttonDrawable = BitmapDrawable()
        val skinThemeColor = ThemeSelector.getThemeColor(this)
        binding.evEqualizer.setThemeColor(skinThemeColor)
        val colors = intArrayOf(skinThemeColor, Color.WHITE)
        val state = arrayOf(intArrayOf(android.R.attr.state_checked), IntArray(0))
        val colorStateList = ColorStateList(state, colors)
        binding.rbEqualizerOff.setTextColor(colorStateList)
        binding.rbEqualizerCustom.setTextColor(colorStateList)
        binding.rbEqualizerPop.setTextColor(colorStateList)
        binding.rbEqualizerDance.setTextColor(colorStateList)
        binding.rbEqualizerBlues.setTextColor(colorStateList)
        binding.rbEqualizerClassical.setTextColor(colorStateList)
        binding.rbEqualizerJazz.setTextColor(colorStateList)
        binding.rbEqualizerSlowRock.setTextColor(colorStateList)
        binding.rbEqualizerElectronic.setTextColor(colorStateList)
        binding.rbEqualizerRock.setTextColor(colorStateList)
        binding.rbEqualizerCountry.setTextColor(colorStateList)
        binding.evEqualizer.setDecibels(decibels)
        binding.evEqualizer.setFreqs(equalizerFreq)
        binding.evEqualizer.setOnUpdateDecibelListener(this)
        binding.rgEqualizer.setOnCheckedChangeListener { _, checkedId ->
            // Remembers the selected preset type and jumps straight to that tab next time
            // 记住选中的预设类型，下次进入直接定位到该 tab
            prefsManager.saveEqualizerPreset(eqNameMap[checkedId] ?: "custom")
            // ===== achievement: tapping any non-Off tab counts once =====
            // ===== 成就：点任意非“关闭” tab 记一次 =====
            markEqualizerUsed(checkedId)
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (checkedId) {
                // Off
                // 关闭
                R.id.rb_equalizer_off
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CLOSE_EQUALIZER)
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_OFF)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_OFF)
                    applyingPreset = false
                }
                // Custom
                // 自定义
                R.id.rb_equalizer_custom
                    -> {
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "custom")
                    )
                    updateEqualizerDescription(checkedId)
                    val result = parseSavedDecibels(getEqualizerFreq().size)
                    binding.evEqualizer.setDecibels(result)
                    binding.evEqualizer.setTouchable(true)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(result)
                }
                // Pop
                // 流行
                R.id.rb_equalizer_pop
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "pop")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_POP)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_POP)
                    applyingPreset = false
                }
                // Dance
                // 舞曲
                R.id.rb_equalizer_dance
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "dance")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_DANCE)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_DANCE)
                    applyingPreset = false
                }
                // Blues
                // 蓝调
                R.id.rb_equalizer_blues
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "blues")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_BLUES)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_BLUES)
                    applyingPreset = false
                }
                // Classical
                // 古典
                R.id.rb_equalizer_classical
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "classical")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_CLASSICAL)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_CLASSICAL)
                    applyingPreset = false
                }
                // Jazz
                // 爵士
                R.id.rb_equalizer_jazz
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "jazz")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_JAZZ)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_JAZZ)
                    applyingPreset = false
                }
                // Slow Rock
                // 慢摇滚
                R.id.rb_equalizer_slow_rock
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "slow rock")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_SLOW_ROCK)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_SLOW_ROCK)
                    applyingPreset = false
                }
                // Electronic
                // 电子
                R.id.rb_equalizer_electronic
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "electronic")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_ELECTRONIC)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_ELECTRONIC)
                    applyingPreset = false
                }
                // Rock
                // 摇滚
                R.id.rb_equalizer_rock
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "rock")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_ROCK)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_ROCK)
                    applyingPreset = false
                }
                // Countryside
                // 乡村
                R.id.rb_equalizer_country
                    -> {
                    applyingPreset = true
                    TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_USE_EQUALIZER,
                        mapOf("type" to "country")
                    )
                    updateEqualizerDescription(checkedId)
                    binding.evEqualizer.setDecibels(EQ_PRESET_COUNTRY)
                    binding.evEqualizer.setTouchable(false)
                    binding.evEqualizer.resetState()
                    onUpdateDecibel(EQ_PRESET_COUNTRY)
                    applyingPreset = false
                }
            }
        }
    }

    /**
     * Callback for update decibel.
     * 更新分贝的回调。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @param decibels decibels collection
     * @param decibels 分贝集合
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onUpdateDecibel(decibels: IntArray) {
        prefsManager.saveEqualizerDecibels(decibels)
        MediaManager.setEqualizer(decibels)
        // Dragging the slider does not count separately: tapping a tab already records via markEqUsed, avoiding double counting one interaction
        // 手动拖滑块不再单独计数：点 tab 已在 markEqUsed 记过，避免一次点按重复计
    }

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * 5-band equalizer page: shows sliders ordered [low, low-mid, mid, high-mid, high] where positive boosts and negative cuts, with preset switching, decibel saving and description updates.
     * 5 段均衡器设置页：按顺序 [低频,低中频,中频,中高频,高频] 展示滑块，正数增益/负数衰减，支持预设切换、保存分贝值与简介文案更新。
     * Main members: EQ_PRESET_OFF, EQ_PRESET_POP, EQ_PRESET_DANCE, EQ_PRESET_BLUES, EQ_PRESET_CLASSICAL, EQ_PRESET_JAZZ, EQ_PRESET_SLOW_ROCK, EQ_PRESET_ELECTRONIC.
     * 主要成员：EQ_PRESET_OFF、EQ_PRESET_POP、EQ_PRESET_DANCE、EQ_PRESET_BLUES、EQ_PRESET_CLASSICAL、EQ_PRESET_JAZZ、EQ_PRESET_SLOW_ROCK、EQ_PRESET_ELECTRONIC。
     */
    companion object {

        /**
         * equalizer preset off: initialized to intArrayOf(0, 0, 0, 0, 0).
         * 均衡器 preset off：初始值为 intArrayOf(0, 0, 0, 0, 0)。
         */
        // Turn the equalizer off
        // 关闭均衡器
        val EQ_PRESET_OFF = intArrayOf(0, 0, 0, 0, 0)

        /**
         * equalizer preset pop: initialized to intArrayOf(3, 2, -2, 2, 3).
         * 均衡器 preset pop：初始值为 intArrayOf(3, 2, -2, 2, 3)。
         */
        // Pop: low+ and high+ with recessed mids, shallow V
        // 流行，低+、高+，中间收，浅V
        val EQ_PRESET_POP = intArrayOf(3, 2, -2, 2, 3)

        /**
         * equalizer preset dance: initialized to intArrayOf(6, 3, -1, 2, 1).
         * 均衡器 preset dance：初始值为 intArrayOf(6, 3, -1, 2, 1)。
         */
        // Dance: low boost, punchy kick
        // 舞曲，低频增益，底鼓有力
        val EQ_PRESET_DANCE = intArrayOf(6, 3, -1, 2, 1)

        /**
         * equalizer preset blues: initialized to intArrayOf(2, -2, -1, 2, 2).
         * 均衡器 preset blues：初始值为 intArrayOf(2, -2, -1, 2, 2)。
         */
        // Blues: slight low and high lift, recessed mids
        // 蓝调，微微抬低、高，收中频
        val EQ_PRESET_BLUES = intArrayOf(2, -2, -1, 2, 2)

        /**
         * equalizer preset classical: initialized to intArrayOf(-7, -2, 0, 7, 8).
         * 均衡器 preset classical：初始值为 intArrayOf(-7, -2, 0, 7, 8)。
         */
        // Classical: cut low frequencies for clarity, lift high overtones
        // 古典，压低低频防浑浊，抬高频泛音
        val EQ_PRESET_CLASSICAL = intArrayOf(-7, -2, 0, 7, 8)

        /**
         * equalizer preset jazz: initialized to intArrayOf(5, 3, -3, -1, -2).
         * 均衡器 preset jazz：初始值为 intArrayOf(5, 3, -3, -1, -2)。
         */
        // Jazz: lift the low-end bass, tame highs to avoid harshness
        // 爵士，抬低频贝斯，收高频防刺耳
        val EQ_PRESET_JAZZ = intArrayOf(5, 3, -3, -1, -2)

        /**
         * equalizer preset slow rock: initialized to intArrayOf(4, 3, -2, -3, 1).
         * 均衡器 preset slow rock：初始值为 intArrayOf(4, 3, -2, -3, 1)。
         */
        // Slow rock: restrained low boost, no distortion
        // 慢摇，低频增益克制，不破
        val EQ_PRESET_SLOW_ROCK = intArrayOf(4, 3, -2, -3, 1)

        /**
         * equalizer preset electronic: initialized to intArrayOf(6, 2, 3, 2, -2).
         * 均衡器 preset electronic：初始值为 intArrayOf(6, 2, 3, 2, -2)。
         */
        // Electronic: low and mid boost, EDM kick and synths
        // 电子，低频+中频增益，EDM底鼓、合成器
        val EQ_PRESET_ELECTRONIC = intArrayOf(6, 2, 3, 2, -2)

        /**
         * equalizer preset rock: initialized to intArrayOf(5, 3, 2, -1, -3).
         * 均衡器 preset rock：初始值为 intArrayOf(5, 3, 2, -1, -3)。
         */
        // Rock: low and mid boost, solid and punchy
        // 摇滚，低、中增益，扎实有力
        val EQ_PRESET_ROCK = intArrayOf(5, 3, 2, -1, -3)

        /**
         * equalizer preset country: initialized to intArrayOf(3, 2, -2, -1, 4).
         * 均衡器 preset country：初始值为 intArrayOf(3, 2, -2, -1, 4)。
         */
        // Country: slight low and high boost, clean and bright
        // 乡村，轻微低增、高增，干净明亮
        val EQ_PRESET_COUNTRY = intArrayOf(3, 2, -2, -1, 4)
    }
}