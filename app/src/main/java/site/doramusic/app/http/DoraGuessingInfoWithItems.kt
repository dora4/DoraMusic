/**
 * File: DoraGuessingInfoWithItems.kt
 * 文件：DoraGuessingInfoWithItems.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Composite model of a quiz topic and its candidate options, describing one round's theme, options and state.
 * 职责：竞猜题目及候选项的组合模型，描述一期竞猜的主题、选项与状态。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * DoraGuessingInfoWithItems — Data model.
 * DoraGuessingInfoWithItems — 数据模型。
 * Composite model of a quiz topic and its candidate options, describing one round's theme, options and state.
 * 竞猜题目及候选项的组合模型，描述一期竞猜的主题、选项与状态。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: id, title, closeTime, status, remainSeconds, isBet, isHit, items.
 * 主要成员：id、title、closeTime、status、remainSeconds、isBet、isHit、items。
 */
data class DoraGuessingInfoWithItems(

    @SerializedName("id")
    val id: Long,

    @SerializedName("title")
    val title: String,

    /**
     * Betting close time (epoch seconds).
     * 封盘时间（秒级时间戳）。
     */
    @SerializedName("closeTime")
    val closeTime: Long,

    /**
     * Quiz state.
     * 竞猜状态。
     * 0 betting in progress
     * 0 投注中
     * 1 closed for betting
     * 1 已封盘
     * 2 finished
     * 2 已结束
     * 3 cancelled
     * 3 已取消
     */
    @SerializedName("status")
    val status: Int,

    /**
     * Remaining seconds.
     * 剩余秒数。
     */
    @SerializedName("remainSeconds")
    val remainSeconds: Long,

    /**
     * Whether the current user has bet.
     * 当前用户是否投注。
     */
    @SerializedName("isBet")
    val isBet: Boolean = false,

    /**
     * Whether the current user guessed correctly.
     * 当前用户是否猜中。
     */
    @SerializedName("isHit")
    val isHit: Boolean = false,

    /**
     * Quiz options.
     * 竞猜选项。
     */
    @SerializedName("items")
    val items: List<DoraGuessingItem>
)
