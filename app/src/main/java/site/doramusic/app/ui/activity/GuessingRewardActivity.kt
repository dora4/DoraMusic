/**
 * File: GuessingRewardActivity.kt
 * 文件：GuessingRewardActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: My quiz rewards page: fetches the reward list, shows claimable entries and sends claim requests.
 * 职责：我的竞猜奖励页：拉取奖励列表、展示可领取条目并发起领取请求。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.alibaba.android.arouter.facade.annotation.Route
import dora.http.DoraHttp.api
import dora.http.DoraHttp.net
import dora.util.IntentUtils
import dora.util.LogUtils
import dora.util.StatusBarUtils
import dora.util.ToastUtils
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TOKEN
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_USER_ID
import site.doramusic.app.databinding.ActivityGuessingRewardBinding
import site.doramusic.app.http.DoraGuessingReward
import site.doramusic.app.http.guessing.ReqGuessingClaim
import site.doramusic.app.http.guessing.ReqGuessingToken
import site.doramusic.app.http.service.GuessingService
import site.doramusic.app.score.PointsManager
import site.doramusic.app.score.PointsSource
import site.doramusic.app.ui.adapter.GuessingRewardAdapter
import site.doramusic.app.util.ThemeSelector

/**
 * My quizzes.
 * 我的竞猜。
 *
 * My quiz rewards page: fetches the reward list, shows claimable entries and sends claim requests.
 * 我的竞猜奖励页：拉取奖励列表、展示可领取条目并发起领取请求。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: data, adapter, token, userId, onSetStatusBar, onGetExtras, initData, loadData.
 * 主要成员：data、adapter、token、userId、onSetStatusBar、onGetExtras、initData、loadData。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_GUESSING_REWARD)
class GuessingRewardActivity :
    BaseSkinActivity<ActivityGuessingRewardBinding>() {

    /**
     * data: used by clear, addAll; initialized to mutableListOf<DoraGuessingReward>().
     * 数据：被 clear、addAll 使用；初始值为 mutableListOf<DoraGuessingReward>()。
     */
    private val data = mutableListOf<DoraGuessingReward>()

    /**
     * adapter: used by notifyDataSetChanged; type GuessingRewardAdapter.
     * 适配器：被 notifyDataSetChanged 使用；类型为 GuessingRewardAdapter。
     */
    private lateinit var adapter: GuessingRewardAdapter

    /**
     * token: used by getStringExtra; type String.
     * 令牌：被 getStringExtra 使用；类型为 String。
     */
    private lateinit var token: String

    /**
     * user ID: used by getStringExtra; type String.
     * 用户 ID：被 getStringExtra 使用；类型为 String。
     */
    private lateinit var userId: String

    /**
     * Callback for set status bar.
     * 设置状态栏的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSetStatusBar() {
        StatusBarUtils.setTransparencyStatusBar(this)
    }

    /**
     * Callback for get extras.
     * 获取 extras的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param action action (String?)
     * @param action 操作（String?）
     * @param bundle data bundle
     * @param bundle 数据 Bundle
     * @param intent intent (Intent)
     * @param intent Intent 参数（类型 Intent）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onGetExtras(action: String?, bundle: Bundle?, intent: Intent) {
        token = IntentUtils.getStringExtra(intent, EXTRA_TOKEN)
        userId = IntentUtils.getStringExtra(intent, EXTRA_USER_ID)
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityGuessingRewardBinding)
     * @param binding 绑定（ActivityGuessingRewardBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(
        savedInstanceState: Bundle?,
        binding: ActivityGuessingRewardBinding
    ) {
        binding.statusbarGuessingReward.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                StatusBarUtils.getStatusBarHeight()
            )
        ThemeSelector.applyViewThemeStyle(
            binding.statusbarGuessingReward
        )
        ThemeSelector.applyViewThemeStyle(
            binding.titlebarGuessingReward
        )
        adapter = GuessingRewardAdapter(data) {
            claim(it)
        }
        binding.recyclerView.layoutManager =
            LinearLayoutManager(this)
        binding.recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))
        binding.recyclerView.adapter = adapter
        loadData()
    }

    /**
     * Load the quiz reward list.
     * 加载竞猜奖励列表。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadData() {
        net {
            try {
                val req = ReqGuessingToken(
                    token = token
                )
                val result =
                    api(GuessingService::class) {
                        getRewardList(req.toRequestBody())
                    }?.data
                data.clear()
                if (result != null) {
                    data.addAll(result)
                    mBinding.emptyLayout.showContent()
                } else {
                    mBinding.emptyLayout.showEmpty()
                }
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                // Loading rewards failed: log the stack and show the error text to the user
                // 加载奖品列表失败：记录堆栈并向用户展示错误信息
                LogUtils.e("GuessingRewardActivity", "load reward list failed", e)
                ToastUtils.showShort(
                    e.message
                )
            }
        }
    }

    /**
     * Claim the reward.
     * 领取奖励。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param item item (DoraGuessingReward)
     * @param item 条目（DoraGuessingReward）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun claim(item: DoraGuessingReward) {
        if (item.claimed || !item.win) return
        net {
            try {
                val req = ReqGuessingClaim(
                    token = token,
                    guessingId = item.guessingId
                )
                val reward =
                    api(GuessingService::class) {
                        claim(req.toRequestBody())
                    }?.data ?: 0L
                if (reward > 0) {
                    PointsManager.addPoints(
                        PointsSource.EVENT.desc,
                        reward.toInt(),
                        "竞猜活动"
                    )
                    ToastUtils.showShort("领取成功 +${reward}积分")
                    item.claimed = true
                    val index = data.indexOfFirst {
                        it.guessingId == item.guessingId
                    }
                    if (index != -1) {
                        adapter.notifyItemChanged(index)
                    }
                } else {
                    ToastUtils.showShort(getString(R.string.failed_to_claim))
                }
            } catch (e: Exception) {
                // Claiming failed: log the stack and keep the item claimable for a retry
                // 领取失败：记录堆栈，条目保持可再次领取状态
                LogUtils.e("GuessingRewardActivity", "claim reward failed", e)
                ToastUtils.showShort(e.message)
            }
        }
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_guessing_reward
    }
}
