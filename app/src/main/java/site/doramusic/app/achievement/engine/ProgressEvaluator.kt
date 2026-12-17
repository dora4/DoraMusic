package site.doramusic.app.achievement.engine

import site.doramusic.app.achievement.AchievementDef

/**
 * 评估上下文：条目定义 + 事件原始 payload。
 *
 * payload 的类型由各个评估器自己约定：
 * - 图鉴单本：`Int` galleryId
 * - 探索：`String` source
 * - 其余：忽略
 */
class EvalContext(val def: AchievementDef, val payload: Any? = null)

/**
 * 进度评估器：把「某个 source 的当前值」算出来。
 *
 * `eval` 用 suspend 是为了将来接 Room / 网络统计时不改签名；当前实现都是内存/SP 读，不会真的挂起。
 * 返回值由引擎截断到 `0..target`，评估器不用自己管越界。
 */
interface ProgressEvaluator {

    /** 越大越优先；兜底评估器用 [Int.MIN_VALUE]。默认 0，普通评估器一般给 10 */
    val priority: Int get() = 0

    fun supports(source: String): Boolean

    suspend fun eval(ctx: EvalContext): Int
}
