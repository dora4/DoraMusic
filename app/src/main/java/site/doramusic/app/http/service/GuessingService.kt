/**
 * File: GuessingService.kt
 * 文件：GuessingService.kt
 * Package: site.doramusic.app.http.service
 * 包名：site.doramusic.app.http.service
 * Responsibility: Quiz business service: guest token init and check, nickname setup, user profile, topic list, betting, reward list, claiming and leaderboards.
 * 职责：竞猜业务服务接口：游客令牌初始化与检查、昵称设置、用户资料、题目列表、下注、奖励列表、领取与排行榜。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http.service

import dora.http.retrofit.ApiService
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import site.doramusic.app.http.ApiResult
import site.doramusic.app.http.DoraGuessingInfoWithItems
import site.doramusic.app.http.DoraGuessingRank
import site.doramusic.app.http.DoraGuessingReward
import site.doramusic.app.http.DoraGuessingUser
import site.doramusic.app.http.GuestSession

/**
 * GuessingService — Network / protocol.
 * GuessingService — 网络与协议。
 * Quiz business service: guest token init and check, nickname setup, user profile, topic list, betting, reward list, claiming and leaderboards.
 * 竞猜业务服务接口：游客令牌初始化与检查、昵称设置、用户资料、题目列表、下注、奖励列表、领取与排行榜。
 * Main members: SERVER_URL, initGuest, checkGuestToken, setNickname, getProfile, getList, bet, getRewardList.
 * 主要成员：SERVER_URL、initGuest、checkGuestToken、setNickname、getProfile、getList、bet、getRewardList。
 */
interface GuessingService : ApiService {

    /**
     * Companion object — Network / protocol.
     * 伴生对象 — 网络与协议。
     * Quiz business service: guest token init and check, nickname setup, user profile, topic list, betting, reward list, claiming and leaderboards.
     * 竞猜业务服务接口：游客令牌初始化与检查、昵称设置、用户资料、题目列表、下注、奖励列表、领取与排行榜。
     * Main members: SERVER_URL.
     * 主要成员：SERVER_URL。
     */
    companion object {

        /**
         * The DoraMusic server on the Shenqing port.
         * 深情端口的朵拉音乐服务器。
         */
        const val SERVER_URL = "http://dorachat.com:3000"
    }

    /**
     * Generate the guest token.
     * 生成游客令牌。
     */
    @GET("guest/init")
    fun initializeGuestSession(): Call<ApiResult<GuestSession>>

    /**
     * Check the guest token.
     * 检测游客令牌。
     */
    @GET("guest/checkToken")
    fun checkGuestSessionToken(@Query("token") token: String): Call<ApiResult<Boolean>>

    /**
     * Set the nickname.
     * 设置昵称。
     */
    @POST("guessing/setNickname")
    fun setNickname(@Body body: RequestBody): Call<ApiResult<Boolean>>

    /**
     * Get quiz user info.
     * 获取竞猜用户信息。
     */
    @POST("guessing/profile")
    fun getProfile(@Body body: RequestBody): Call<ApiResult<DoraGuessingUser>>

    /**
     * Get the quiz list.
     * 获取竞猜列表。
     */
    @POST("guessing/list")
    fun getList(@Body body: RequestBody): Call<ApiResult<MutableList<DoraGuessingInfoWithItems>>>

    /**
     * Bet.
     * 投注。
     */
    @POST("guessing/bet")
    fun bet(@Body body: RequestBody): Call<ApiResult<Boolean>>

    /**
     * My quizzes, the list of settled quiz reward results.
     * 我的竞猜，结算后的竞猜奖励结果列表。
     */
    @POST("guessing/reward")
    fun getRewardList(@Body body: RequestBody): Call<ApiResult<MutableList<DoraGuessingReward>>>

    /**
     * Claim points.
     * 领取积分。
     */
    @POST("guessing/claim")
    fun claim(@Body body: RequestBody): Call<ApiResult<Long>>

    /**
     * Quiz leaderboards. 0 - win rate, 1 - profit/loss, 2 - bets.
     * 竞猜排行榜。0 - 胜率榜，1 - 盈亏榜，2 - 投注榜。
     */
    @GET("guessing/rank")
    fun getRank(@Query("type") type: Int): Call<ApiResult<MutableList<DoraGuessingRank>>>
}
