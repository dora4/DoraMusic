/**
 * File: DonationActivity.kt
 * 文件：DonationActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Donation and thank-you page: lists donation records permanently stored on-chain.
 * 职责：捐赠与感谢信页面：展示永久存证于区块链的捐赠记录列表。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.alibaba.android.arouter.facade.annotation.Route

import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.util.StatusBarUtils

import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_PENDING
import site.doramusic.app.conf.AppConfig.Companion.COLUMN_TIMESTAMP
import site.doramusic.app.databinding.ActivityDonationBinding
import site.doramusic.app.model.Donation
import site.doramusic.app.ui.adapter.DonationAdapter
import site.doramusic.app.util.ThemeSelector

/**
 * Thank-you notes and donation records. Even if app data is wiped, donation records stay permanently on-chain.
 * 感谢信和捐赠记录。就算清除了数据，捐赠记录也会永久在区块链上存证。
 *
 * Donation and thank-you page: lists donation records permanently stored on-chain.
 * 捐赠与感谢信页面：展示永久存证于区块链的捐赠记录列表。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: adapter, getLayoutId, onSetStatusBar, initData.
 * 主要成员：adapter、getLayoutId、onSetStatusBar、initData。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Route(path = ARoutePath.ACTIVITY_DONATION)
class DonationActivity : BaseSkinActivity<ActivityDonationBinding>() {

    /**
     * adapter: used by setList, getDao, select; initialized to DonationAdapter(); type DonationAdapter.
     * 适配器：被 setList、getDao、select 使用；初始值为 DonationAdapter()；类型为 DonationAdapter。
     */
    private val adapter: DonationAdapter = DonationAdapter()

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_donation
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
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityDonationBinding)
     * @param binding 绑定（ActivityDonationBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityDonationBinding) {
        binding.statusbarDonation.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight()
        )
        ThemeSelector.applyViewThemeStyle(binding.statusbarDonation)
        ThemeSelector.applyViewThemeStyle(binding.titlebarDonation)
        adapter.setList(DaoFactory.getDao(Donation::class.java).select(
            QueryBuilder.create().where(
                WhereBuilder.create().addWhereEqualTo(COLUMN_PENDING, true)
            ).orderBy("-$COLUMN_TIMESTAMP"))
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this,
            LinearLayoutManager.VERTICAL, false)
        binding.recyclerView.itemAnimator = DefaultItemAnimator()
        binding.recyclerView.adapter = adapter
    }
}