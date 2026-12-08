package site.doramusic.app.score

/**
 * 签到阶段。
 *
 * [thresholdMin] 为累计听歌 T 的下限（分钟），[base] 为该阶段标称基线音符/日，
 * [kMax] 为随机系数上限：随机部分 = Rand[0, floor(kMax * 加成后基线)]。
 *
 * 注意：[base] 仅为阶段标称值，落库的 [CheckIn.basePoints] 未必等于它——
 * 实际基线由 [CheckInManager.calcBase] 统一计算，顺序为
 * max(10, min(floor(log10(T+1) * 10), 60)) 求 base0，再乘连签系数 f(s)，最后裁到 96。
 * 未开连签加成（s=1）时两者在各档门槛处一致。
 *
 * T 为累计听歌分钟总数，不按自然日切片，可能隔数天才签到一次。
 */
enum class CheckInStage(
    val desc: String,
    val thresholdMin: Long,
    val base: Int,
    val kMax: Double
) {
    /** 初识 0min，标称基线 10（下限兜底），k=0 无随机部分 */
    INITIAL("初识", 0L, 10, 0.0),

    /** 起步 10min，基线 10 */
    START("起步", 10L, 10, 0.2),

    /** 常规 100min，基线 20 */
    REGULAR("常规", 100L, 20, 0.4),

    /** 沉浸 1000min，基线 30 */
    IMMERSED("沉浸", 1000L, 30, 0.6),

    /** 资深 10000min，基线 40 */
    SENIOR("资深", 10000L, 40, 0.8),

    /** 核心 100000min，基线 50 */
    CORE("核心", 100000L, 50, 0.9),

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