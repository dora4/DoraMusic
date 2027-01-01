/**
 * File: DrawCardActivity.kt
 * 文件：DrawCardActivity.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Gacha screen: shows probability disclosure, runs single and multi draws, updates gallery card state and backgrounds, and provides the card pack entry.
 * 职责：抽卡界面：展示概率说明、执行单抽/连抽逻辑、更新画廊抽卡状态与背景，并提供卡包入口。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.alibaba.android.arouter.facade.annotation.Route
import dora.BaseActivity
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.util.IntentUtils
import dora.util.SPUtils
import dora.util.StatusBarUtils
import dora.widget.DoraSingleButtonDialog
import dora.widget.DoraTitleBar
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.databinding.ActivityDrawCardBinding
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.ThemeSelector
import site.doramusic.app.achievement.data.AchievementDataSource
import site.doramusic.app.achievement.engine.AchievementEngine
import site.doramusic.app.achievement.event.AchieveEvent

/**
 * Gacha screen.
 * 抽卡界面。
 *
 * Gacha screen: shows probability disclosure, runs single and multi draws, updates gallery card state and backgrounds, and provides the card pack entry.
 * 抽卡界面：展示概率说明、执行单抽/连抽逻辑、更新画廊抽卡状态与背景，并提供卡包入口。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: galleryId, galleryName, getLayoutId, onGetExtras, onSetStatusBar, showProbabilityDialog, content, tipDialog.
 * 主要成员：galleryId、galleryName、getLayoutId、onGetExtras、onSetStatusBar、showProbabilityDialog、content、tipDialog。
 * Key behavior: Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_DRAW_CARD)
class DrawCardActivity : BaseActivity<ActivityDrawCardBinding>() {

    /**
     * gallery ID: used by getStringExtra; type String.
     * 图鉴 ID：被 getStringExtra 使用；类型为 String。
     */
    private lateinit var galleryId: String

    /**
     * gallery name: used by getStringExtra; type String.
     * 图鉴名称：被 getStringExtra 使用；类型为 String。
     */
    private lateinit var galleryName: String

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int = R.layout.activity_draw_card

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
        super.onGetExtras(action, bundle, intent)
        galleryId = IntentUtils.getStringExtra(intent, GALLERY_ID)
        galleryName = IntentUtils.getStringExtra(intent, GALLERY_NAME)
    }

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
     * Shows probability dialog.
     * 显示probability 对话框。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showProbabilityExplanationDialog() {
        val content = getString(R.string.probability_content)
        val tipDialog = DoraSingleButtonDialog(
            this@DrawCardActivity,
            listener = object : DoraSingleButtonDialog.DialogListener {
                override fun onButtonClick(eventType: String) {
                    // Single-button dialog, nothing extra needed here for now
                    // 单按钮弹窗，这里目前无需额外处理
                }
            }
        )
        tipDialog.show(EVENT_TYPE_SHOW_PROBABILITY_INFO, content) {
            themeColor(ThemeSelector.getThemeColor(this@DrawCardActivity))
        }
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityDrawCardBinding)
     * @param binding 绑定（ActivityDrawCardBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityDrawCardBinding) {
        binding.statusbarDrawCard.layoutParams = LinearLayout
            .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarDrawCard)
        ThemeSelector.applyViewThemeStyle(binding.titlebarDrawCard)
        binding.titlebarDrawCard.addMenuButton(
            R.drawable.ic_help_outline,
            resources.getDimension(R.dimen.title_bar_icon_size).toInt()
        ).setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

            override fun onIconBackClick(icon: AppCompatImageView) {}

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
                TrackAnalysis.report(
                    lifecycleScope,
                    EventType.EVENT_TYPE_SHOW_PROBABILITY,
                    mapOf("gallery_id" to galleryId)
                )
                showProbabilityExplanationDialog()
            }
        })
        binding.tvGalleryName.text = getString(R.string.gallery_name_format, galleryName)
        binding.tvMyPoints.text =
            getString(R.string.my_points_format, PointsManager.getTotalPoints())
        ThemeSelector.applyViewThemeStyle(binding.btnDrawCard)
        val gallery = Gallery(
            galleryId,
            listOf(
                // L (Legendary) legendary
                // L（Legendary）传说
                GalleryCard(number = 0, galleryId = galleryId, probability = CardRarity.L.probability),
                // U (Ultimate) ultimate
                // U（Ultimate）极品
                GalleryCard(number = 1, galleryId = galleryId, probability = CardRarity.U.probability),
                // SSR (Super Super Rare) ultra rare
                // SSR（Super Super Rare）超超稀有
                GalleryCard(number = 2, galleryId = galleryId, probability = CardRarity.SSR.probability),
                GalleryCard(number = 3, galleryId = galleryId, probability = CardRarity.SSR.probability),
                GalleryCard(number = 4, galleryId = galleryId, probability = CardRarity.SSR.probability),
                GalleryCard(number = 5, galleryId = galleryId, probability = CardRarity.SSR.probability),
                // SR (Super Rare) super rare
                // SR（Super Rare）超级稀有
                GalleryCard(number = 6, galleryId = galleryId, probability = CardRarity.SR.probability),
                GalleryCard(number = 7, galleryId = galleryId, probability = CardRarity.SR.probability),
                GalleryCard(number = 8, galleryId = galleryId, probability = CardRarity.SR.probability),
                GalleryCard(number = 9, galleryId = galleryId, probability = CardRarity.SR.probability),
                // R (Rare) rare
                // R（Rare） 稀有
                GalleryCard(number = 10, galleryId = galleryId, probability = CardRarity.R.probability),
                GalleryCard(number = 11, galleryId = galleryId, probability = CardRarity.R.probability),
                GalleryCard(number = 12, galleryId = galleryId, probability = CardRarity.R.probability),
                GalleryCard(number = 13, galleryId = galleryId, probability = CardRarity.R.probability),
                // P (Perfect) perfect
                // P（Perfect）完美
                GalleryCard(number = 14, galleryId = galleryId, probability = CardRarity.P.probability),
                GalleryCard(number = 15, galleryId = galleryId, probability = CardRarity.P.probability),
                GalleryCard(number = 16, galleryId = galleryId, probability = CardRarity.P.probability),
                GalleryCard(number = 17, galleryId = galleryId, probability = CardRarity.P.probability),
                // B (Boutique) boutique
                // B（Boutique）精品
                GalleryCard(number = 18, galleryId = galleryId, probability = CardRarity.B.probability),
                GalleryCard(number = 19, galleryId = galleryId, probability = CardRarity.B.probability),
                GalleryCard(number = 20, galleryId = galleryId, probability = CardRarity.B.probability),
                GalleryCard(number = 21, galleryId = galleryId, probability = CardRarity.B.probability),
                // E (Exceptional) exceptional
                // E（Exceptional）卓越
                GalleryCard(number = 22, galleryId = galleryId, probability = CardRarity.E.probability),
                GalleryCard(number = 23, galleryId = galleryId, probability = CardRarity.E.probability),
                GalleryCard(number = 24, galleryId = galleryId, probability = CardRarity.E.probability),
                GalleryCard(number = 25, galleryId = galleryId, probability = CardRarity.E.probability),
                // F (Fine) fine
                // F（Fine）精美
                GalleryCard(number = 26, galleryId = galleryId, probability = CardRarity.F.probability),
                GalleryCard(number = 27, galleryId = galleryId, probability = CardRarity.F.probability),
                GalleryCard(number = 28, galleryId = galleryId, probability = CardRarity.F.probability),
                GalleryCard(number = 29, galleryId = galleryId, probability = CardRarity.F.probability),
                // N1 (Normal) normal tier 1
                // N1（Normal） 一级普通
                GalleryCard(number = 30, galleryId = galleryId, probability = CardRarity.N1.probability),
                GalleryCard(number = 31, galleryId = galleryId, probability = CardRarity.N1.probability),
                GalleryCard(number = 32, galleryId = galleryId, probability = CardRarity.N1.probability),
                GalleryCard(number = 33, galleryId = galleryId, probability = CardRarity.N1.probability),
                // N2 (Normal) normal tier 2
                // N2（Normal） 二级普通
                GalleryCard(number = 34, galleryId = galleryId, probability = CardRarity.N2.probability),
                GalleryCard(number = 35, galleryId = galleryId, probability = CardRarity.N2.probability),
                GalleryCard(number = 36, galleryId = galleryId, probability = CardRarity.N2.probability),
                GalleryCard(number = 37, galleryId = galleryId, probability = CardRarity.N2.probability),
                // N3 (Normal) normal tier 3
                // N3（Normal） 三级普通
                GalleryCard(number = 38, galleryId = galleryId, probability = CardRarity.N3.probability),
                GalleryCard(number = 39, galleryId = galleryId, probability = CardRarity.N3.probability),
                GalleryCard(number = 40, galleryId = galleryId, probability = CardRarity.N3.probability),
                GalleryCard(number = 41, galleryId = galleryId, probability = CardRarity.N3.probability),
                // N4 (Normal) normal tier 4
                // N4（Normal） 四级普通
                GalleryCard(number = 42, galleryId = galleryId, probability = CardRarity.N4.probability),
                GalleryCard(number = 43, galleryId = galleryId, probability = CardRarity.N4.probability),
                GalleryCard(number = 44, galleryId = galleryId, probability = CardRarity.N4.probability),
                GalleryCard(number = 45, galleryId = galleryId, probability = CardRarity.N4.probability),
                // N5 (Normal) normal tier 5
                // N5（Normal） 五级普通
                GalleryCard(number = 46, galleryId = galleryId, probability = CardRarity.N5.probability),
                GalleryCard(number = 47, galleryId = galleryId, probability = CardRarity.N5.probability),
                GalleryCard(number = 48, galleryId = galleryId, probability = CardRarity.N5.probability),
                GalleryCard(number = 49, galleryId = galleryId, probability = CardRarity.N5.probability),
                // N6 (Normal) normal tier 6
                // N6（Normal） 六级普通
                GalleryCard(number = 50, galleryId = galleryId, probability = CardRarity.N6.probability),
                GalleryCard(number = 51, galleryId = galleryId, probability = CardRarity.N6.probability),
                GalleryCard(number = 52, galleryId = galleryId, probability = CardRarity.N6.probability),
                GalleryCard(number = 53, galleryId = galleryId, probability = CardRarity.N6.probability)
            )
        )

        val galleryCards = (53 downTo 0).map { number ->
            // Query the database to see whether it is already owned
            // 查询数据库，是否已经拥有
            val ownCard = DaoFactory.getDao(GalleryCard::class.java)
                .selectOne(
                    WhereBuilder.create()
                        .addWhereEqualTo("number", number)
                        .andWhereEqualTo("gallery_id", galleryId)
                )

            GalleryCard(
                number = number,
                galleryId = galleryId,
                // if the database already has it, mark it as drawn
                // 数据库中已存在则标记为已抽到
                isDrawn = ownCard != null,
                probability = 0.0
            )
        }.toMutableList()

        val adapter = GalleryCardAdapter(
            cards = galleryCards,
            // getBackImage here returns the front-side resource
            // 这里 getBackImage 返回正面资源
            getCardImage = { number -> getBackgroundImage(galleryId, number) },
            onCardDraw = { card, pokerView ->
            }
        )

        binding.recyclerView.layoutManager = GridLayoutManager(this, 6)
        binding.recyclerView.adapter = adapter
        binding.btnDrawCard.setOnClickListener {
            if (SPUtils.readBoolean(this@DrawCardActivity, galleryId)) {
                showShortToast(getString(R.string.collection_complete))
                return@setOnClickListener
            }
            val totalPoints = PointsManager.getTotalPoints()
            // Deduct points first
            // 先扣除积分
            if (totalPoints >= 10) {
                PointsManager.addPoints(PointsSource.GACHA.desc, -10)
                binding.tvMyPoints.text = getString(R.string.my_points_format, PointsManager.getTotalPoints())

            } else {
                showShortToast(getString(R.string.insufficient_points))
                return@setOnClickListener
            }
            // draw a random card
            // 随机抽取一张卡
            val card = gallery.drawCardIgnoreDrawn()
            if (card != null) {
                card.isDrawn = true

                // ===== achievement: gacha draws (counted per action, duplicates included, points already deducted) =====
                // ===== 成就：抽卡次数（按动作计，重复卡也计入，积分已扣） =====
                val ds = AchievementDataSource.get(this@DrawCardActivity)
                ds.onDraw(1)
                AchievementEngine.get(this@DrawCardActivity)
                    .onEvent(AchieveEvent.GALLERY_DRAW_COUNT, ds.totalDrawCount())

                val index = galleryCards.indexOfFirst { it.number == card.number }
                if (index != -1) {
                    val holder = binding.recyclerView.findViewHolderForAdapterPosition(index)
                    if (holder is GalleryCardAdapter.CardViewHolder) {
                        val pokerView = holder.pokerView
                        val isDrawn = galleryCards[index].isDrawn

                        if (isDrawn) {
                            // If already revealed, flip back before flipping out again
                            // 如果已经翻出过，先翻回去再翻出
                            // reset to the back
                            // 重置为背面
                            pokerView.reset()
                            // sets the front image
                            // 设置正面图片
                            pokerView.setBackImage(getBackgroundImage(galleryId, card.number))
                            // flip to the front
                            // 翻到正面
                            pokerView.flipCard()
                        } else {
                            // Flip out directly
                            // 直接翻出
                            pokerView.setBackImage(getBackgroundImage(galleryId, card.number))
                            pokerView.reset()
                            pokerView.flipCard()
                        }
                    }

                    // Mark as drawn
                    // 标记已抽
                    galleryCards[index].isDrawn = true

                    // Save to the database
                    // 保存到数据库
                    val ownCard = DaoFactory.getDao(GalleryCard::class.java)
                        .selectOne(
                            WhereBuilder.create()
                                .addWhereEqualTo("number", card.number)
                                .andWhereEqualTo("gallery_id", galleryId)
                        )
                    if (ownCard == null) {
                        DaoFactory.getDao(GalleryCard::class.java).insert(card)
                        val num = DaoFactory.getDao(GalleryCard::class.java).count(
                            WhereBuilder.create()
                                .addWhereEqualTo("gallery_id", galleryId)
                                .andWhereEqualTo("is_drawn", true)
                        )
                        // ===== achievement: completed cards per book (monotonic in DS, historical maximum) =====
                        // ===== 成就：单本已集齐张数（DS 内部只增不减，取历史最大值） =====
                        ds.setSingleGalleryCountThreshold(galleryId, num.toInt())
                        AchievementEngine.get(this@DrawCardActivity)
                            .onEvent(AchieveEvent.GALLERY_SINGLE_MAX, num)

                        if (num >= 54 && !SPUtils.readBoolean(this@DrawCardActivity, galleryId)) {
                            // Complete the gallery
                            // 完成图鉴
                            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_COMPLETE_GALLERY,
                                mapOf("gallery_id" to galleryId)
                            )
                            // Reads or writes user preferences for persistence
                            // 读写用户偏好设置以持久化配置
                            SPUtils.writeBoolean(this@DrawCardActivity, galleryId, true)

                            // ===== achievement: completed gallery books =====
                            // ===== 成就：图鉴集齐本数 =====
                            ds.onGalleryCompleted(1)
                            AchievementEngine.Companion.get(this@DrawCardActivity)
                                .onEvent(AchieveEvent.GALLERY_DONE_COUNT, galleryId)

                            showLongToast(getString(R.string.collection_complete))
                        }
                    }
                    adapter.notifyItemChanged(index)
                }
            } else {
                showShortToast(getString(R.string.you_already_own_this_card))
            }
        }
    }

    /**
     * Returns back image.
     * 返回back image。
     * @param galleryId gallery ID (String)
     * @param galleryId 图鉴 ID（String）
     * @param number number (Int)
     * @param number number 参数（类型 Int）
     * @return the resulting int
     * @return 返回int
     */
    private fun getBackgroundImage(galleryId: String, number: Int): Int {
        fun prefixFor(galleryId: String): String = when (galleryId) {
            AppConfig.GALLERY_RAIN_FOREST -> "rain_forest"
            AppConfig.GALLERY_DESERT -> "desert"
            AppConfig.GALLERY_CITY -> "city"
            AppConfig.GALLERY_COUNTRYSIDE -> "countryside"
            AppConfig.GALLERY_PLATEAU -> "plateau"
            AppConfig.GALLERY_BEACH -> "beach"
            AppConfig.GALLERY_GLACIER -> "glacier"
            AppConfig.GALLERY_MOUNTAIN -> "mountain"
            AppConfig.GALLERY_UNDERSEA -> "undersea"
            AppConfig.GALLERY_HIGHWAY -> "highway"
            else -> "unnamed"
        }
        val prefix = prefixFor(galleryId)
        return R.drawable::class.java.getField("${prefix}_${54 - number}").getInt(null)
    }

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * Gacha screen: shows probability disclosure, runs single and multi draws, updates gallery card state and backgrounds, and provides the card pack entry.
     * 抽卡界面：展示概率说明、执行单抽/连抽逻辑、更新画廊抽卡状态与背景，并提供卡包入口。
     * Main members: GALLERY_ID, GALLERY_NAME, EVENT_TYPE_SHOW_PROBABILITY_INFO.
     * 主要成员：GALLERY_ID、GALLERY_NAME、EVENT_TYPE_SHOW_PROBABILITY_INFO。
     */
    companion object {
        /**
         * gallery ID: immutable constant; initialized to "gallery_id".
         * 图鉴 ID：不可变常量；初始值为 "gallery_id"。
         */
        const val GALLERY_ID = "gallery_id"
        /**
         * gallery name: immutable constant; initialized to "gallery_name".
         * 图鉴名称：不可变常量；初始值为 "gallery_name"。
         */
        const val GALLERY_NAME = "gallery_name"

        /**
         * event type show probability info: immutable constant; initialized to "show_probability_info".
         * 事件类型显示 probability 信息：不可变常量；初始值为 "show_probability_info"。
         */
        const val EVENT_TYPE_SHOW_PROBABILITY_INFO = "show_probability_info"
    }
}