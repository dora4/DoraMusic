/**
 * File: CheckInStage.kt
 * 文件：CheckInStage.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
 * 职责：签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

/**
 * Check-in stage.
 * 签到阶段。
 *
 * [thresholdMin] is the lower bound of cumulative listening T (minutes), [base] is the nominal base notes per day for that stage,
 * [thresholdMin] 为累计听歌 T 的下限（分钟），[base] 为该阶段标称基线音符/日，
 * [kMax] is the random coefficient upper bound: random part = Rand[0, floor(kMax * boosted base)].
 * [kMax] 为随机系数上限：随机部分 = Rand[0, floor(kMax * 加成后基线)]。
 *
 * Note: [base] is only the nominal stage value; the persisted [CheckIn.basePoints] may differ —
 * 注意：[base] 仅为阶段标称值，落库的 [CheckIn.basePoints] 未必等于它——
 * The actual base is computed by [CheckInManager.calcBase] in this order
 * 实际基线由 [CheckInManager.calcBase] 统一计算，顺序为
 * base0 = max(10, min(floor(log10(T+1) * 10), 60)), then multiplied by the streak factor f(s), finally capped at 96.
 * max(10, min(floor(log10(T+1) * 10), 60)) 求 base0，再乘连签系数 f(s)，最后裁到 96。
 * Without the streak bonus (s=1) both agree at every stage threshold.
 * 未开连签加成（s=1）时两者在各档门槛处一致。
 *
 * T is the total cumulative listening minutes, not sliced by calendar day; check-ins may be days apart.
 * T 为累计听歌分钟总数，不按自然日切片，可能隔数天才签到一次。
 *
 * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
 * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
 * Main members: desc, thresholdMin, base, kMax, of, hit.
 * 主要成员：desc、thresholdMin、base、kMax、of、hit。
 */
enum class CheckInStage(
    val desc: String,
    val thresholdMin: Long,
    val base: Int,
    val kMax: Double
) {

    /**
     * First stage 0 min, nominal base 10 (lower bound), k=0 so no random part
     * 第一阶段 0 分钟，名义基数 10（下界），k=0 故无随机部分
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    INITIAL("初识", 0L, 10, 0.0),

    /**
     * Starter: 10 min, base 10
     * 入门：10 分钟，基数 10
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    START("起步", 10L, 10, 0.2),

    /**
     * Regular: 100 min, base 20
     * 常规：100 分钟，基数 20
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    REGULAR("常规", 100L, 20, 0.4),

    /**
     * Immersed: 1000 min, base 30
     * 沉浸：1000 分钟，基数 30
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    IMMERSED("沉浸", 1000L, 30, 0.6),

    /**
     * Senior: 10000 min, base 40
     * 资深：10000 分钟，基数 40
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    SENIOR("资深", 10000L, 40, 0.8),

    /**
     * Core: 100000 min, base 50
     * 核心：100000 分钟，基数 50
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    CORE("核心", 100000L, 50, 0.9),

    /**
     * Hall (top tier): 1000000 min, base 60
     * 殿堂（最高档）：1000000 分钟，基数 60
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     */
    HALL("殿堂", 1000000L, 60, 1.0);

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * Check-in stage config: defines the nominal base notes and streak factor for each stage (starter through hall) by cumulative minute thresholds, with a lookup by minutes.
     * 签到阶段配置：按累计听歌分钟下限定义初识/进阶/…/殿堂各阶段标称基线音符与连签系数，并提供按分钟数匹配阶段的方法。
     * Main members: of, hit.
     * 主要成员：of、hit。
     */
    companion object {
        /**
         * Picks the stage by cumulative listening minutes: the highest stage not above T
         * 按累计收听分钟数选择阶段：取不超过 T 的最高阶段
         * @param listenedMin listened min (Long)
         * @param listenedMin listened 最小（Long）
         * @return the resulting check in stage
         * @return 返回检查 in stage
         */
        fun of(listenedMin: Long): CheckInStage {
            var hit = INITIAL
            for (s in entries) {
                if (listenedMin >= s.thresholdMin) hit = s else break
            }
            return hit
        }
    }
}