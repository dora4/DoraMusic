/**
 * File: Donation.kt
 * 文件：Donation.kt
 * Package: site.doramusic.app.model
 * 包名：site.doramusic.app.model
 * Responsibility: Donation record model describing donor, amount, time and on-chain proof fields.
 * 职责：捐赠记录模型，描述捐赠人、金额、时间与链上凭证等字段。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.model

import dora.db.constraint.Id
import dora.db.constraint.Unique
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.Ignore
import dora.db.table.OrmTable
import dora.db.table.Since
import dora.db.table.Table
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_ORDER_ID
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_PENDING
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_TIMESTAMP
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_TOKEN_AMOUNT
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_TOKEN_SYMBOL
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_TRANSACTION_HASH

/**
 * Donation — Data model.
 * Donation — 数据模型。
 * Donation record model describing donor, amount, time and on-chain proof fields.
 * 捐赠记录模型，描述捐赠人、金额、时间与链上凭证等字段。
 * Annotations: @Since, @Table, @Id, @Unique, @Column.
 * 注解：@Since, @Table, @Id, @Unique, @Column。
 * Main members: id, orderId, tokenAmount, tokenSymbol, timestamp, pending, transactionHash, isUpgradeRecreated.
 * 主要成员：id、orderId、tokenAmount、tokenSymbol、timestamp、pending、transactionHash、isUpgradeRecreated。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Since(version = 3)
@Table("donation")
data class Donation(
    @Id
    val id: Long = 0,
    @Unique
    @Column(COLUMN_ORDER_ID)
    val orderId: String = "",
    @Column(COLUMN_TOKEN_AMOUNT)
    val tokenAmount: Double = 0.0,
    @Column(COLUMN_TOKEN_SYMBOL)
    val tokenSymbol: String = "POL",
    @Column(COLUMN_TIMESTAMP)
    val timestamp: Long = 0,
    @Column(COLUMN_PENDING)
    var pending: Boolean = false,
    @Column(COLUMN_TRANSACTION_HASH)
    var transactionHash: String = "",
    @Ignore
    override val isUpgradeRecreated: Boolean = false,
    @Ignore
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable