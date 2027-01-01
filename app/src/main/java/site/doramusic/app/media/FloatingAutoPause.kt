/**
 * File: FloatingAutoPause.kt
 * 文件：FloatingAutoPause.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Floating timed-pause service: shows a countdown in an overlay window, supports adding/removing time, cancelling and auto-pausing on zero, and adapts to dark mode and initial screen position.
 * 职责：悬浮定时暂停服务：以悬浮窗展示倒计时，支持增减时长、取消与到点自动暂停播放，并适配深色模式与屏幕位置初始化。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.Intent
import android.os.CountDownTimer
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import dora.BaseFloatingWindowService
import dora.util.DensityUtils
import dora.util.ScreenUtils
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.util.PrefsManager
import androidx.core.graphics.toColorInt
import dora.util.RxBus
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import site.doramusic.app.event.RefreshDarkModeEvent
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import kotlin.jvm.java

/**
 * FloatingAutoPause — Media playback.
 * FloatingAutoPause — 媒体播放。
 * Floating timed-pause service: shows a countdown in an overlay window, supports adding/removing time, cancelling and auto-pausing on zero, and adapts to dark mode and initial screen position.
 * 悬浮定时暂停服务：以悬浮窗展示倒计时，支持增减时长、取消与到点自动暂停播放，并适配深色模式与屏幕位置初始化。
 * Main members: ACTION_START, ACTION_UPDATE, ACTION_STOP, ACTION_PLAY, EXTRA_DURATION, MAX_DURATION, STEP_DURATION, tvTime.
 * 主要成员：ACTION_START、ACTION_UPDATE、ACTION_STOP、ACTION_PLAY、EXTRA_DURATION、MAX_DURATION、STEP_DURATION、tvTime。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过协程/调度器执行，避免占用主线程；通过 Intent 或广播与系统及其他组件通信。
 */
class FloatingAutoPause : BaseFloatingWindowService() {

    /**
     * Companion object — Media playback.
     * 伴生对象 — 媒体播放。
     * Floating timed-pause service: shows a countdown in an overlay window, supports adding/removing time, cancelling and auto-pausing on zero, and adapts to dark mode and initial screen position.
     * 悬浮定时暂停服务：以悬浮窗展示倒计时，支持增减时长、取消与到点自动暂停播放，并适配深色模式与屏幕位置初始化。
     * Main members: ACTION_START, ACTION_UPDATE, ACTION_STOP, ACTION_PLAY, EXTRA_DURATION, MAX_DURATION, STEP_DURATION.
     * 主要成员：ACTION_START、ACTION_UPDATE、ACTION_STOP、ACTION_PLAY、EXTRA_DURATION、MAX_DURATION、STEP_DURATION。
     */
    companion object {
        /**
         * action start: immutable constant.
         * 操作启动：不可变常量。
         */
        const val ACTION_START =
            "site.doramusic.app.action.FLOATING_AUTO_PAUSE_START"

        /**
         * action update: immutable constant.
         * 操作更新：不可变常量。
         */
        const val ACTION_UPDATE =
            "site.doramusic.app.action.FLOATING_AUTO_PAUSE_UPDATE"

        /**
         * action stop: immutable constant.
         * 操作停止：不可变常量。
         */
        const val ACTION_STOP =
            "site.doramusic.app.action.FLOATING_AUTO_PAUSE_STOP"

        /**
         * action play: immutable constant.
         * 操作播放：不可变常量。
         */
        const val ACTION_PLAY =
            "site.doramusic.app.action.FLOATING_AUTO_PAUSE_PLAY"

        /**
         * extra duration: immutable constant.
         * extra 时长：不可变常量。
         */
        const val EXTRA_DURATION =
            "site.doramusic.app.extra.AUTO_PAUSE_DURATION"
        /**
         * max duration: immutable constant; initialized to 2 * 60 * 60 * 1000L.
         * 最大时长：不可变常量；初始值为 2 * 60 * 60 * 1000L。
         */
        private const val MAX_DURATION = 2 * 60 * 60 * 1000L
        /**
         * step duration: immutable constant; initialized to 15 * 60 * 1000L.
         * step 时长：不可变常量；初始值为 15 * 60 * 1000L。
         */
        private const val STEP_DURATION = 15 * 60 * 1000L
    }

    /**
     * tv time: initialized to null; type TextView?.
     * tv time：初始值为 null；类型为 TextView?。
     */
    private var tvTime: TextView? = null

    /**
     * remaining time: initialized to 0L.
     * remaining time：初始值为 0L。
     */
    private var remainingTime = 0L

    /**
     * count down timer: initialized to null; type CountDownTimer?.
     * 数量按下计时器：初始值为 null；类型为 CountDownTimer?。
     */
    private var countDownTimer: CountDownTimer? = null

    /**
     * waiting for resume: initialized to false.
     * waiting 为恢复：初始值为 false。
     */
    private var waitingForResume = false

    /**
     * disposable: initialized to CompositeDisposable().
     * disposable：初始值为 CompositeDisposable()。
     */
    private val disposable = CompositeDisposable()
    /**
     * Holds the current scope.
     * 保存当前的作用域。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Callback for start command.
     * 启动 command的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param intent intent (Intent?)
     * @param intent Intent 参数（类型 Intent?）
     * @param flags flags collection
     * @param flags flags集合
     * @param startId start ID (Int)
     * @param startId 启动 ID（Int）
     * @return the resulting int
     * @return 返回int
     */
    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (intent?.action) {
            ACTION_START -> {
                val duration = intent.getLongExtra(
                    EXTRA_DURATION,
                    0L
                )
                if (duration > 0L) {
                    waitingForResume = false
                    startCountdown(duration)
                }
            }
            ACTION_UPDATE -> {
                val duration = intent.getLongExtra(
                    EXTRA_DURATION,
                    0L
                )
                if (duration > 0L) {
                    waitingForResume = false
                    startCountdown(duration)
                }
            }
            ACTION_PLAY -> {
                handlePlay()
            }
            ACTION_STOP -> {
                waitingForResume = false
                stopCountdown()
                stopSelf()
            }
        }
        return START_STICKY
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.view_floating_auto_pause
    }

    /**
     * Returns initial position.
     * 返回initial 位置。
     * @return the resulting int array
     * @return 返回int array
     */
    override fun getInitialPosition(): IntArray {
        return intArrayOf(
            ScreenUtils.getScreenWidth() - DensityUtils.DP100,
            ScreenUtils.getScreenHeight() - DensityUtils.DP100
        )
    }

    /**
     * Initializes views.
     * 初始化views。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initViews() {
        tvTime = findViewById(
            R.id.tv_floating_auto_pause_time
        )
        val tvMinus = findViewById<TextView>(
            R.id.tv_floating_auto_pause_minus
        )
        val tvPlus = findViewById<TextView>(
            R.id.tv_floating_auto_pause_plus
        )
        val tvCancel = findViewById<TextView>(
            R.id.tv_floating_auto_pause_cancel
        )
        tvMinus.setOnClickListener {
            TrackAnalysis.report(scope, EventType.EVENT_TYPE_DECREASE_SLEEP_TIMER)
            decreaseTime()
        }
        tvPlus.setOnClickListener {
            TrackAnalysis.report(scope, EventType.EVENT_TYPE_INCREASE_SLEEP_TIMER)
            increaseTime()
        }
        tvCancel.setOnClickListener {
            TrackAnalysis.report(scope, EventType.EVENT_TYPE_CANCEL_SLEEP_TIMER)
            cancelAutoPause()
        }
        updateTime()
        // Initial dark mode styling
        // 初始深色模式样式
        applyDarkModeStyle()
        // Listen for dark mode changes
        // 监听深色模式变化
        addDisposable(
            RxBus.getInstance()
                .toObservable(RefreshDarkModeEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    applyDarkModeStyle()
                }
        )
    }

    /**
     * Refreshes dark mode.
     * 刷新深色模式模式。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun applyDarkModeStyle() {
        val darkMode = PrefsManager(this).getDarkMode()
        val llContainer = findViewById<LinearLayout>(R.id.ll_floating_auto_pause)
        val drawable = ContextCompat.getDrawable(this, R.drawable.shape_floating_border)
        applyDarkModeBackground(
            darkMode,
            llContainer,
            drawable,
            "#37393C".toColorInt(),
            "#E4E6F5".toColorInt()
        )
        applyDarkModeTextColor(
            darkMode,
            findViewById<TextView>(R.id.tv_floating_auto_pause_time),
            "#FFFFFF".toColorInt(),
            getColor(R.color.colorTextPrimary)
        )
        applyDarkModeTextColors(
            darkMode,
            arrayOf(
                findViewById<TextView>(R.id.tv_floating_auto_pause_plus),
                findViewById<TextView>(R.id.tv_floating_auto_pause_minus)
            ),
            "#FFFFFF".toColorInt(),
            getColor(R.color.colorTextSecondary)
        )
    }

    /**
     * Adds disposable.
     * 添加disposable。
     * @param d parameter of type Disposable
     * @param d 类型为 Disposable 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addDisposable(d: Disposable) {
        disposable.add(d)
    }

    /**
     * Starts countdown.
     * 启动倒计时。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param duration duration in milliseconds
     * @param duration 以毫秒为单位的时长
     * @return the resulting fun
     * @return 返回函数
     */
    private fun startCountdown(duration: Long) {
        countDownTimer?.cancel()
        remainingTime = duration.coerceIn(
            0L,
            MAX_DURATION
        )
        updateTime()
        countDownTimer = object : CountDownTimer(
            remainingTime,
            1000L
        ) {

            override fun onTick(millisUntilFinished: Long) {
                remainingTime = millisUntilFinished
                updateTime()
            }

            override fun onFinish() {
                remainingTime = 0L
                updateTime()
                handleTimeout()
            }
        }.start()
    }

    /**
     * Handles timeout.
     * 处理超时。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun handleTimeout() {
        stopCountdown()
        if (MediaManager.playState == AppConfig.MPS_PLAYING) {
            MediaManager.pause()
        } else {
            waitingForResume = true
        }
        stopSelf()
    }

    /**
     * Handles play.
     * 处理播放。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun handlePlay() {
        if (!waitingForResume) {
            return
        }
        waitingForResume = false
        MediaManager.pause()
        stopSelf()
    }

    /**
     * Handles increase time.
     * 处理increase time。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun increaseTime() {
        waitingForResume = false
        val duration = (remainingTime + STEP_DURATION)
            .coerceAtMost(MAX_DURATION)
        startCountdown(duration)
    }

    /**
     * Handles decrease time.
     * 处理decrease time。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun decreaseTime() {
        val duration = remainingTime - STEP_DURATION
        if (duration <= 0L) {
            waitingForResume = false
            stopCountdown()
            remainingTime = 0L
            updateTime()
            MediaManager.pause()
            stopSelf()
            return
        }
        startCountdown(duration)
    }

    /**
     * Cancels auto pause.
     * 取消自动暂停。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun cancelAutoPause() {
        waitingForResume = false
        stopCountdown()
        remainingTime = 0L
        updateTime()
        stopSelf()
    }

    /**
     * Updates time.
     * 更新time。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateTime() {
        tvTime?.text = formatTime(remainingTime)
    }

    /**
     * Formats time.
     * 格式化time。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param time time value in milliseconds
     * @param time 以毫秒为单位的时间值
     * @return the resulting string
     * @return 返回string
     */
    private fun formatTime(time: Long): String {
        val totalSeconds =
            (time / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes =
            (totalSeconds % 3600) / 60
        val seconds =
            totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(
                hours,
                minutes,
                seconds
            )
        } else {
            "%02d:%02d".format(
                minutes,
                seconds
            )
        }
    }

    /**
     * Stops countdown.
     * 停止倒计时。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun stopCountdown() {
        countDownTimer?.cancel()
        countDownTimer = null
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Stop the countdown and cancel pending work so no callback runs after destroy
        // 停止倒计时并取消待执行任务，确保销毁后不再有回调运行
        stopCountdown()
        waitingForResume = false
        tvTime = null
        disposable.clear()
        scope.cancel()
        super.onDestroy()
    }
}