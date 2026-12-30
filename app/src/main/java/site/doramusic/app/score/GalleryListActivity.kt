/**
 * File: GalleryListActivity.kt
 * 文件：GalleryListActivity.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Gallery list page: shows card packs per major version with drawn counts, and refreshes progress when returning from the gacha screen.
 * 职责：图鉴列表页：按大版本展示卡包与每本已抽张数，接收抽卡页返回并刷新进度。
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
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.alibaba.android.arouter.facade.annotation.Route

import dora.BaseActivity

import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.util.StatusBarUtils
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.databinding.ActivityGalleryListBinding
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.ThemeSelector

/**
 * Gallery list, updated with each major release.
 * 图鉴列表，每个大版本更新。
 *
 * Gallery list page: shows card packs per major version with drawn counts, and refreshes progress when returning from the gacha screen.
 * 图鉴列表页：按大版本展示卡包与每本已抽张数，接收抽卡页返回并刷新进度。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: adapter, getLayoutId, onSetStatusBar, initData, intent, onActivityResult, getCardPacks, galleryIds.
 * 主要成员：adapter、getLayoutId、onSetStatusBar、initData、intent、onActivityResult、getCardPacks、galleryIds。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Navigates to another component or binds a system service; Talks to the system or other components via Intent or broadcast.
 * 关键行为：通过协程/调度器执行，避免占用主线程；跳转到其他组件或绑定系统服务；通过 Intent 或广播与系统及其他组件通信。
 */
@Route(path = ARoutePath.ACTIVITY_GALLERY_LIST)
class GalleryListActivity : BaseActivity<ActivityGalleryListBinding>() {

    /**
     * adapter: used by setList; type CardPackAdapter.
     * 适配器：被 setList 使用；类型为 CardPackAdapter。
     */
    private lateinit var adapter: CardPackAdapter

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int = R.layout.activity_gallery_list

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
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityGalleryListBinding)
     * @param binding 绑定（ActivityGalleryListBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityGalleryListBinding) {
        binding.statusbarGalleryList.layoutParams = LinearLayout
            .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarGalleryList)
        ThemeSelector.applyViewThemeStyle(binding.titlebarGalleryList)
        binding.recyclerView.layoutManager = GridLayoutManager(this, 2)
        adapter = CardPackAdapter(getCardPacks()) { pack ->
            TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_WANNA_DRAW_CARD,
                mapOf("gallery_id" to pack.id)
            )
            val intent = Intent(this, DrawCardActivity::class.java)
            intent.putExtra(DrawCardActivity.GALLERY_ID, pack.id)
            intent.putExtra(DrawCardActivity.GALLERY_NAME, pack.name)
            startActivityForResult(intent, AppConfig.REQUEST_CODE_DRAW_CARD)
        }
        binding.recyclerView.adapter = adapter
    }

    /**
     * Callback for activity result.
     * 页面结果的回调。
     * Notes:
     * 说明：
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @param requestCode request code (Int)
     * @param requestCode 请求代码（Int）
     * @param resultCode result code (Int)
     * @param resultCode 结果代码（Int）
     * @param data payload data
     * @param data 载荷数据
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AppConfig.REQUEST_CODE_DRAW_CARD) {
            // Refresh each pack's drawn count after the gacha returns
            // 抽卡返回后刷新每个卡牌包的已抽数量
            adapter.setList(getCardPacks())
        }
    }

    /**
     * Get the card pack list and drawn counts
     * 获取卡包列表与已抽取次数
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting list card pack
     * @return 返回list<card pack>
     */
    private fun getCardPacks(): List<CardPack> {
        // Newly added card packs go first
        // 新加的卡包排在最前面
        val galleryIds = listOf(
            AppConfig.GALLERY_RAIN_FOREST to getString(R.string.rain_forest),
            AppConfig.GALLERY_GLACIER to getString(R.string.glacier),
//            AppConfig.GALLERY_DESERT to "Desert",
// AppConfig.GALLERY_DESERT to "沙漠",
//            AppConfig.GALLERY_CITY to "City",
// AppConfig.GALLERY_CITY to "都市",
//            AppConfig.GALLERY_COUNTRYSIDE to "Countryside",
// AppConfig.GALLERY_COUNTRYSIDE to "田园",
//            AppConfig.GALLERY_PLATEAU to "Plateau",
// AppConfig.GALLERY_PLATEAU to "高原",
//            AppConfig.GALLERY_BEACH to "Beach",
// AppConfig.GALLERY_BEACH to "海滩",
//            AppConfig.GALLERY_MOUNTAIN to "Mountain",
// AppConfig.GALLERY_MOUNTAIN to "山地",
//            AppConfig.GALLERY_UNDERSEA to "Undersea",
// AppConfig.GALLERY_UNDERSEA to "海底",
//            AppConfig.GALLERY_HIGHWAY to "Highway"
// AppConfig.GALLERY_HIGHWAY to "公路"
        ).reversed()

        return galleryIds.map { (id, name) ->
            CardPack(
                id = id,
                name = name,
                drawableRes = when (id) {
                    AppConfig.GALLERY_RAIN_FOREST -> R.drawable.bg_rain_forest
                    AppConfig.GALLERY_GLACIER -> R.drawable.bg_glacier
//                    AppConfig.GALLERY_DESERT -> R.drawable.bg_desert
//                    AppConfig.GALLERY_CITY -> R.drawable.bg_city
//                    AppConfig.GALLERY_COUNTRYSIDE -> R.drawable.bg_countryside
//                    AppConfig.GALLERY_PLATEAU -> R.drawable.bg_plateau
//                    AppConfig.GALLERY_BEACH -> R.drawable.bg_beach
//                    AppConfig.GALLERY_MOUNTAIN -> R.drawable.bg_mountain
//                    AppConfig.GALLERY_UNDERSEA -> R.drawable.bg_undersea
//                    AppConfig.GALLERY_HIGHWAY -> R.drawable.bg_highway
                    else -> R.drawable.bg_rain_forest
                },
                ownNum = DaoFactory.getDao(GalleryCard::class.java).count(
                    WhereBuilder.create().addWhereEqualTo("gallery_id", id)
                        .andWhereEqualTo("is_drawn", true)
                ).toInt()
            )
        }
    }
}
