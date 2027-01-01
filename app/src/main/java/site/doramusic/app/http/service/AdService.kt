/**
 * File: AdService.kt
 * 文件：AdService.kt
 * Package: site.doramusic.app.http.service
 * 包名：site.doramusic.app.http.service
 * Responsibility: Generic ad and operations service: fetches banners, checks the banner display switch and whether quizzes are open, and loads the quiz topic.
 * 职责：通用广告与运营服务接口：拉取横幅列表、判断 Banner 展示开关与竞猜功能是否开放、获取竞猜主题。
 * Role: Network / protocol
 * 角色：网络与协议
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http.service

import dora.http.retrofit.ApiService
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query
import site.doramusic.app.http.ApiResult
import site.doramusic.app.http.DoraBannerAd
import site.doramusic.app.http.DoraConfig

/**
 * Generic ad service.
 * 通用广告服务。
 *
 * Generic ad and operations service: fetches banners, checks the banner display switch and whether quizzes are open, and loads the quiz topic.
 * 通用广告与运营服务接口：拉取横幅列表、判断 Banner 展示开关与竞猜功能是否开放、获取竞猜主题。
 * Main members: CONF_ENABLE_BANNER_AD, CONF_ENABLE_GUESSING, CONF_GUESSING_TOPIC, getBannerAds, isShowBannerAds, isGuessingOpened, getGuessingTopic.
 * 主要成员：CONF_ENABLE_BANNER_AD、CONF_ENABLE_GUESSING、CONF_GUESSING_TOPIC、getBannerAds、isShowBannerAds、isGuessingOpened、getGuessingTopic。
 */
interface AdService : ApiService {

    /**
     * Companion object — Network / protocol.
     * 伴生对象 — 网络与协议。
     * Generic ad and operations service: fetches banners, checks the banner display switch and whether quizzes are open, and loads the quiz topic.
     * 通用广告与运营服务接口：拉取横幅列表、判断 Banner 展示开关与竞猜功能是否开放、获取竞猜主题。
     * Main members: CONF_ENABLE_BANNER_AD, CONF_ENABLE_GUESSING, CONF_GUESSING_TOPIC.
     * 主要成员：CONF_ENABLE_BANNER_AD、CONF_ENABLE_GUESSING、CONF_GUESSING_TOPIC。
     */
    companion object {

        /**
         * conf enable banner ad: immutable constant; initialized to "enable_banner_ad".
         * 配置启用横幅广告：不可变常量；初始值为 "enable_banner_ad"。
         */
        const val CONF_ENABLE_BANNER_AD = "enable_banner_ad"

        /**
         * conf enable quiz: immutable constant; initialized to "enable_guessing".
         * 配置启用竞猜：不可变常量；初始值为 "enable_guessing"。
         */
        const val CONF_ENABLE_GUESSING = "enable_guessing"
        
        /**
         * conf quiz topic: immutable constant; initialized to "guessing_topic".
         * 配置竞猜 topic：不可变常量；初始值为 "guessing_topic"。
         */
        const val CONF_GUESSING_TOPIC = "guessing_topic"
    }

    /**
     * Get the app's banner list.
     * 获取该应用的横幅列表。
     * Example: http://dorachat.com:9696/api/ad/banner/list?productName=doramusic&channel=
     * 示例：http://dorachat.com:9696/api/ad/banner/list?productName=doramusic&channel=
     */
    @GET("ad/banner/list")
    fun getBannerAds(@Query("productName") productName: String,
                     @Query("channel") channel: String = ""): Call<ApiResult<MutableList<DoraBannerAd>>>

    /**
     * Check whether to show the app's banner ad.
     * 检测是否显示该应用的横幅广告。
     * Example: http://dorachat.com:9696/api/config/get?productName=doramusic&configName=enable_banner_ad
     * 示例：http://dorachat.com:9696/api/config/get?productName=doramusic&configName=enable_banner_ad
     */
    @GET("config/get")
    fun shouldShowBannerAds(@Query("productName") productName: String,
                        @Query("configName") configName: String = CONF_ENABLE_BANNER_AD): Call<ApiResult<DoraConfig>>

    /**
     * Whether the quiz event is enabled.
     * 竞猜活动是否开启。
     */
    @GET("config/get")
    fun isGuessingOpened(@Query("productName") productName: String,
                         @Query("configName") configName: String = CONF_ENABLE_GUESSING): Call<ApiResult<DoraConfig>>

    /**
     * Get the quiz topic info.
     * 获取竞猜主题信息。
     */
    @GET("config/get")
    fun getGuessingTopic(@Query("productName") productName: String,
                         @Query("configName") configName: String = CONF_GUESSING_TOPIC): Call<ApiResult<DoraConfig>>
}
