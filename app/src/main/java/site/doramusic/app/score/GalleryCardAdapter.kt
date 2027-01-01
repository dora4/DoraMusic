/**
 * File: GalleryCardAdapter.kt
 * 文件：GalleryCardAdapter.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: RecyclerView adapter for gallery cards: binds cards by index, remembers revealed card ids, and supports single-card updates and resetting the flipped state.
 * 职责：画廊卡片 RecyclerView 适配器：按编号绑定卡片、记录已翻开卡片编号并支持单卡更新与重置翻面状态。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import dora.widget.DoraPokerView
import site.doramusic.app.R

/**
 * GalleryCardAdapter — List adapter.
 * GalleryCardAdapter — 列表适配器。
 * RecyclerView adapter for gallery cards: binds cards by index, remembers revealed card ids, and supports single-card updates and resetting the flipped state.
 * 画廊卡片 RecyclerView 适配器：按编号绑定卡片、记录已翻开卡片编号并支持单卡更新与重置翻面状态。
 * Main members: cards, getCardImage, onCardDraw, flippedCards, pokerView, bind, onCreateViewHolder, view.
 * 主要成员：cards、getCardImage、onCardDraw、flippedCards、pokerView、bind、onCreateViewHolder、view。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class GalleryCardAdapter(
    private val cards: MutableList<GalleryCard>,
    // gets the front image from card.number
    // 根据 card.number 获取正面图片
    private val getCardImage: (Int) -> Int,
    private val onCardDraw: (GalleryCard, DoraPokerView) -> Unit
) : RecyclerView.Adapter<GalleryCardAdapter.CardViewHolder>() {

    /**
     * flipped cards: used by contains, add, clear; initialized to mutableSetOf<Int>().
     * flipped cards：被 contains、add、clear 使用；初始值为 mutableSetOf<Int>()。
     */
    // Records the ids of cards already revealed
    // 记录已经翻开的卡片编号
    private val flippedCards = mutableSetOf<Int>()

    /**
     * CardViewHolder — List adapter.
     * CardViewHolder — 列表适配器。
     * RecyclerView adapter for gallery cards: binds cards by index, remembers revealed card ids, and supports single-card updates and resetting the flipped state.
     * 画廊卡片 RecyclerView 适配器：按编号绑定卡片、记录已翻开卡片编号并支持单卡更新与重置翻面状态。
     * Main members: pokerView, bind.
     * 主要成员：pokerView、bind。
     * Key behavior: Updates views or list rendering.
     * 关键行为：更新视图或列表渲染。
     */
    inner class CardViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        /**
         * poker view: used by findViewById, setFrontImage, setBackImage, reset; initialized to itemView.findViewById(R.id.pokerView); type DoraPokerView.
         * poker 视图：被 findViewById、setFrontImage、setBackImage、reset 使用；初始值为 itemView.findViewById(R.id.pokerView)；类型为 DoraPokerView。
         */
        val pokerView: DoraPokerView = itemView.findViewById(R.id.pokerView)

        /**
         * Binds the target.
         * 绑定目标。
         * @param card card (GalleryCard)
         * @param card 卡片（GalleryCard）
         */
        fun bind(card: GalleryCard) {
            // If revealed, show the front
            // 如果已翻开，则显示正面
            if (card.isDrawn || flippedCards.contains(card.number)) {
                pokerView.setFrontImage(getCardImage(card.number))
                pokerView.setBackImage(getCardImage(card.number))
            } else {
                // Show the reverse
                // 背面显示
                pokerView.setFrontImage(getCardImage(card.number))
                pokerView.setBackImage(R.drawable.card_back)
            }

            pokerView.reset()

            pokerView.setOnClickListener {
                // Flip back to the reverse, then out to the front
                // 翻回背面再翻出正面
                pokerView.reset()
                flippedCards.add(card.number)
                onCardDraw(card, pokerView)
            }
        }
    }

    /**
     * Callback for create view holder.
     * 创建视图 ViewHolder的回调。
     * @param parent parent (ViewGroup)
     * @param parent parent 参数（类型 ViewGroup）
     * @param viewType view type (Int)
     * @param viewType 视图类型（Int）
     * @return the resulting card view holder
     * @return 返回卡片视图 ViewHolder
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_gallery_card, parent, false)
        return CardViewHolder(view)
    }

    /**
     * Callback for bind view holder.
     * 绑定视图 ViewHolder的回调。
     * @param holder holder (CardViewHolder)
     * @param holder ViewHolder 参数（类型 CardViewHolder）
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        holder.bind(cards[position])
    }

    /**
     * Returns item count.
     * 返回条目数量。
     * @return the resulting int
     * @return 返回int
     */
    override fun getItemCount(): Int = cards.size

    /**
     * Updates a card by index.
     * 通过编号更新某张卡。
     *
     * @param cardNumber card number (Int)
     * @param cardNumber 卡片 number（Int）
     * @param updatedCard updated card (GalleryCard)
     * @param updatedCard updated 卡片（GalleryCard）
     */
    fun updateCard(cardNumber: Int, updatedCard: GalleryCard) {
        if (cardNumber in cards.indices) {
            cards[cardNumber] = updatedCard
            // Notifies the adapter that data changed so the list redraws
            // 通知适配器数据已变化，触发列表重绘
            notifyItemChanged(cardNumber)
        }
    }

    /**
     * Resets the state of all revealed cards.
     * 重置所有翻开的卡状态。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     */
    fun resetFlipped() {
        flippedCards.clear()
        // Notifies the adapter that data changed so the list redraws
        // 通知适配器数据已变化，触发列表重绘
        notifyDataSetChanged()
    }
}
