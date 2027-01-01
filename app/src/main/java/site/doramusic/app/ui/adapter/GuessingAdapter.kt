/**
 * File: GuessingAdapter.kt
 * 文件：GuessingAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Quiz topic list adapter: renders options with local bet totals and chosen option, computes odds from the bet amount and starts betting.
 * 职责：竞猜题目列表适配器：渲染候选项与本地累计投注/已投选项、按投注额计算赔率并发起下注。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import dora.http.DoraHttp.api
import dora.http.DoraHttp.net
import dora.util.DensityUtils
import dora.util.LogUtils
import dora.util.TimeUtils
import dora.util.ToastUtils
import dora.widget.DoraMarkView
import dora.widget.FlowLayout
import site.doramusic.app.R
import site.doramusic.app.http.DoraGuessingInfoWithItems
import site.doramusic.app.http.guessing.ReqGuessingBet
import site.doramusic.app.http.service.GuessingService
import site.doramusic.app.score.PointsManager
import site.doramusic.app.score.PointsSource

/**
 * GuessingAdapter — List adapter.
 * GuessingAdapter — 列表适配器。
 * Quiz topic list adapter: renders options with local bet totals and chosen option, computes odds from the bet amount and starts betting.
 * 竞猜题目列表适配器：渲染候选项与本地累计投注/已投选项、按投注额计算赔率并发起下注。
 * Main members: token, onPointsChanged, betCache, selectedOptionCache, bettingSet, convert, markView, tvTitle.
 * 主要成员：token、onPointsChanged、betCache、selectedOptionCache、bettingSet、convert、markView、tvTitle。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
class GuessingAdapter(private val token: String,
                      private val onPointsChanged: (() -> Unit)? = null) :
    BaseQuickAdapter<DoraGuessingInfoWithItems, BaseViewHolder>(
        R.layout.item_guessing
    ) {

    /**
     * optionId -> local accumulated bets.
     * optionId -> 本地累计投注。
     */
    private val betCache = mutableMapOf<Long, Long>()

    /**
     * guessingId -> the option already bet on.
     * guessingId -> 已投注选项。
     *
     * Note:
     * 注意：
     * The backend response is authoritative in the end.
     * 最终应该以后端返回为准。
     */
    private val selectedOptionCache = mutableMapOf<Long, Long>()

    /**
     * Prevents duplicate clicks.
     * 防重复点击。
     */
    private val bettingSet = mutableSetOf<Long>()

    /**
     * Converts the target.
     * 转换目标。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (DoraGuessingInfoWithItems)
     * @param item 条目（DoraGuessingInfoWithItems）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(
        holder: BaseViewHolder,
        item: DoraGuessingInfoWithItems
    ) {
        val markView =
            holder.getView<DoraMarkView>(
                R.id.mv_guessing_item
            )
        val tvTitle =
            holder.getView<TextView>(
                R.id.tv_guessing_title
            )
        val tvTime =
            holder.getView<TextView>(
                R.id.tv_guessing_time
            )
        val flow =
            holder.getView<FlowLayout>(
                R.id.fl_options
            )
        val tvMyBet =
            holder.getView<TextView>(R.id.tv_my_bet)
        markView.clearDrawableMarks()
        if (item.status == 2) {
            if (item.isBet) {
                if (item.isHit) {
                    markView.addDrawableMark(ContextCompat.getDrawable(context,
                        R.drawable.ic_seal_win) as Drawable,
                        gravity = Gravity.BOTTOM or Gravity.END, 0)
                } else {
                    markView.addDrawableMark(ContextCompat.getDrawable(context,
                        R.drawable.ic_seal_lose) as Drawable,
                        gravity = Gravity.BOTTOM or Gravity.END, 0)
                }
            } else {
                // Not involved
                // 未参与
//                markView.addDrawableMark(ContextCompat.getDrawable(context,
//                    R.drawable.ic_seal_miss) as Drawable,
//                    gravity = Gravity.BOTTOM or Gravity.END, 0)
            }
        }
        tvTitle.text = item.title
        tvTime.text =
            context.getString(
                R.string.time_format, TimeUtils.getTimeString(
                    item.closeTime * 1000,
                    "yyyy-MM-dd HH:mm"
                )
            )
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (item.status) {
            0 -> {
                markView.addDrawableMark(ContextCompat.getDrawable(context,
                    R.drawable.ic_status_start_betting) as Drawable,
                    gravity = Gravity.TOP or Gravity.END, 0)
            }
            1 -> {
                markView.addDrawableMark(ContextCompat.getDrawable(context,
                    R.drawable.ic_status_stop_betting) as Drawable,
                    gravity = Gravity.TOP or Gravity.END, 0)
            }
        }
        flow.removeAllViews()
        val items = item.items
        val myOptionId = selectedOptionCache[item.id]
        if (myOptionId != null) {
            val myOption = items.firstOrNull {
                it.id == myOptionId
            }
            if (myOption != null) {
                val score =
                    betCache[myOptionId]
                        ?: myOption.totalScore
                tvMyBet.text = context.resources.getQuantityString(
                    R.plurals.my_bet_format,
                    score.toInt(),
                    myOption.itemDesc,
                    score
                )
                tvMyBet.visibility = View.VISIBLE
            } else {
                tvMyBet.visibility = View.GONE
            }
        } else {
            tvMyBet.visibility = View.GONE
        }
        items.forEach { option ->
            val chip = LayoutInflater
                .from(context)
                .inflate(R.layout.item_guessing_option,
                    flow, false
                )
            val root =
                chip.findViewById<View>(
                    R.id.bet_item_root
                )
            val tvName =
                chip.findViewById<TextView>(
                    R.id.tv_guessing_bet_description
                )
            val tvOdds =
                chip.findViewById<TextView>(
                    R.id.tv_guessing_bet_odds
                )
            tvName.text = option.itemDesc
            root.isSelected = option.isWin == true
            root.isEnabled = item.status == 0
            val currentBet =
                betCache[option.id]
                    ?: option.totalScore
            val totalPool =
                items.sumOf {
                    betCache[it.id]
                        ?: it.totalScore
                }
            tvOdds.text = context.getString(
                R.string.odds_format, calculateOdds(
                    totalPool,
                    currentBet
                )
            )
            tvOdds.visibility = View.VISIBLE
            val params = FlowLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    rightMargin =
                        DensityUtils.DP8
                    bottomMargin =
                        DensityUtils.DP8
                }
            chip.layoutParams = params
            root.setOnClickListener {
                // Prevent duplicate requests
                // 防重复请求
                if (bettingSet.contains(item.id)) {
                    return@setOnClickListener
                }
                // The option already bet on in the current quiz
                // 当前竞猜已投注选项
                val selectedOptionId =
                    selectedOptionCache[item.id]
                // Bet on another option
                // 已投其它选项
                if (selectedOptionId != null
                    && selectedOptionId != option.id
                ) {
                    ToastUtils.showShort(
                        context.getString(R.string.already_bet_another_option)
                    )
                    return@setOnClickListener
                }
                // Recompute odds on tap
                // 点击时重新计算赔率
                val latestTotalPool =
                    items.sumOf {
                        betCache[it.id]
                            ?: it.totalScore
                    }
                val latestItemBet =
                    betCache[option.id]
                        ?: option.totalScore
                BettingDialog(
                    context = context,
                    betTitle = item.title,
                    optionName = option.itemDesc,
                    odds = calculateOdds(
                        latestTotalPool,
                        latestItemBet
                    )
                ) { amount ->
                    bettingSet.add(item.id)
                    bet(
                        guessingId = item.id,
                        optionId = option.id,
                        amount = amount,
                        onSuccess = {
                            // Record on success
                            // 成功后记录
                            selectedOptionCache[item.id] =
                                option.id
                            val newTotal =
                                (betCache[option.id]
                                    ?: option.totalScore) + amount
                            betCache[option.id] =
                                newTotal
                            val position =
                                holder.bindingAdapterPosition
                            if (position != RecyclerView.NO_POSITION) {
                                // Notifies the adapter that data changed so the list redraws
                                // 通知适配器数据已变化，触发列表重绘
                                notifyItemChanged(position)
                            }
                        },
                        onFinish = {
                            bettingSet.remove(item.id)
                        }
                    )
                }.show()
            }
            flow.addView(chip)
        }
    }

    /**
     * Odds calculation.
     * 赔率计算。
     *
     * @param totalPool total pool (Long)
     * @param totalPool 总计 pool（Long）
     * @param itemBet item bet (Long)
     * @param itemBet 条目下注（Long）
     * @return the resulting string
     * @return 返回string
     */
    private fun calculateOdds(
        totalPool: Long,
        itemBet: Long
    ): String {
        if (itemBet <= 0L || totalPool <= 0L) {
            return "0.00"
        }
        val odds =
            totalPool.toDouble() /
                    itemBet.toDouble()
        return String.format("%.2f", odds)
    }

    /**
     * Bet.
     * 投注。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @param guessingId quiz ID (Long)
     * @param guessingId 竞猜 ID（Long）
     * @param optionId option ID (Long)
     * @param optionId 选项 ID（Long）
     * @param amount amount (Long)
     * @param amount amount 参数（类型 Long）
     * @param onSuccess on success ((() -> Unit)?)
     * @param onSuccess on 成功（(() -> Unit)?）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun bet(
        guessingId: Long,
        optionId: Long,
        amount: Long,
        onSuccess: (() -> Unit)? = null,
        onFinish: (() -> Unit)? = null
    ) {
        val totalPoints = PointsManager.getTotalPoints()
        if (amount > totalPoints) {
            ToastUtils.showShort(R.string.insufficient_points)
            return
        }
        net {
            try {
                val req = ReqGuessingBet(
                    token = token,
                    guessingId = guessingId,
                    itemId = optionId,
                    score = amount
                )
                val ok =
                    api(GuessingService::class) {
                        bet(req.toRequestBody())
                    }?.data
                if (ok == true) {
                    onSuccess?.invoke()
                    ToastUtils.showShort(
                        context.getString(R.string.bet_successful)
                    )
                    PointsManager.addPoints(PointsSource.EVENT.desc, -amount.toInt(),
                        "竞猜扣除")
                    onPointsChanged?.invoke()
                } else {
                    ToastUtils.showShort(
                        context.getString(R.string.failed_to_bet)
                    )
                }
            } catch (e: Exception) {
                // Betting failed: log the stack, notify the user and still finish the pending state in finally
                // 竞猜下注失败：记录堆栈并提示用户，仍由 finally 结束等待状态
                LogUtils.e("GuessingAdapter", "place bet failed", e)
                ToastUtils.showShort(
                    context.getString(R.string.failed_to_bet)
                )
            } finally {
                onFinish?.invoke()
            }
        }
    }
}
