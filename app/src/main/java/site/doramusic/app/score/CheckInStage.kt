package site.doramusic.app.score

/**
 * 签到阶段。
 *
 * [thresholdMin] 为累计听歌 T 的下限（分钟），[base] 为该阶段基线音符/日，
 * [kMax] 为随机系数上限：随机部分 = Rand(0, kMax * base)。
 */
enum class CheckInStage(
    val desc: String,
    val thresholdMin: Long,
    val base: Int,
    val kMax: Double
) {
    /** 初识 0min，基线 1，无随机 */
    INITIAL("初识", 0L, 1, 0.0),

    /** 起步 10min，基线 10 */
    START("起步", 10L, 10, 0.347130895052742),

    /** 常听 100min，基线 20 */
    REGULAR("常听", 100L, 20, 0.668107124594214),

    /** 沉浸 1000min，基线 30，随机系数到顶 */
    IMMERSED("沉浸", 1000L, 30, 1.0),

    /** 资深 10000min，基线 40 */
    SENIOR("资深", 10000L, 40, 1.0),

    /** 核心 100000min，基线 50 */
    CORE("核心", 100000L, 50, 1.0),

    /** 殿堂（封顶）1000000min，基线 60 */
    HALL("殿堂", 1000000L, 60, 1.0);

    companion object {
        /** 按累计听歌分钟取阶段，取到不大于 T 的最高一档 */
        fun of(listenedMin: Long): CheckInStage {
            var hit = INITIAL
            for (s in entries) {
                if (listenedMin >= s.thresholdMin) hit = s else break
            }
            return hit
        }
    }
}
