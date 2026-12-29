/**
 * File: DoraGuessingReward.kt
 * 文件：DoraGuessingReward.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Quiz reward entry model describing the claimable reward, amount and claim state.
 * 职责：竞猜奖励条目模型，描述可领取奖励、数量与领取状态。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * DoraGuessingReward — Data model.
 * DoraGuessingReward — 数据模型。
 * Quiz reward entry model describing the claimable reward, amount and claim state.
 * 竞猜奖励条目模型，描述可领取奖励、数量与领取状态。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: guessingId, title, totalScore, totalRewardScore, winBonusScore, opened, win, claimed.
 * 主要成员：guessingId、title、totalScore、totalRewardScore、winBonusScore、opened、win、claimed。
 */
data class DoraGuessingReward(

    /**
     * Quiz ID.
     * 竞猜ID。
     */
    @SerializedName("guessingId")
    val guessingId: Long,

    /**
     * Quiz title.
     * 竞猜标题。
     */
    @SerializedName("title")
    val title: String,

    /**
     * Total bet points.
     * 总投注积分。
     */
    @SerializedName("totalScore")
    val totalScore: Long,

    /**
     * Total reward points.
     * 总奖励积分。
     */
    @SerializedName("totalRewardScore")
    val totalRewardScore: Long,

    /**
     * Bonus points for a correct guess (not counted in the leaderboard).
     * 猜对额外赠送积分（不计入排行榜）。
     */
    @SerializedName("winBonusScore")
    val winBonusScore: Long,

    /**
     * Whether the draw has been made.
     * 是否已开奖。
     */
    @SerializedName("opened")
    val opened: Boolean,

    /**
     * Whether it won.
     * 是否中奖。
     */
    @SerializedName("win")
    val win: Boolean,

    /**
     * Whether it has been claimed.
     * 是否已领取。
     */
    @SerializedName("claimed")
    var claimed: Boolean,

    /**
     * Odds.
     * 赔率。
     */
    @SerializedName("odds")
    val odds: Double
)
