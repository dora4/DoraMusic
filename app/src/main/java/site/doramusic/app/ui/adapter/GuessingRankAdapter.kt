/**
 * File: GuessingRankAdapter.kt
 * 文件：GuessingRankAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Quiz leaderboard adapter: formats user identifiers (including abbreviated EVM addresses) and shows ranking fields.
 * 职责：竞猜排行榜适配器：格式化用户标识（含 EVM 地址缩写）并展示排行字段。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R
import site.doramusic.app.http.DoraGuessingRank

/**
 * GuessingRankAdapter — List adapter.
 * GuessingRankAdapter — 列表适配器。
 * Quiz leaderboard adapter: formats user identifiers (including abbreviated EVM addresses) and shows ranking fields.
 * 竞猜排行榜适配器：格式化用户标识（含 EVM 地址缩写）并展示排行字段。
 * Main members: type, formatUserId, isEvmAddress, convert, title.
 * 主要成员：type、formatUserId、isEvmAddress、convert、title。
 */
class GuessingRankAdapter(val type: Int) :
    BaseQuickAdapter<DoraGuessingRank, BaseViewHolder>(R.layout.item_guessing_rank) {

    /**
     * Formats user ID.
     * 格式化用户 ID。
     * @param userId user ID (String)
     * @param userId 用户 ID（String）
     * @return the resulting string
     * @return 返回string
     */
    private fun formatUserId(userId: String): String {
        return if (isEvmAddress(userId)) {
            "${userId.take(6)}****${userId.takeLast(4)}"
        } else {
            userId
        }
    }

    /**
     * Checks whether EVM address.
     * 判断是否evm address。
     * @param address address (String)
     * @param address address 参数（类型 String）
     * @return true when EVM address holds
     * @return 当evm address成立时为 true
     */
    private fun isEvmAddress(address: String): Boolean {
        return address.matches(Regex("^0x[a-fA-F0-9]{40}$"))
    }

    /**
     * Converts the target.
     * 转换目标。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (DoraGuessingRank)
     * @param item 条目（DoraGuessingRank）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: DoraGuessingRank) {
        holder.setText(R.id.tvRank, (holder.adapterPosition + 1).toString())
        if (getItemPosition(item) == 0) {
            holder.setGone(R.id.tvRank, true)
            holder.setVisible(R.id.ivRank, true)
            holder.setImageResource(R.id.ivRank, R.drawable.ic_rank_crown_gold)
        } else if (getItemPosition(item) == 1) {
            holder.setGone(R.id.tvRank, true)
            holder.setVisible(R.id.ivRank, true)
            holder.setImageResource(R.id.ivRank, R.drawable.ic_rank_crown_silver)
        } else if (getItemPosition(item) == 2) {
            holder.setGone(R.id.tvRank, true)
            holder.setVisible(R.id.ivRank, true)
            holder.setImageResource(R.id.ivRank, R.drawable.ic_rank_crown_copper)
        }
        val title = item.nickname.takeUnless {
            it.isNullOrEmpty()
        } ?: formatUserId(item.userId)
        holder.setText(R.id.tvTitle, title)
        if (type == 0) {
            holder.setText(
                R.id.tvValue,
                ("%.2f".format(item.winRate * 100))
                    .trimEnd('0')
                    .trimEnd('.')
                    .plus("%")
            )
            holder.setText(R.id.tvLabel, context.getString(R.string.rate))
        } else if (type == 1) {
            holder.setText(R.id.tvValue, item.profit.toString())
            holder.setText(R.id.tvLabel, context.getString(R.string.profit))
        } else if (type == 2) {
            holder.setText(R.id.tvValue, item.totalBet.toString())
            holder.setText(R.id.tvLabel, context.getString(R.string.bet))
        }
    }
}
