/**
 * File: ApiCode.kt
 * 文件：ApiCode.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Backend business response code constants matching ERROR_CODE.md, used to classify success and failure types.
 * 职责：后端业务响应码常量表，与 ERROR_CODE.md 对应，供统一判定成功/失败类型。
 * Role: Configuration constants
 * 角色：配置常量
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

/**
 * API response code.
 * API响应吗。
 * https://github.com/dora4/DoraMusic/blob/main/ERROR_CODE.md
 *
 * Backend business response code constants matching ERROR_CODE.md, used to classify success and failure types.
 * 后端业务响应码常量表，与 ERROR_CODE.md 对应，供统一判定成功/失败类型。
 * Main members: SUCCESS.
 * 主要成员：SUCCESS。
 */
interface ApiCode {

    /**
     * Companion object — Configuration constants.
     * 伴生对象 — 配置常量。
     * Backend business response code constants matching ERROR_CODE.md, used to classify success and failure types.
     * 后端业务响应码常量表，与 ERROR_CODE.md 对应，供统一判定成功/失败类型。
     * Main members: SUCCESS.
     * 主要成员：SUCCESS。
     */
    companion object {
        
        /**
         * success: immutable constant; initialized to "000000".
         * 成功：不可变常量；初始值为 "000000"。
         */
        const val SUCCESS = "000000"
    }
}