/**
 * File: TestAudioFactory.kt
 * 文件：TestAudioFactory.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Audio factory for instrumented tests: requests media permissions, generates sine-wave WAV files of a given duration and builds Music entities plus stable keys on fixed rules for playback and performance tests.
 * 职责：插桩测试用音频工厂：申请媒体权限、生成指定时长的正弦波 WAV 文件、按固定规则构造 Music 实体与标识键，为播放/性能测试提供稳定素材。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.content.Context
import android.util.Log

import androidx.test.platform.app.InstrumentationRegistry

import site.doramusic.app.db.Music

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Locale

/**
 * Test audio factory: grants permissions, generates playable WAV test files and builds [Music] records.
 * 测试音频工厂：负责权限授予、生成可播放的 WAV 测试文件、构造 [Music] 记录。
 *
 * androidTest only, never shipped. Generates a PCM sine-wave WAV that MediaPlayer parses normally,
 * 仅用于 androidTest，不进入生产代码。生成的是 PCM 正弦波 WAV，MediaPlayer 可正常解析，
 * Duration about [DURATION_MS], giving seekTo/position cases enough room.
 * 时长约 [DURATION_MS]，便于 seekTo/position 等用例有足够区间。
 *
 * Audio factory for instrumented tests: requests media permissions, generates sine-wave WAV files of a given duration and builds Music entities plus stable keys on fixed rules for playback and performance tests.
 * 插桩测试用音频工厂：申请媒体权限、生成指定时长的正弦波 WAV 文件、按固定规则构造 Music 实体与标识键，为播放/性能测试提供稳定素材。
 * Main members: TAG, DURATION_MS, SAMPLE_RATE, BYTES_PER_SAMPLE, grantMediaPermissions, instrumentation, packageName, perms.
 * 主要成员：TAG、DURATION_MS、SAMPLE_RATE、BYTES_PER_SAMPLE、grantMediaPermissions、instrumentation、packageName、perms。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running; Logs the outcome or shows a user-facing hint.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行；记录日志或向用户展示提示。
 */
object TestAudioFactory {

    /**
     * tag: used by w; immutable constant; initialized to "TestAudioFactory".
     * 标签：被 w 使用；不可变常量；初始值为 "TestAudioFactory"。
     */
    private const val TAG = "TestAudioFactory"

    /** Duration of the generated test audio (ms). Long enough to have a measurable position after seekTo(50%). */
    /** 生成的测试音频时长（毫秒）。足够长以保证 seekTo(50%) 后有可测量的位置。 */
    private const val DURATION_MS = 2000

    /**
     * sample rate: immutable constant; initialized to 44100.
     * sample rate：不可变常量；初始值为 44100。
     */
    private const val SAMPLE_RATE = 44100

    /** 16-bit PCM = 2 bytes per sample */
    /** 16bit PCM = 2 字节/采样点 */
    private const val BYTES_PER_SAMPLE = 2

    // ---------------- permissions ----------------
    // ---------------- 权限 ----------------

    /**
     * Handles grant media permissions.
     * 处理grant 媒体 permissions。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     */
    fun grantMediaPermissions() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val packageName = instrumentation.targetContext.packageName
        val perms = mutableListOf(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_AUDIO",
            "android.permission.WAKE_LOCK"
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            perms += "android.permission.READ_MEDIA_AUDIO"
        }
        val uiAutomation = instrumentation.uiAutomation
        perms.distinct().forEach { perm ->
            try {
                uiAutomation.grantRuntimePermission(packageName, perm)
            } catch (t: Throwable) {
                Log.w(TAG, "grant $perm failed: ${t.message}")
            }
        }
    }

    // ---------------- audio files ----------------
    // ---------------- 音频文件 ----------------

    /**
     * Creates WAV.
     * 创建wav。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param name display name
     * @param name 显示名称
     * @param channels channels collection
     * @param channels channels集合
     * @param freq freq (Double)
     * @param freq 频率（Double）
     * @return the resulting file
     * @return 返回文件
     */
    fun createWav(context: Context, name: String, channels: Int, freq: Double): File {
        val dir = File(context.cacheDir, "test_audio").apply { mkdirs() }
        val file = File(dir, name)
        writeSineWav(file, freq, if (channels == 1) 1 else 2, SAMPLE_RATE, DURATION_MS)
        return file
    }

    /**
     * Builds a [Music]. Fields map one-to-one to the music_v2 table, filling only what playback/de-duplication needs:
     * 构造 [Music]。字段与 music_v2 表一一对应，只填播放/去重真正会用到的：
     * songId、data、musicName、artist、albumName、duration、folder。
     * id stays at the default 0 (auto-incremented by the ORM; tests do not persist it and playback is unaffected).
     * id 保持默认 0（由 ORM 自增，测试不落库，不影响播放）。
     *
     * @param file the target file
     * @param file 目标文件
     * @return the resulting music
     * @return 返回歌曲
     */
    fun musicOf(id: Int, file: File): Music {
        return Music().apply {
            songId = id
            data = file.absolutePath
            musicName = file.nameWithoutExtension
            musicNameKey = keyOf(file.nameWithoutExtension)
            artist = "TestArtist"
            artistKey = keyOf("TestArtist")
            albumName = "TestAlbum"
            albumId = -1
            duration = DURATION_MS
            folder = file.parent
            favorite = 0
            lastPlayTime = 0L
        }
    }

    /**
     * Handles key of.
     * 处理键的。
     * @param s parameter of type String
     * @param s 类型为 String 的参数
     * @return the resulting string
     * @return 返回string
     */
    private fun keyOf(s: String): String =
        s.trim().lowercase(Locale.getDefault())

    // ---------------- WAV encoding ----------------
    // ---------------- WAV 编码 ----------------

    /**
     * Writes sine WAV.
     * 写入sine wav。
     * Notes:
     * 说明：
     * - Clamps values to safe bounds.
     * - 对数值做安全边界钳制。
     * @param out out (File)
     * @param out 退出（File）
     * @param freq freq (Double)
     * @param freq 频率（Double）
     * @param channels channels collection
     * @param channels channels集合
     * @param sampleRate sample rate (Int)
     * @param sampleRate sample rate 参数（类型 Int）
     * @param durationMs duration ms collection
     * @param durationMs 时长 ms集合
     * @return the resulting fun
     * @return 返回函数
     */
    private fun writeSineWav(
        out: File,
        freq: Double,
        channels: Int,
        sampleRate: Int,
        durationMs: Int
    ) {
        val totalSamples = (sampleRate.toLong() * durationMs / 1000L).toInt()
        val frameSize = channels * BYTES_PER_SAMPLE
        val dataBytes = totalSamples.toLong() * frameSize
        FileOutputStream(out).use { fos ->
            writeRiffHeader(fos, channels, sampleRate, frameSize, dataBytes)
            val buf = ByteArray(frameSize)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val v = (Math.sin(2.0 * Math.PI * freq * t) * 32767.0)
                    .coerceIn(-32768.0, 32767.0)
                    .toInt()
                    .toShort()
                val low = v.toInt() and 0xFF
                val high = (v.toInt() shr 8) and 0xFF
                for (c in 0 until channels) {
                    buf[c * 2] = low.toByte()
                    buf[c * 2 + 1] = high.toByte()
                }
                fos.write(buf)
            }
        }
        patchSizes(out)
    }

    /**
     * Writes riff header.
     * 写入riff header。
     * @param fos fos (FileOutputStream)
     * @param fos fos 参数（类型 FileOutputStream）
     * @param channels channels collection
     * @param channels channels集合
     * @param sampleRate sample rate (Int)
     * @param sampleRate sample rate 参数（类型 Int）
     * @param frameSize frame size (Int)
     * @param frameSize frame 大小（Int）
     * @param dataBytes data bytes collection
     * @param dataBytes 数据 bytes集合
     * @return the resulting fun
     * @return 返回函数
     */
    private fun writeRiffHeader(
        fos: FileOutputStream,
        channels: Int,
        sampleRate: Int,
        frameSize: Int,
        dataBytes: Long
    ) {
        val byteRate = sampleRate * frameSize
        val w = ByteArray(44)
        fun putAscii(off: Int, s: String) {
            for (i in s.indices) w[off + i] = s[i].code.toByte()
        }
        fun putIntLe(off: Int, v: Long) {
            w[off] = (v and 0xFF).toByte()
            w[off + 1] = ((v shr 8) and 0xFF).toByte()
            w[off + 2] = ((v shr 16) and 0xFF).toByte()
            w[off + 3] = ((v shr 24) and 0xFF).toByte()
        }
        fun putShortLe(off: Int, v: Int) {
            w[off] = (v and 0xFF).toByte()
            w[off + 1] = ((v shr 8) and 0xFF).toByte()
        }
        putAscii(0, "RIFF")
        putIntLe(4, 36 + dataBytes)
        putAscii(8, "WAVE")
        putAscii(12, "fmt ")
        putIntLe(16, 16)
        putShortLe(20, 1)
        putShortLe(22, channels)
        putIntLe(24, sampleRate.toLong())
        putIntLe(28, byteRate.toLong())
        putShortLe(32, frameSize)
        putShortLe(34, 16)
        putAscii(36, "data")
        putIntLe(40, dataBytes)
        fos.write(w)
    }

    /**
     * Writes back the real RIFF(4) and data(40) sizes, avoiding players rejecting a mismatched size.
     * 回写真实的 RIFF(4) 与 data(40) 大小，避免播放器因大小不匹配而拒绝播放。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @param file the target file
     * @param file 目标文件
     * @return the resulting fun
     * @return 返回函数
     */
    private fun patchSizes(file: File) {
        try {
            val total = file.length()
            if (total < 44) return
            val dataBytes = total - 44
            RandomAccessFile(file, "rw").use { raf ->
                fun putIntLe(off: Int, v: Long) {
                    raf.seek(off.toLong())
                    raf.write(byteArrayOf(
                        (v and 0xFF).toByte(),
                        ((v shr 8) and 0xFF).toByte(),
                        ((v shr 16) and 0xFF).toByte(),
                        ((v shr 24) and 0xFF).toByte()
                    ))
                }
                putIntLe(4, 36 + dataBytes)
                putIntLe(40, dataBytes)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "patchSizes failed: ${t.message}")
        }
    }
}
