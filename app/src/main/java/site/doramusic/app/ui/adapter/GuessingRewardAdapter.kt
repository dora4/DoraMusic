/**
 * File: GuessingRewardAdapter.kt
 * 文件：GuessingRewardAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Quiz reward list adapter: binds reward entries and triggers the claim callback.
 * 职责：竞猜奖励列表适配器：绑定奖励条目并触发领取回调。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.annotation.SuppressLint
import android.view.Gravity
import android.view.View
import androidx.core.content.ContextCompat
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import site.doramusic.app.R
import site.doramusic.app.http.DoraGuessingReward

/**
 * GuessingRewardAdapter — List adapter.
 * GuessingRewardAdapter — 列表适配器。
 * Quiz reward list adapter: binds reward entries and triggers the claim callback.
 * 竞猜奖励列表适配器：绑定奖励条目并触发领取回调。
 * Main members: onClaim, convert, markView, btn, odds.
 * 主要成员：onClaim、convert、markView、btn、odds。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class GuessingRewardAdapter(
    data: MutableList<DoraGuessingReward>,
    private val onClaim: (DoraGuessingReward) -> Unit
) : BaseQuickAdapter<DoraGuessingReward, BaseViewHolder>(
    R.layout.item_guessing_reward,
    data
) {

    /**
     * Converts the target.
     * 转换目标。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     */
    @SuppressLint("DefaultLocale")
    override fun convert(
        holder: BaseViewHolder,
        item: DoraGuessingReward
    ) {
        val markView = holder.getView<dora.widget.DoraMarkView>(R.id.markView)
        val btn = holder.getView<android.widget.TextView>(R.id.tv_claim)
        markView.clearDrawableMarks()
        holder.setText(R.id.tv_title, item.title)
        holder.setText(R.id.tv_score, context.getString(R.string.bet_format, item.totalScore))
        holder.setGone(R.id.tv_reward, !item.win)
        holder.setGone(R.id.tv_odds, !item.win)
        holder.setGone(R.id.tv_bonus, !item.win || item.winBonusScore <= 0)
        // Not drawn
        // 未开奖
        if (!item.opened) {
            holder.setGone(R.id.tv_reward, true)
            holder.setGone(R.id.tv_odds, true)
            holder.setGone(R.id.tv_bonus, true)
            btn.visibility = View.GONE
            return
        }
        // Drawn
        // 已开奖
        holder.setText(R.id.tv_reward,
            context.getString(R.string.reward_format, item.totalRewardScore))
        val odds = String.format(
            "%.2f",
            item.totalRewardScore.toDouble() / item.totalScore.toDouble()
        )
        holder.setText(
            R.id.tv_odds,
            context.getString(R.string.odds_format, odds)
        )
        holder.setText(
            R.id.tv_bonus,
            context.getString(R.string.bonus_format, item.winBonusScore)
        )
        holder.setGone(R.id.tv_reward, !item.win)
        holder.setGone(R.id.tv_odds, !item.win)
        holder.setGone(R.id.tv_bonus, !item.win || item.winBonusScore <= 0)
        markView.addDrawableMark(
            ContextCompat.getDrawable(
                context,
                if (item.win) R.drawable.ic_seal_win else R.drawable.ic_seal_lose
            )!!,
            Gravity.TOP or Gravity.END,
            10
        )
        btn.visibility = if (item.win) View.VISIBLE else View.GONE
        btn.setOnClickListener(null)
        if (!item.win) return
        if (item.claimed) {
            btn.text = context.getString(R.string.claimed)
            btn.isEnabled = false
            btn.alpha = 0.5f
            return
        }
        btn.text = context.getString(R.string.claim_reward)
        btn.isEnabled = true
        btn.alpha = 1f
        btn.setOnClickListener {
            onClaim(item)
        }
    }
}
