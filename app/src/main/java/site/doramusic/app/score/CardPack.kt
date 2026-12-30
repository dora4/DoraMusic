/**
 * File: CardPack.kt
 * 文件：CardPack.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Gacha card pack model describing the pack id, name and contained cards.
 * 职责：抽卡卡包模型，描述卡包标识、名称与包含卡片集合。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

/**
 * CardPack — Data model.
 * CardPack — 数据模型。
 * Gacha card pack model describing the pack id, name and contained cards.
 * 抽卡卡包模型，描述卡包标识、名称与包含卡片集合。
 * Main members: id, name, drawableRes, ownNum.
 * 主要成员：id、name、drawableRes、ownNum。
 */
data class CardPack(
    val id: String,
    val name: String,
    val drawableRes: Int,
    val ownNum: Int
)
