/**
 * File: PlayerBackground.kt
 * 文件：PlayerBackground.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Player background model: uniformly describes the id, resource and unlock condition of system, gallery and store backgrounds.
 * 职责：播放器背景模型：统一描述系统/图鉴/商城背景的标识、资源与解锁条件。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

/**
 * PlayerBackground — Data model.
 * PlayerBackground — 数据模型。
 * Player background model: uniformly describes the id, resource and unlock condition of system, gallery and store backgrounds.
 * 播放器背景模型：统一描述系统/图鉴/商城背景的标识、资源与解锁条件。
 * Main members: id, name, price, imageRes, bgType, BACKGROUND_TYPE_SYSTEM, BACKGROUND_TYPE_GALLERY, BACKGROUND_TYPE_MALL.
 * 主要成员：id、name、price、imageRes、bgType、BACKGROUND_TYPE_SYSTEM、BACKGROUND_TYPE_GALLERY、BACKGROUND_TYPE_MALL。
 */
data class PlayerBackground(
    // ID, globally unique
    // ID，全局唯一
    val id: String,
    // Background name
    // 背景名称
    val name: String,
    // Only backgrounds bought in the store have a price
    // 商城购买的背景才有价格
    val price: Int = 0,
    val imageRes: Int,
    // 0 = system background, 1 = gallery background, 2 = store background
    // 0 = 系统背景，1 = 图鉴背景，2 = 商店背景
    val bgType: Int
) {

    /**
     * Companion object — Data model.
     * 伴生对象 — 数据模型。
     * Player background model: uniformly describes the id, resource and unlock condition of system, gallery and store backgrounds.
     * 播放器背景模型：统一描述系统/图鉴/商城背景的标识、资源与解锁条件。
     * Main members: BACKGROUND_TYPE_SYSTEM, BACKGROUND_TYPE_GALLERY, BACKGROUND_TYPE_MALL.
     * 主要成员：BACKGROUND_TYPE_SYSTEM、BACKGROUND_TYPE_GALLERY、BACKGROUND_TYPE_MALL。
     */
    companion object {

        /**
         * background type system: immutable constant; initialized to 0.
         * 背景类型 system：不可变常量；初始值为 0。
         */
        const val BACKGROUND_TYPE_SYSTEM = 0

        /**
         * background type gallery: immutable constant; initialized to 1.
         * 背景类型图鉴：不可变常量；初始值为 1。
         */
        const val BACKGROUND_TYPE_GALLERY = 1

        /**
         * background type mall: immutable constant; initialized to 2.
         * 背景类型 mall：不可变常量；初始值为 2。
         */
        const val BACKGROUND_TYPE_MALL = 2
    }
}