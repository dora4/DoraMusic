/**
 * File: ShakeDetector.kt
 * 文件：ShakeDetector.kt
 * Package: site.doramusic.app.shake
 * 包名：site.doramusic.app.shake
 * Responsibility: Accelerometer shake-to-skip detector: detects shakes by acceleration threshold and debounce window, reports through OnShakeListener and manages sensor registration.
 * 职责：摇一摇切歌加速度传感器探测器：按加速度阈值与时间窗防抖识别甩动，通过 OnShakeListener 回调并管理传感器注册/注销。
 * Role: System integration
 * 角色：系统交互
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.shake

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.util.PrefsManager
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Accelerometer detector for shake-to-skip.
 * 摇一摇切歌的加速度传感器探测器。
 *
 * Accelerometer shake-to-skip detector: detects shakes by acceleration threshold and debounce window, reports through OnShakeListener and manages sensor registration.
 * 摇一摇切歌加速度传感器探测器：按加速度阈值与时间窗防抖识别甩动，通过 OnShakeListener 回调并管理传感器注册/注销。
 * Main members: context, sensorManager, onShakeListener, prefsManager, lowX, lowY, lowZ, isShaking.
 * 主要成员：context、sensorManager、onShakeListener、prefsManager、lowX、lowY、lowZ、isShaking。
 * Key behavior: Guards shared state for multi-threaded access; Reads or writes persisted preferences.
 * 关键行为：保护多线程访问下的共享状态；读写本地持久化偏好设置。
 */
class ShakeDetector(val context: Context) : SensorEventListener {

    /**
     * sensor manager: used by getSystemService, registerListener, getDefaultSensor, unregisterListener; type SensorManager by lazy.
     * 传感器管理器：被 getSystemService、registerListener、getDefaultSensor、unregisterListener 使用；类型为 SensorManager by lazy。
     */
    // Get the sensor manager service
    // 获取传感器管理服务
    private val sensorManager: SensorManager by lazy { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }

    /**
     * on shake listener: used by onShake; initialized to null; type OnShakeListener?.
     * on 摇一摇监听器：被 onShake 使用；初始值为 null；类型为 OnShakeListener?。
     */
    private var onShakeListener: OnShakeListener? = null

    /**
     * preferences manager: used by get, getShakeChangeMusic; type PrefsManager by lazy.
     * 偏好设置管理器：被 get、getShakeChangeMusic 使用；类型为 PrefsManager by lazy。
     */
    private val prefsManager: PrefsManager by lazy { PrefsManager(context) }

    /**
     * low x: initialized to 0f; type Float.
     * low x：初始值为 0f；类型为 Float。
     */
    private var lowX: Float = 0f

    /**
     * low y: initialized to 0f; type Float.
     * low y：初始值为 0f；类型为 Float。
     */
    private var lowY: Float = 0f

    /**
     * low z: initialized to 0f; type Float.
     * low z：初始值为 0f；类型为 Float。
     */
    private var lowZ: Float = 0f

    /**
     * is shaking: used by set, get, getShakeChangeMusic, compareAndSet; initialized to AtomicBoolean(false); type AtomicBoolean.
     * 判断 shaking：被 set、get、getShakeChangeMusic、compareAndSet 使用；初始值为 AtomicBoolean(false)；类型为 AtomicBoolean。
     */
    private val isShaking: AtomicBoolean = AtomicBoolean(false)

    /**
     * shake handler: used by removeCallbacks, postDelayed; type Handler by lazy.
     * 摇一摇处理器：被 removeCallbacks、postDelayed 使用；类型为 Handler by lazy。
     */
    private val shakeHandler: Handler by lazy { Handler() }

    /**
     * Companion object — System integration.
     * 伴生对象 — 系统交互。
     * Accelerometer shake-to-skip detector: detects shakes by acceleration threshold and debounce window, reports through OnShakeListener and manages sensor registration.
     * 摇一摇切歌加速度传感器探测器：按加速度阈值与时间窗防抖识别甩动，通过 OnShakeListener 回调并管理传感器注册/注销。
     * Main members: FILTERING_VALUE.
     * 主要成员：FILTERING_VALUE。
     */
    companion object {
        
        /**
         * filtering value: immutable constant; initialized to 0.1f.
         * filtering 值：不可变常量；初始值为 0.1f。
         */
        private const val FILTERING_VALUE = 0.1f
    }

    /**
     * reset shake runnable: used by removeCallbacks, postDelayed; initialized to Runnable.
     * 重置摇一摇 runnable：被 removeCallbacks、postDelayed 使用；初始值为 Runnable。
     */
    private val resetShakeRunnable = Runnable {
        isShaking.set(false)
    }

    /**
     * Callback for sensor changed.
     * 传感器变化的回调。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param event event (SensorEvent)
     * @param event 事件（SensorEvent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSensorChanged(event: SensorEvent) {
        if (!isShaking.get() && prefsManager.getShakeToChangeMusic()
            && event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            shakeHandler.removeCallbacks(resetShakeRunnable)
            val x = event.values[SensorManager.DATA_X]
            val y = event.values[SensorManager.DATA_Y]
            val z = event.values[SensorManager.DATA_Z]
            lowX = x * FILTERING_VALUE + lowX * (1.0f - FILTERING_VALUE)
            lowY = y * FILTERING_VALUE + lowY * (1.0f - FILTERING_VALUE)
            lowZ = z * FILTERING_VALUE + lowZ * (1.0f - FILTERING_VALUE)
            val highX = x - lowX
            val highY = y - lowY
            val highZ = z - lowZ
            if (highX >= 10 || highY >= 10 || highZ >= 10) {
                if (isShaking.compareAndSet(false, true)) {
                    onShakeListener?.onShake()
                    AchHelper.onShake(context)
                    shakeHandler.postDelayed(resetShakeRunnable, 2000)
                }
            }
        }
    }

    /**
     * Callback for accuracy changed.
     * accuracy 变化的回调。
     * @param sensor sensor (Sensor)
     * @param sensor 传感器（Sensor）
     * @param accuracy accuracy (Int)
     * @param accuracy accuracy 参数（类型 Int）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        // Sensor accuracy changed
        // 传感器精度改变
    }

    /**
     * Start shake detection -- register the listener.
     * 启动摇晃检测--注册监听器。
     */
    fun start() {
        sensorManager.registerListener(
            this,
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }

    /**
     * Stop shake detection -- unregister the listener.
     * 停止摇晃检测--取消监听器。
     */
    fun stop() {
        // Remove pending debounce callbacks and unregister so the detector is fully idle after stop
        // 移除待执行的防抖回调并注销监听，确保 stop 后探测器完全静止
        shakeHandler.removeCallbacks(resetShakeRunnable)
        shakeHandler.removeCallbacksAndMessages(null)
        sensorManager.unregisterListener(this)
    }

    /**
     * Receive a notification when a shake event occurs.
     * 当摇晃事件发生时，接收通知。
     *
     * Accelerometer shake-to-skip detector: detects shakes by acceleration threshold and debounce window, reports through OnShakeListener and manages sensor registration.
     * 摇一摇切歌加速度传感器探测器：按加速度阈值与时间窗防抖识别甩动，通过 OnShakeListener 回调并管理传感器注册/注销。
     * Main members: onShake.
     * 主要成员：onShake。
     */
    interface OnShakeListener {
        /**
         * 当手机晃动时被调用。
         */
        fun onShake()
    }

    /**
     * Sets or clears the shake listener.
     * 设置或清除摇一摇监听器。
     * Pass null when the owner is destroyed to avoid holding a stale reference.
     * 宿主销毁时传入 null，避免继续持有过期引用。
     * @param l listener instance, null clears it
     * @param l 监听器实例，传 null 表示清除
     */
    fun setDeviceShakeListener(l: OnShakeListener?) {
        this.onShakeListener = l
    }
}