/**
 * File: TrackAnalysis.kt
 * 文件：TrackAnalysis.kt
 * Package: site.doramusic.app.track
 * 包名：site.doramusic.app.track
 * Responsibility: Analytics reporting helper: async entry points with and without parameters that build events and hand them to TrackService.
 * 职责：埋点上报工具：提供带/不带参数的异步上报入口，统一构造事件并交给 TrackService。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.track

import android.os.Build
import dora.http.DoraHttp.rxResult
import dora.http.retrofit.RetrofitManager
import dora.util.ApkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.http.SecureRequestBuilder

/**
 * TrackAnalysis — Core logic / engine.
 * TrackAnalysis — 核心逻辑 / 引擎。
 * Analytics reporting helper: async entry points with and without parameters that build events and hand them to TrackService.
 * 埋点上报工具：提供带/不带参数的异步上报入口，统一构造事件并交给 TrackService。
 * Main members: report, brand, model, os, osVersion, appVersion, req, body.
 * 主要成员：report、brand、model、os、osVersion、appVersion、req、body。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Starts asynchronous coroutine work.
 * 关键行为：通过协程/调度器执行，避免占用主线程；启动协程异步任务。
 */
object TrackAnalysis {

    /**
     * Reports the target.
     * 上报目标。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @param scope scope (CoroutineScope)
     * @param scope 作用域（CoroutineScope）
     * @param eventName event name (String)
     * @param eventName 事件名称（String）
     */
    fun report(scope: CoroutineScope, eventName: String) {
        report(scope, eventName, null)
    }

    /**
     * Reports the target.
     * 上报目标。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * @param scope scope (CoroutineScope)
     * @param scope 作用域（CoroutineScope）
     * @param eventName event name (String)
     * @param eventName 事件名称（String）
     * @param extraData extra data (Map<String, Any?>?)
     * @param extraData extra 数据（Map<String, Any?>?）
     */
    fun report(scope: CoroutineScope, eventName: String, extraData: Map<String, Any?>? = null) {
        val brand = Build.BRAND ?: ""
        val model = Build.MODEL ?: ""
        val os = "Android"
        val osVersion = Build.VERSION.RELEASE ?: ""
        val appVersion = ApkUtils.getVersionName()
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        scope.launch {
            val req = ReqTrackEvent(
                AppConfig.PRODUCT_NAME, "$brand-$model-$os-$osVersion-$appVersion",
                arrayListOf(
                    TrackEventItem(eventName, System.currentTimeMillis(), extraData)
                )
            )
            val body = SecureRequestBuilder.build(req, SecureRequestBuilder.SecureMode.ENC) ?: return@launch
            rxResult { RetrofitManager.getService(TrackService::class.java).track(body.toRequestBody()) }
        }
    }
}