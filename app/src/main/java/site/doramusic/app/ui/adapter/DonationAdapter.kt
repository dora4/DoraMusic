/**
 * File: DonationAdapter.kt
 * 文件：DonationAdapter.kt
 * Package: site.doramusic.app.ui.adapter
 * 包名：site.doramusic.app.ui.adapter
 * Responsibility: Donation record list adapter rendering donor, amount and timestamp.
 * 职责：捐赠记录列表适配器，渲染捐赠人、金额与时间。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.adapter

import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import dora.widget.DoraCouponView
import site.doramusic.app.R
import site.doramusic.app.model.Donation
import site.doramusic.app.util.ThemeSelector
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Donation records.
 * 捐赠记录。
 *
 * Donation record list adapter rendering donor, amount and timestamp.
 * 捐赠记录列表适配器，渲染捐赠人、金额与时间。
 * Main members: dateFormat, decimalFormat, convert, formattedTime, formattedAmount, cvDonation, skinThemeColor.
 * 主要成员：dateFormat、decimalFormat、convert、formattedTime、formattedAmount、cvDonation、skinThemeColor。
 */
class DonationAdapter : BaseQuickAdapter<Donation, BaseViewHolder>(R.layout.item_donation) {

    /**
     * date format: used by getDefault, format.
     * date 格式化：被 getDefault、format 使用。
     */
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    /**
     * decimal format: used by format; initialized to DecimalFormat("#.########").
     * decimal 格式化：被 format 使用；初始值为 DecimalFormat("#.########")。
     */
    private val decimalFormat = DecimalFormat("#.########") // at most 8 decimal places, optional

    /**
     * Converts the target.
     * 转换目标。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (Donation)
     * @param item 条目（Donation）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(holder: BaseViewHolder, item: Donation) {
        val formattedTime = dateFormat.format(Date(item.timestamp))
        val formattedAmount = decimalFormat.format(item.tokenAmount)
        val cvDonation = holder.getView<DoraCouponView>(R.id.cv_donation)
        cvDonation.setCouponTitle("$formattedAmount POL")
        cvDonation.setCouponContent(
            context.getString(
                R.string.donation_detail,
                formattedTime,
                item.transactionHash
            ))
        val skinThemeColor = ThemeSelector.getThemeColor(context)
        cvDonation.setCouponBgColor(skinThemeColor)
    }
}
