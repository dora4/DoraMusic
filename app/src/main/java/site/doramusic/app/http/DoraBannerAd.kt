/**
 * File: DoraBannerAd.kt
 * 文件：DoraBannerAd.kt
 * Package: site.doramusic.app.http
 * 包名：site.doramusic.app.http
 * Responsibility: Home banner ad model describing the ad image, landing link and display configuration.
 * 职责：首页横幅广告数据模型，描述广告图片、跳转链接与展示配置。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.http

import dora.db.constraint.Id
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable
import dora.db.table.Table

/**
 * DoraBannerAd — Data model.
 * DoraBannerAd — 数据模型。
 * Home banner ad model describing the ad image, landing link and display configuration.
 * 首页横幅广告数据模型，描述广告图片、跳转链接与展示配置。
 * Annotations: @Table.
 * 注解：@Table。
 * Main members: id, channel, imgUrl, detailUrl, isUpgradeRecreated, migrations.
 * 主要成员：id、channel、imgUrl、detailUrl、isUpgradeRecreated、migrations。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("dora_banner_ad")
class DoraBannerAd : OrmTable {

    /**
     * ID: initialized to OrmTable.ID_UNASSIGNED; type Long.
     * ID：初始值为 OrmTable.ID_UNASSIGNED；类型为 Long。
     */
    @Id
    val id: Long = OrmTable.ID_UNASSIGNED

    /**
     * channel: maps to database column channel; initialized to ""; type String.
     * 频道：映射到数据库列 channel；初始值为 ""；类型为 String。
     */
    @Column("channel")
    val channel: String = ""
    /**
     * image URL: maps to database column img_url; initialized to null; type String?.
     * img URL：映射到数据库列 img_url；初始值为 null；类型为 String?。
     */
    @Column("img_url")
    val imgUrl: String? = null
    /**
     * detail URL: maps to database column detail_url; initialized to null; type String?.
     * 详情 URL：映射到数据库列 detail_url；初始值为 null；类型为 String?。
     */
    @Column("detail_url")
    val detailUrl: String? = null

    /**
     * is upgrade recreated: initialized to false; type Boolean get().
     * 判断升级 recreated：初始值为 false；类型为 Boolean get()。
     */
    override val isUpgradeRecreated: Boolean
        get() = false
    /**
     * migrations: initialized to arrayOf(); type Array<OrmMigration> get().
     * migrations：初始值为 arrayOf()；类型为 Array<OrmMigration> get()。
     */
    override val migrations: Array<OrmMigration>
        get() = arrayOf()
}