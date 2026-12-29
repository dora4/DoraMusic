/**
 * File: DoraGuessingItem.kt
 * 文件：DoraGuessingItem.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Quiz option model with option id, label, odds and betting-related fields.
 * 职责：竞猜候选项模型，包含选项标识、文案、赔率与投注相关字段。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * DoraGuessingItem — Data model.
 * DoraGuessingItem — 数据模型。
 * Quiz option model with option id, label, odds and betting-related fields.
 * 竞猜候选项模型，包含选项标识、文案、赔率与投注相关字段。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: id, guessingId, itemDesc, totalScore, odds, isWin.
 * 主要成员：id、guessingId、itemDesc、totalScore、odds、isWin。
 */
data class DoraGuessingItem(

    @SerializedName("id")
    val id: Long,

    /**
     * Owning quiz ID.
     * 归属竞猜ID。
     */
    @SerializedName("guessingId")
    val guessingId: Long,

    /**
     * Option name.
     * 选项名称。
     */
    @SerializedName("itemDesc")
    val itemDesc: String,

    /**
     * Current total points bet.
     * 当前投注总积分。
     */
    @SerializedName("totalScore")
    val totalScore: Long,

    /**
     * Odds.
     * 赔率。
     */
    @SerializedName("odds")
    val odds: Double? = null,

    /**
     * Whether it is the correct answer.
     * 是否正确答案。
     */
    @SerializedName("isWin")
    val isWin: Boolean? = null
)
