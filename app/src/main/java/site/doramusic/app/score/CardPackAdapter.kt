/**
 * File: CardPackAdapter.kt
 * 文件：CardPackAdapter.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Card pack list adapter binding name, drawn progress and other display fields.
 * 职责：卡包列表适配器，绑定卡包名称与已抽进度等展示信息。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R

/**
 * CardPackAdapter — List adapter.
 * CardPackAdapter — 列表适配器。
 * Card pack list adapter binding name, drawn progress and other display fields.
 * 卡包列表适配器，绑定卡包名称与已抽进度等展示信息。
 * Main members: onItemClick, convert.
 * 主要成员：onItemClick、convert。
 */
class CardPackAdapter(
    data: List<CardPack>,
    private val onItemClick: (CardPack) -> Unit
) : BaseQuickAdapter<CardPack, BaseViewHolder>(R.layout.item_card_pack, data.toMutableList()) {

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (CardPack)
     * @param item 条目（CardPack）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: CardPack) {
        holder.setImageResource(R.id.ivIcon, item.drawableRes)
        holder.setText(R.id.tvName, item.name)
        holder.setText(R.id.tvStatus, if (item.ownNum == 54) context.getString(R.string.all_collected) else "(${item.ownNum}/54)")
        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }
}
