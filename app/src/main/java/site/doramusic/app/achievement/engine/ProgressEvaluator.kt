/**
 * File: ProgressEvaluator.kt
 * 文件：ProgressEvaluator.kt
 * Package: site.doramusic.app.achievement.engine
 * 包名：site.doramusic.app.achievement.engine
 * Responsibility: Defines EvalContext (achievement definition + raw event payload) and the ProgressEvaluator interface, where supports() decides applicability and suspend eval() computes the value, leaving room for async storage later.
 * 职责：定义评估上下文 EvalContext（成就定义 + 事件原始 payload）与进度评估器接口 ProgressEvaluator， supports 决定适用性，suspend eval 计算当前值以便未来接入异步存储。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.achievement.engine

import site.doramusic.app.achievement.AchievementDef

/**
 * Evaluation context: entry definition + the event's raw payload.
 * 评估上下文：条目定义 + 事件原始 payload。
 *
 * The payload type is defined by each evaluator:
 * payload 的类型由各个评估器自己约定：
 * - Single gallery book: `Int` galleryId
 * - 图鉴单本：`Int` galleryId
 * - Exploration: `String` source
 * - 探索：`String` source
 * - otherwise: ignore
 * - 其余：忽略
 *
 * Defines EvalContext (achievement definition + raw event payload) and the ProgressEvaluator interface, where supports() decides applicability and suspend eval() computes the value, leaving room for async storage later.
 * 定义评估上下文 EvalContext（成就定义 + 事件原始 payload）与进度评估器接口 ProgressEvaluator， supports 决定适用性，suspend eval 计算当前值以便未来接入异步存储。
 * Main members: def, payload.
 * 主要成员：def、payload。
 */
class EvalContext(val def: AchievementDef, val payload: Any? = null)

/**
 * Progress evaluator: computes the current value of a given source.
 * 进度评估器：把「某个 source 的当前值」算出来。
 *
 * `eval` is suspend so that Room or network statistics can be added later without changing the signature; the current implementation reads memory/SP and never really suspends.
 * `eval` 用 suspend 是为了将来接 Room / 网络统计时不改签名；当前实现都是内存/SP 读，不会真的挂起。
 * The engine clamps the return value to `0..target`; evaluators need not handle overflow.
 * 返回值由引擎截断到 `0..target`，评估器不用自己管越界。
 *
 * Defines EvalContext (achievement definition + raw event payload) and the ProgressEvaluator interface, where supports() decides applicability and suspend eval() computes the value, leaving room for async storage later.
 * 定义评估上下文 EvalContext（成就定义 + 事件原始 payload）与进度评估器接口 ProgressEvaluator， supports 决定适用性，suspend eval 计算当前值以便未来接入异步存储。
 * Main members: priority, supports, eval.
 * 主要成员：priority、supports、eval。
 */
interface ProgressEvaluator {

    /** Higher wins; the fallback evaluator uses [Int.MIN_VALUE]. Defaults to 0, regular evaluators usually use 10 */
    /** 越大越优先；兜底评估器用 [Int.MIN_VALUE]。默认 0，普通评估器一般给 10 */
    val priority: Int get() = 0

    /**
     * Handles supports.
     * 处理supports。
     * @param source origin of the event or data
     * @param source 事件或数据的来源
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    fun supports(source: String): Boolean

    /**
     * Handles eval.
     * 处理eval。
     * @param ctx ctx (EvalContext)
     * @param ctx ctx 参数（类型 EvalContext）
     * @return the resulting int
     * @return 返回int
     */
    suspend fun eval(ctx: EvalContext): Int
}
