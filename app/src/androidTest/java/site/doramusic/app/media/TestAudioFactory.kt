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
 * 测试音频工厂：负责权限授予、生成可播放的 WAV 测试文件、构造 [Music] 记录。
 *
 * 仅用于 androidTest，不进入生产代码。生成的是 PCM 正弦波 WAV，MediaPlayer 可正常解析，
 * 时长约 [DURATION_MS]，便于 seekTo/position 等用例有足够区间。
 */
object TestAudioFactory {

    private const val TAG = "TestAudioFactory"

    /** 生成的测试音频时长（毫秒）。足够长以保证 seekTo(50%) 后有可测量的位置。 */
    private const val DURATION_MS = 2000

    private const val SAMPLE_RATE = 44100

    /** 16bit PCM = 2 字节/采样点 */
    private const val BYTES_PER_SAMPLE = 2

    // ---------------- 权限 ----------------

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

    // ---------------- 音频文件 ----------------

    fun createWav(context: Context, name: String, channels: Int, freq: Double): File {
        val dir = File(context.cacheDir, "test_audio").apply { mkdirs() }
        val file = File(dir, name)
        writeSineWav(file, freq, if (channels == 1) 1 else 2, SAMPLE_RATE, DURATION_MS)
        return file
    }

    /**
     * 构造 [Music]。字段与 music_v2 表一一对应，只填播放/去重真正会用到的：
     * songId、data、musicName、artist、albumName、duration、folder。
     * id 保持默认 0（由 ORM 自增，测试不落库，不影响播放）。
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

    private fun keyOf(s: String): String =
        s.trim().lowercase(Locale.getDefault())

    // ---------------- WAV 编码 ----------------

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

    /** 以真实文件大小回写 RIFF(4) 与 data(40) 尺寸，避免播放器因尺寸不符拒解。 */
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
