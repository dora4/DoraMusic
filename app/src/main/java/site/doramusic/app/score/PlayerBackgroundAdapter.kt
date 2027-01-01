/**
 * File: PlayerBackgroundAdapter.kt
 * 文件：PlayerBackgroundAdapter.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Player background selection adapter: renders background entries, applies the listening-minutes unlock threshold for system backgrounds, sets the selected state and frees image resources.
 * 职责：播放器背景选择适配器：渲染各背景条目、按听歌分钟判定系统背景解锁门槛、设置选中态并释放图片资源。
 * Role: List adapter
 * 角色：列表适配器
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.chad.library.adapter.base.BaseQuickAdapter
import com.chad.library.adapter.base.viewholder.BaseViewHolder
import dora.util.RxBus
import dora.util.SPUtils
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import site.doramusic.app.R
import site.doramusic.app.event.PlayerBackgroundChangedEvent
import site.doramusic.app.util.MusicTimer

/**
 * PlayerBackgroundAdapter — List adapter.
 * PlayerBackgroundAdapter — 列表适配器。
 * Player background selection adapter: renders background entries, applies the listening-minutes unlock threshold for system backgrounds, sets the selected state and frees image resources.
 * 播放器背景选择适配器：渲染各背景条目、按听歌分钟判定系统背景解锁门槛、设置选中态并释放图片资源。
 * Main members: selectedBackground, disposable, newId, convert, itemView, context, ivBackground, tvName.
 * 主要成员：selectedBackground、disposable、newId、convert、itemView、context、ivBackground、tvName。
 * Key behavior: Reads or writes persisted preferences.
 * 关键行为：读写本地持久化偏好设置。
 */
class PlayerBackgroundAdapter(
    context: Context,
    backgrounds: MutableList<PlayerBackground>
) : BaseQuickAdapter<PlayerBackground, BaseViewHolder>(
    R.layout.item_player_background,
    backgrounds
) {

    /**
     * selected background: used by getSelectedBgId; initialized to PlayerBgManager.getSelectedBgId(context); type String.
     * 选中的背景：被 getSelectedBgId 使用；初始值为 PlayerBgManager.getSelectedBgId(context)；类型为 String。
     */
    private var selectedBackground: String = PlayerBgManager.getSelectedBackgroundId(context)

    /**
     * disposable: used by getInstance; initialized to null; type Disposable?.
     * disposable：被 getInstance 使用；初始值为 null；类型为 Disposable?。
     */
    private var disposable: Disposable? = null

    init {
        disposable = RxBus.getInstance()
            .toObservable(PlayerBackgroundChangedEvent::class.java)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe {
                val newId = PlayerBgManager.getSelectedBackgroundId(context)
                setSelectedBackgroundItem(newId)
            }
    }

    /**
     * Converts the target.
     * 转换目标。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @param holder holder (BaseViewHolder)
     * @param holder ViewHolder 参数（类型 BaseViewHolder）
     * @param item item (PlayerBackground)
     * @param item 条目（PlayerBackground）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun convert(
        holder: BaseViewHolder,
        item: PlayerBackground
    ) {
        val itemView = holder.itemView
        val context = itemView.context
        val ivBackground = itemView.findViewById<ImageView>(R.id.ivBackground)
        val tvName = itemView.findViewById<TextView>(R.id.tvName)
        val ivLock = itemView.findViewById<ImageView>(R.id.ivLock)
        val tvStatus = itemView.findViewById<TextView>(R.id.tvStatus)
        val flBackgroundDisplay = itemView.findViewById<FrameLayout>(R.id.flBackgroundDisplay)
        val tvSelected = itemView.findViewById<TextView>(R.id.tvSelected)
        val totalMinutes = SPUtils.readInteger(context, MusicTimer.KEY_TOTAL_PLAY_MINUTES, 0)
        val requireMinutes = getSystemBgRequireMinutes(item.id)
        val unlocked = when (item.bgType) {
            PlayerBackground.BACKGROUND_TYPE_SYSTEM -> {
                totalMinutes >= requireMinutes
            }
            PlayerBackground.BACKGROUND_TYPE_MALL,
            PlayerBackground.BACKGROUND_TYPE_GALLERY -> {
                // Reads or writes user preferences for persistence
                // 读写用户偏好设置以持久化配置
                SPUtils.readBoolean(context, item.id)
            }
            else -> false
        }
        if (item.imageRes != 0) {
            ivBackground.visibility = View.VISIBLE
            ivBackground.setImageResource(item.imageRes)
        } else {
            ivBackground.visibility = View.GONE
        }
        tvName.text = item.name
        if (unlocked) {
            ivLock.visibility = View.GONE
            tvStatus.visibility = View.VISIBLE
            flBackgroundDisplay.alpha = 1f
            tvStatus.text = context.getString(R.string.background_available)
        } else {
            ivLock.visibility = View.VISIBLE
            tvStatus.visibility = View.VISIBLE
            flBackgroundDisplay.alpha = 0.6f
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (item.bgType) {
                PlayerBackground.BACKGROUND_TYPE_MALL -> {
                    tvStatus.text = context.getString(R.string.bg_mall_cost_format, item.price)
                }
                PlayerBackground.BACKGROUND_TYPE_SYSTEM -> {
                    tvStatus.text = context.getString(R.string.bg_system_unlock_rule, requireMinutes)
                }
                else -> {
                    tvStatus.text = context.getString(R.string.background_locked)
                }
            }
        }
        tvSelected.visibility = if (selectedBackground == item.id) View.VISIBLE else View.GONE
    }

    /**
     * Returns system background require minutes.
     * 返回system 背景 require minutes。
     * @param bgId background ID (String)
     * @param bgId 背景 ID（String）
     * @return the resulting int
     * @return 返回int
     */
    private fun getSystemBgRequireMinutes(bgId: String): Int {
        return when (bgId) {
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_1 -> 1
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_2 -> 10
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_3 -> 60
            PlayerBgFactory.PlayerBgId.SYSTEM_BACKGROUND_4 -> 120
            else -> Int.MAX_VALUE
        }
    }

    /**
     * Sets selected background.
     * 设置选中的背景。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     */
    fun setSelectedBackgroundItem(id: String) {
        if (selectedBackground == id) return
        val oldSelected = selectedBackground
        selectedBackground = id
        val oldIndex = data.indexOfFirst { it.id == oldSelected }
        val newIndex = data.indexOfFirst { it.id == selectedBackground }
        if (oldIndex != -1) notifyItemChanged(oldIndex)
        if (newIndex != -1) notifyItemChanged(newIndex)
    }

    /**
     * Disposes the target.
     * 释放目标。
     */
    fun dispose() {
        disposable?.dispose()
    }
}
