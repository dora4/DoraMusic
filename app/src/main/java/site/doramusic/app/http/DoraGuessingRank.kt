/**
 * File: DoraGuessingRank.kt
 * 文件：DoraGuessingRank.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Quiz leaderboard row model with user id, nickname and profit or win counts.
 * 职责：竞猜排行榜条目模型，包含用户标识、昵称、收益或胜场等排行数据。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import com.google.gson.annotations.SerializedName

/**
 * DoraGuessingRank — Data model.
 * DoraGuessingRank — 数据模型。
 * Quiz leaderboard row model with user id, nickname and profit or win counts.
 * 竞猜排行榜条目模型，包含用户标识、昵称、收益或胜场等排行数据。
 * Annotations: @SerializedName.
 * 注解：@SerializedName。
 * Main members: userId, nickname, winRate, profit, totalBet.
 * 主要成员：userId、nickname、winRate、profit、totalBet。
 */
data class DoraGuessingRank(

    /**
     * User ID.
     * 用户ID。
     */
    @SerializedName("userId")
    val userId: String,

    /**
     * Nickname.
     * 昵称。
     */
    @SerializedName("nickname")
    val nickname: String? = null,

    /**
     * Win rate.
     * 胜率。
     */
    @SerializedName("winRate")
    val winRate: Double,

    /**
     * Profit/loss points.
     * 盈亏积分。
     */
    @SerializedName("profit")
    val profit: Int,

    /**
     * Bet points.
     * 投注积分。
     */
    @SerializedName("totalBet")
    val totalBet: Int
)
