/**
 * File: ApiResult.kt
 * 文件：ApiResult.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Unified server response wrapper (code/message/data) with getRealModel to unwrap the real payload.
 * 职责：服务端统一响应包装模型（code/message/data），提供 getRealModel 解包真实业务数据。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import dora.cache.data.adapter.Result

/**
 * Data contract between client and server.
 * 前后端交互数据标准。
 *
 * Unified server response wrapper (code/message/data) with getRealModel to unwrap the real payload.
 * 服务端统一响应包装模型（code/message/data），提供 getRealModel 解包真实业务数据。
 * Main members: code, msg, data, getRealModel.
 * 主要成员：code、msg、data、getRealModel。
 */
class ApiResult<T> : Result<T> {

    /**
     * code: initialized to null; type String?.
     * 代码：初始值为 null；类型为 String?。
     */
    var code: String? = null

    /**
     * message: initialized to null; type String?.
     * 消息：初始值为 null；类型为 String?。
     */
    var msg: String? = null
    
    /**
     * data: initialized to null; type T?.
     * 数据：初始值为 null；类型为 T?。
     */
    var data: T? = null

    /**
     * Returns real model.
     * 返回real 模型。
     * @return the resulting t, or null when unavailable
     * @return 返回t，不可用时为 null
     */
    override fun getRealModel(): T? {
        return data
    }
}