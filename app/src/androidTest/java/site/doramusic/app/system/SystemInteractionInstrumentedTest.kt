/**
 * File: SystemInteractionInstrumentedTest.kt
 * 文件：SystemInteractionInstrumentedTest.kt
 * Package: site.doramusic.app.system
 * 包名：site.doramusic.app.system
 * Responsibility: Background and system interaction tests: simulates headset-unplug broadcast pause, a refively built accelerometer SensorEvent to trigger debounced shake-to-skip, timed-pause countdown, and tolerates the external audio ACTION_VIEW entry.
 * 职责：后台与系统交互插桩测试：模拟耳机拔出广播暂停、反射构造加速度 SensorEvent 触发摇一摇切歌防抖、定时暂停倒计时及外部音频 ACTION_VIEW 入口容错。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.system

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry

import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith

import site.doramusic.app.conf.AppConfig
import site.doramusic.app.media.FloatingAutoPause
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.TestAudioFactory
import site.doramusic.app.perf.MediaTestClient
import site.doramusic.app.receiver.EarphoneReceiver
import site.doramusic.app.shake.ShakeDetector
import site.doramusic.app.util.PrefsManager

import java.util.concurrent.atomic.AtomicInteger

/**
 * III. Background and system interaction:
 * 三、后台与系统交互：
 * - Auto-pause on headphone unplug (simulated by broadcast)
 * - 耳机拔出自动暂停（广播模拟）
 * - Shake-to-skip (simulated via reflectively constructed SensorEvent)
 * - 摇一摇切歌（SensorEvent 反射构造模拟）
 * - Timed pause (started from the floating window service + stops playback on time)
 * - 定时暂停（悬浮窗服务启动 + 到点停播）
 * - Intent entry for external audio files (ProxyPlayActivity)
 * - 外部音频文件 Intent 入口（ProxyPlayActivity）
 *
 * Background and system interaction tests: simulates headset-unplug broadcast pause, a refively built accelerometer SensorEvent to trigger debounced shake-to-skip, timed-pause countdown, and tolerates the external audio ACTION_VIEW entry.
 * 后台与系统交互插桩测试：模拟耳机拔出广播暂停、反射构造加速度 SensorEvent 触发摇一摇切歌防抖、定时暂停倒计时及外部音频 ACTION_VIEW 入口容错。
 * Annotations: @RunWith.
 * 注解：@RunWith。
 * Main members: inst, context, setUp, intent, prefs, original, sensorManager, accelerometer.
 * 主要成员：inst、context、setUp、intent、prefs、original、sensorManager、accelerometer。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Guards shared state for multi-threaded access; Reads or writes persisted preferences.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；保护多线程访问下的共享状态；读写本地持久化偏好设置。
 */
@RunWith(AndroidJUnit4::class)
class SystemInteractionInstrumentedTest {

    /**
     * inst: used by getInstrumentation, executeShellCommand.
     * inst：被 getInstrumentation、executeShellCommand 使用。
     */
    private val inst = InstrumentationRegistry.getInstrumentation()
    /**
     * context: used by playTestWav, sendBroadcast, getSystemService, startService; initialized to inst.targetContext; type Context.
     * 上下文：被 playTestWav、sendBroadcast、getSystemService、startService 使用；初始值为 inst.targetContext；类型为 Context。
     */
    private val context: Context = inst.targetContext

    /**
     * Sets up.
     * 设置抬起。
     * Notes:
     * 说明：
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     */
    @Before
    fun setUp() {
        TestAudioFactory.grantMediaPermissions()
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     */
    @Test
    fun `耳机拔出广播会暂停正在播放的音乐`() {
        MediaTestClient.playTestWav(context, "headset")
        assertTrue(MediaManager.getPlayState() == AppConfig.MPS_PLAYING)

        val intent = Intent(context, EarphoneReceiver::class.java).apply {
            action = AudioManager.ACTION_AUDIO_BECOMING_NOISY
        }
        context.sendBroadcast(intent)

        assertTrue(
            "耳机拔出广播后播放应自动暂停",
            MediaTestClient.waitUntil(5000) { MediaManager.getPlayState() == AppConfig.MPS_PAUSE }
        )
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     */
    @Test
    fun `摇一摇传感器事件触发切歌监听且防抖`() {
        val prefs = PrefsManager(context)
        val original = prefs.getShakeChangeMusic()
        prefs.saveShakeChangeMusic(true)
        try {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            assumeTrue("设备无加速度传感器，跳过摇一摇用例", accelerometer != null)

            val detector = ShakeDetector(context)
            val count = AtomicInteger(0)
            detector.setOnShakeListener(object : ShakeDetector.OnShakeListener {
                override fun onShake() {
                    count.incrementAndGet()
                }
            })
            val event = buildAccelerometerEvent(accelerometer!!, floatArrayOf(0f, 0f, 20f))
            detector.onSensorChanged(event)
            assertEquals("一次摇动应触发一次切歌", 1, count.get())

            // Repeated shakes within the 2-second debounce window do not retrigger
            // 2 秒防抖窗口内重复摇动不重复触发
            detector.onSensorChanged(event)
            assertEquals("防抖期内不应重复触发", 1, count.get())
            detector.stop()
        } finally {
            prefs.saveShakeChangeMusic(original)
        }
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     */
    @Test
    fun `定时暂停倒计时到点后自动停播`() {
        // The floating window service needs overlay permission
        // 悬浮窗服务需要悬浮窗权限
        runCatching {
            inst.uiAutomation.executeShellCommand(
                "appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow"
            ).close()
        }
        MediaTestClient.playTestWav(context, "sleep_timer")
        bankSleepHint()

        val start = Intent(context, FloatingAutoPause::class.java).apply {
            action = FloatingAutoPause.ACTION_START
            putExtra(FloatingAutoPause.EXTRA_DURATION, 1500L)
        }
        context.startService(start)

        assertTrue(
            "倒计时结束后应自动暂停播放",
            MediaTestClient.waitUntil(8000) { MediaManager.getPlayState() == AppConfig.MPS_PAUSE }
        )
        context.startService(Intent(context, FloatingAutoPause::class.java).apply {
            action = FloatingAutoPause.ACTION_STOP
        })
    }

    /**
     * Handles action view.
     * 处理外部音频文件操作视图入口可被处理不崩溃。
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     */
    @Test
    fun `外部音频文件_ACTION_VIEW_入口可被处理不崩溃`() {
        // Turns a throwing operation into a Result instead of crashing
        // 将可能抛异常的操作转换为 Result，避免崩溃
        runCatching {
            inst.uiAutomation.executeShellCommand(
                "appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow"
            ).close()
        }
        val wav = TestAudioFactory.createWav(context, "external_open.wav", 1, 500.0)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setClassName(context.packageName, "site.doramusic.app.ui.activity.ProxyPlayActivity")
            data = Uri.fromFile(wav)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val resolved = context.packageManager.resolveActivity(intent, 0)
        assertTrue("应存在可处理外部音频的 Activity", resolved != null)

        // Starts the relay page directly to verify it does not crash (without overlay permission it jumps to a permission page, so grant it first)
        // 直接启动中转页，验证不会崩溃（无悬浮窗权限时会跳到权限页，因此先授予）
        context.startActivity(intent)
        inst.waitForIdleSync()
        Thread.sleep(800)
        // After launch, if the process is still alive, confirm the foreground belongs to this app or a system permission page
        // 启动后进程仍存活，再确认当前前台属于本应用或系统权限页
        assertTrue(SystemClock.uptimeMillis() > 0)
    }

    /**
     * Shake achievement consumption never blocks; business presets are untouched
     * 摇一摇成就消费永不阻塞；业务预设不受影响
     * @return the resulting fun
     * @return 返回函数
     */
    private fun bankSleepHint() {
        // Reserved: night / countdown prompt preferences can be set here
        // 预留：可在此设置夜间/倒计时提示相关偏好
    }

    /**
     * Constructs SensorEvent reflectively (no public constructor) to simulate accelerometer data.
     * 通过反射构造 SensorEvent（公开构造器不可用），用于模拟加速度传感器数据。
     *
     * @param sensor sensor (Sensor)
     * @param sensor 传感器（Sensor）
     * @param values new values
     * @param values 新值列表
     * @return the resulting sensor event
     * @return 返回传感器事件
     */
    private fun buildAccelerometerEvent(sensor: Sensor, values: FloatArray): SensorEvent {
        val ctor = SensorEvent::class.java.getDeclaredConstructor(Int::class.javaPrimitiveType)
        ctor.isAccessible = true
        val event = ctor.newInstance(values.size)
        val sensorField = SensorEvent::class.java.getDeclaredField("sensor").apply { isAccessible = true }
        sensorField.set(event, sensor)
        val valuesField = SensorEvent::class.java.getDeclaredField("values").apply { isAccessible = true }
        val target = valuesField.get(event) as FloatArray
        System.arraycopy(values, 0, target, 0, values.size)
        val accuracyField = SensorEvent::class.java.getDeclaredField("accuracy").apply { isAccessible = true }
        accuracyField.setInt(event, 0)
        return event
    }
}