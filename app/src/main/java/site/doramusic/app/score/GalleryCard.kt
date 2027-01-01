/**
 * File: GalleryCard.kt
 * 文件：GalleryCard.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Gallery card and probability model: defines CardRarity and offers normal drawing (marks the card drawn) and independent-probability drawing (leaves the original state untouched).
 * 职责：画廊卡片与卡牌概率模型：定义 CardRarity 稀有度，提供正常抽卡（改变已抽状态）与独立概率抽卡（不改变原卡状态）两种抽取算法。
 * Role: Data model
 * 角色：数据模型
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import dora.db.constraint.Id
import dora.db.migration.OrmMigration
import dora.db.table.Column
import dora.db.table.OrmTable

/**
 * GalleryCard — Data model.
 * GalleryCard — 数据模型。
 * Gallery card and probability model: defines CardRarity and offers normal drawing (marks the card drawn) and independent-probability drawing (leaves the original state untouched).
 * 画廊卡片与卡牌概率模型：定义 CardRarity 稀有度，提供正常抽卡（改变已抽状态）与独立概率抽卡（不改变原卡状态）两种抽取算法。
 * Annotations: @Id, @Column.
 * 注解：@Id, @Column。
 * Main members: id, number, galleryId, isDrawn, probability, isUpgradeRecreated, migrations, equals.
 * 主要成员：id、number、galleryId、isDrawn、probability、isUpgradeRecreated、migrations、equals。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
data class GalleryCard(
    @Id
    val id: Long = OrmTable.ID_UNASSIGNED,
    @Column("number")
    val number: Int = 0,
    @Column("gallery_id")
    val galleryId: String = "",
    @Column("is_drawn")
    var isDrawn: Boolean = false,
    @Column("probability")
    val probability: Double = 0.0,
    override val isUpgradeRecreated: Boolean = false,
    override val migrations: Array<OrmMigration>? = arrayOf()
) : OrmTable {
    /**
     * Handles equals.
     * 判断是否相等目标。
     * - Branches into 9 conditional paths for the different states.
     * - 根据状态分为 9 个条件分支。
     * @param other other (Any?)
     * @param other other 参数（类型 Any?）
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as GalleryCard

        if (id != other.id) return false
        if (number != other.number) return false
        if (isDrawn != other.isDrawn) return false
        if (probability != other.probability) return false
        if (isUpgradeRecreated != other.isUpgradeRecreated) return false
        if (galleryId != other.galleryId) return false
        if (!migrations.contentEquals(other.migrations)) return false

        return true
    }

    /**
     * Handles hash code.
     * 计算哈希代码。
     * @return the resulting int
     * @return 返回int
     */
    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + number
        result = 31 * result + isDrawn.hashCode()
        result = 31 * result + probability.hashCode()
        result = 31 * result + isUpgradeRecreated.hashCode()
        result = 31 * result + galleryId.hashCode()
        result = 31 * result + (migrations?.contentHashCode() ?: 0)
        return result
    }
}

/**
 * Gallery — Data model.
 * Gallery — 数据模型。
 * Gallery card and probability model: defines CardRarity and offers normal drawing (marks the card drawn) and independent-probability drawing (leaves the original state untouched).
 * 画廊卡片与卡牌概率模型：定义 CardRarity 稀有度，提供正常抽卡（改变已抽状态）与独立概率抽卡（不改变原卡状态）两种抽取算法。
 * Main members: id, cards, drawCard, availableCards, totalProb, rand, cumulative, drawCardIgnoreDrawn.
 * 主要成员：id、cards、drawCard、availableCards、totalProb、rand、cumulative、drawCardIgnoreDrawn。
 */
class Gallery(val id: String, private val cards: List<GalleryCard>) {

    /**
     * Normal draw: the drawn card is marked as drawn.
     * 正常抽卡：抽出的卡标记为已抽出。
     *
     * @return the resulting gallery card, or null when unavailable
     * @return 返回图鉴卡片，不可用时为 null
     */
    fun drawCard(): GalleryCard? {
        val availableCards = cards.filter { !it.isDrawn }
        if (availableCards.isEmpty()) return null
        val totalProb = availableCards.sumOf { it.probability }
        val rand = Math.random() * totalProb
        var cumulative = 0.0
        for (card in availableCards) {
            cumulative += card.probability
            if (rand <= cumulative) {
                card.isDrawn = true
                return card
            }
        }
        return null
    }

    /**
     * Independent-probability draw: a drawn card does not change the original card's probability or state.
     * 独立概率抽卡：抽出来的卡不改变原卡的概率和状态。
     *
     * @return the resulting gallery card, or null when unavailable
     * @return 返回图鉴卡片，不可用时为 null
     */
    fun drawCardIgnoreDrawn(): GalleryCard? {
        if (cards.isEmpty()) return null
        val totalProb = cards.sumOf { it.probability }
        val rand = Math.random() * totalProb
        var cumulative = 0.0
        for (card in cards) {
            cumulative += card.probability
            if (rand <= cumulative) {
                // card.isDrawn is not modified here
                // 这里不修改 card.isDrawn
                // returns a copy without touching the original state
                // 返回副本，不修改原始状态
                return card.copy()
            }
        }
        return null
    }
}

/**
 * CardRarity — Data model.
 * CardRarity — 数据模型。
 * Gallery card and probability model: defines CardRarity and offers normal drawing (marks the card drawn) and independent-probability drawing (leaves the original state untouched).
 * 画廊卡片与卡牌概率模型：定义 CardRarity 稀有度，提供正常抽卡（改变已抽状态）与独立概率抽卡（不改变原卡状态）两种抽取算法。
 * Main members: probability, displayName.
 * 主要成员：probability、displayName。
 */
enum class CardRarity(
    val probability: Double,
    val displayName: String
) {

    L(0.001, "传说"),
    U(0.003, "极品"),
    SSR(0.004, "超超稀有"),
    SR(0.006, "超级稀有"),
    R(0.008, "稀有"),
    P(0.012, "完美"),
    B(0.015, "精品"),
    E(0.018, "卓越"),
    F(0.020, "精美"),
    N1(0.022, "一级普通"),
    N2(0.024, "二级普通"),
    N3(0.025, "三级普通"),
    N4(0.028, "四级普通"),
    N5(0.032, "五级普通"),
    N6(0.035, "六级普通")
}
