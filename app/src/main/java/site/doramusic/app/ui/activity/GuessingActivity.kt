/**
 * File: GuessingActivity.kt
 * 文件：GuessingActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Quiz home page: initializes the guest session, loads the topic list and user profile, shows the rules dialog, validates EVM addresses and edits the nickname.
 * 职责：竞猜主页：初始化游客会话、加载题目列表与用户资料、展示规则弹窗、校验 EVM 地址与修改昵称。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.Intent
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.alibaba.android.arouter.facade.annotation.Route
import dora.arouter.open
import dora.http.DoraHttp.net
import dora.http.DoraHttp.result
import dora.util.IntentUtils
import dora.util.StatusBarUtils
import dora.widget.DoraTitleBar
import dora.widget.pull.SwipeLayout
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityGuessingBinding
import site.doramusic.app.http.guessing.ReqGuessingNicknameSet
import site.doramusic.app.http.guessing.ReqGuessingToken
import site.doramusic.app.http.service.GuessingService
import site.doramusic.app.score.PointsManager
import site.doramusic.app.ui.adapter.GuessingAdapter
import site.doramusic.app.ui.dialog.NicknameDialog
import site.doramusic.app.util.ThemeSelector
import androidx.core.graphics.drawable.toDrawable
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_TOKEN
import site.doramusic.app.conf.AppConfig.Companion.EXTRA_USER_ID

/**
 * GuessingActivity — UI screen (Activity).
 * GuessingActivity — 界面（Activity）。
 * Quiz home page: initializes the guest session, loads the topic list and user profile, shows the rules dialog, validates EVM addresses and edits the nickname.
 * 竞猜主页：初始化游客会话、加载题目列表与用户资料、展示规则弹窗、校验 EVM 地址与修改昵称。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: adapter, token, userId, onSetStatusBar, showRulePopup, contentView, tvRuleContent, ivRuleClose.
 * 主要成员：adapter、token、userId、onSetStatusBar、showRulePopup、contentView、tvRuleContent、ivRuleClose。
 */
@Route(path = ARoutePath.ACTIVITY_GUESSING)
class GuessingActivity : BaseSkinActivity<ActivityGuessingBinding>() {

    /**
     * adapter: type GuessingAdapter.
     * 适配器：类型为 GuessingAdapter。
     */
    private lateinit var adapter: GuessingAdapter

    /**
     * token: type String.
     * 令牌：类型为 String。
     */
    private lateinit var token: String

    /**
     * user ID: type String.
     * 用户 ID：类型为 String。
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
     * Shows rule popup.
     * 显示rule 弹窗。
     * @param anchor anchor (View)
     * @param anchor anchor 参数（类型 View）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showRuleExplanationPopup(anchor: View) {
        val contentView = LayoutInflater.from(this)
            .inflate(R.layout.view_popup_guessing_rule, null)
        val tvRuleContent = contentView.findViewById<TextView>(R.id.tvRuleContent)
        val ivRuleClose = contentView.findViewById<ImageView>(R.id.ivRuleClose)
        val content = """
        【参与方式】
        
        支持游客登录与Dora Chat账号登录。
        游客可直接参与竞猜，更换设备建议使用账号登录。
        
        【积分获取】
        
        每累计播放本地音乐1分钟，可获得10积分。
        
        【投注规则】
        
        • 单场竞猜投注范围：1~100000积分
        • 站队后仅可追加当前选项
        • 不可再投注其它选项
        • 单场累计最高100000积分
        
        【赔率说明】
        
        赔率 = 奖励积分 ÷ 投入积分
        
        【排行榜】
        
        排行榜分为胜率榜、盈亏榜、投注榜。
        胜率榜至少需要参与5场竞猜才会计入。
        
        游客登录显示游客ID；
        账号登录显示ERC20钱包地址部分内容；
        设置昵称后优先显示昵称。
        
        【竞猜结算】
        
        比赛开始自动封盘，特殊情况管理员可手动封盘。
        封盘后不可继续投注。
        
        比赛结束后系统自动计算奖励积分，
        需前往“我的竞猜”手动领取奖励。
        
        【淘汰赛猜对胜负额外奖励】
        
        冠亚军决赛：100000积分
        三四名决赛：90000积分
        半决赛：80000积分
        1/4决赛：70000积分
        1/8决赛：60000积分
        1/16决赛：50000积分
        
    """.trimIndent()
        val spannable = SpannableString(content)
        val highlights = arrayOf(
            "100000",
            "90000",
            "80000",
            "70000",
            "60000",
            "50000",
            "5",
            "1~100000",
            "“我的竞猜”"
        )
        highlights.forEach { item ->
            var index = content.indexOf(item)
            while (index >= 0) {
                spannable.setSpan(
                    ForegroundColorSpan(getColor(R.color.colorPrimary)),
                    index,
                    index + item.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spannable.setSpan(
                    StyleSpan(Typeface.BOLD),
                    index,
                    index + item.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                index = content.indexOf(
                    item,
                    index + item.length
                )
            }
        }
        tvRuleContent.text = spannable
        val popupWindow = PopupWindow(
            contentView,
            (Resources.getSystem().displayMetrics.widthPixels * 0.85f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        popupWindow.isOutsideTouchable = true
        popupWindow.isFocusable = true
        popupWindow.elevation = 12f
        popupWindow.setBackgroundDrawable(
            Color.TRANSPARENT.toDrawable()
        )
        val rootView = window.decorView
        popupWindow.showAtLocation(
            rootView,
            Gravity.CENTER,
            0,
            0
        )
        ivRuleClose.setOnClickListener {
            popupWindow.dismiss()
        }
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
     * Callback for resume.
     * 恢复的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onResume() {
        super.onResume()
        mBinding.tvMyPoints.text =
            getString(R.string.my_points_format, PointsManager.getTotalPoints())
        loadList()
        loadUserProfile()
    }

    /**
     * Initializes data.
     * 初始化数据。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityGuessingBinding)
     * @param binding 绑定（ActivityGuessingBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityGuessingBinding) {
        binding.statusbarGuessing.layoutParams = LinearLayout
            .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarGuessing)
        ThemeSelector.applyViewThemeStyle(binding.titlebarGuessing)
        binding.tvMyPoints.text =
            getString(R.string.my_points_format, PointsManager.getTotalPoints())
        adapter = GuessingAdapter(token) {
            // Refresh points after a successful bet
            // 投注成功后刷新积分
            binding.tvMyPoints.text =
                getString(R.string.my_points_format, PointsManager.getTotalPoints())
        }
        binding.layoutRule.setOnClickListener { v ->
            showRuleExplanationPopup(v)
        }
        binding.titlebarGuessing.addMenuButton(
            iconResId = R.drawable.ic_crown,
            iconSize = resources.getDimension(R.dimen.title_bar_icon_size).toInt(),
            tintColor = ContextCompat.getColor(
                this,
                R.color.gold_yellow
            ).toInt()
        ).addMenuButton(
            iconResId = R.drawable.ic_reward,
            iconSize = resources.getDimension(R.dimen.title_bar_icon_size).toInt(),
            tintColor = ContextCompat.getColor(
                this,
                R.color.vibrant_orange
            ).toInt()
        ).setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

            override fun onIconBackClick(icon: AppCompatImageView) {
            }

            override fun onIconMenuClick(
                position: Int,
                icon: AppCompatImageView
            ) {
                if (position == 0) {
                    open(ARoutePath.ACTIVITY_GUESSING_RANK)
                } else {
                    open(ARoutePath.ACTIVITY_GUESSING_REWARD) {
                        withString(EXTRA_USER_ID, userId)
                        withString(EXTRA_TOKEN, token)
                    }
                }
            }
        })
        binding.ivEditNickname.setOnClickListener {
            showNicknameInputDialog()
        }
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@GuessingActivity)
            adapter = this@GuessingActivity.adapter
        }
        binding.swipeLayout.setOnSwipeListener(object : SwipeLayout.OnSwipeListener {
            override fun onRefresh(swipeLayout: SwipeLayout) {
                loadUserProfile()
                loadList()
                // Also refresh points
                // 也刷新积分
                binding.tvMyPoints.text =
                    getString(R.string.my_points_format, PointsManager.getTotalPoints())
                swipeLayout.refreshFinish(SwipeLayout.SUCCEED)
            }

            override fun onLoadMore(swipeLayout: SwipeLayout) {
            }
        })
    }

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
     * Shows nickname dialog.
     * 显示昵称对话框。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showNicknameInputDialog() {
        NicknameDialog(
            this,
            mBinding.tvGuessingUserId.text.toString()
        ) { nickname ->
            updateNickname(nickname)
        }.show()
    }

    /**
     * Updates nickname.
     * 更新昵称。
     * @param nickname nickname (String)
     * @param nickname 昵称（String）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateNickname(nickname: String) {
        net {
            val req = ReqGuessingNicknameSet(token, nickname)
            val resp = result(GuessingService::class) {
                setNickname(req.toRequestBody())
            }
            if (resp?.data == true) {
                mBinding.tvGuessingUserId.text = nickname
                showShortToast("设置成功")
            } else {
                showShortToast("设置失败")
            }
        }
    }

    /**
     * Loads profile.
     * 加载profile。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadUserProfile() {
        net {
            val req = ReqGuessingToken(token)
            val user = result(GuessingService::class) {
                getProfile(req.toRequestBody())
            }?.data
            val title = user?.nickname
                ?.ifEmpty { formatUserId(userId) }
                ?: formatUserId(userId)
            mBinding.tvGuessingUserId.text = title
        }
    }

    /**
     * Loads list.
     * 加载列表。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadList() {
        net {
            val req = ReqGuessingToken(token)
            val data = result(GuessingService::class) { getList(req.toRequestBody()) }?.data
            adapter.setList(data)
        }
    }

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_guessing
    }
}
