/**
 * File: ColorPickerActivity.kt
 * 文件：ColorPickerActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Skin color picker page: offers ColorData presets and a custom color, writing the choice to preferences and triggering the skin change.
 * 职责：换肤颜色选择页：提供 ColorData 预设与自定义颜色，选择后写入偏好并触发换肤。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.RelativeLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.alibaba.android.arouter.facade.annotation.Route
import dora.firebase.SpmUtils.spmSelectContent
import dora.skin.SkinManager
import dora.util.RxBus
import dora.util.StatusBarUtils
import dora.widget.DoraTitleBar
import site.doramusic.app.R
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityColorPickerBinding
import site.doramusic.app.event.ChangeSkinEvent
import site.doramusic.app.event.RefreshHomeItemEvent
import site.doramusic.app.ui.adapter.ColorAdapter
import site.doramusic.app.util.PrefsManager
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.lifecycleScope
import dora.widget.colorpicker.listener.OnColorSelectListener
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.ThemeSelector

/**
 * Skin screen, choose a color.
 * 换肤界面，选择颜色。
 *
 * Skin color picker page: offers ColorData presets and a custom color, writing the choice to preferences and triggering the skin change.
 * 换肤颜色选择页：提供 ColorData 预设与自定义颜色，选择后写入偏好并触发换肤。
 * Annotations: @Route.
 * 注解：@Route。
 * Main members: colorDrawable, colorAdapter, colors, prefsManager, customColor, selectColor, colorName, backgroundDrawable.
 * 主要成员：colorDrawable、colorAdapter、colors、prefsManager、customColor、selectColor、colorName、backgroundDrawable。
 * Key behavior: Reads or writes persisted preferences; Updates views or list rendering.
 * 关键行为：读写本地持久化偏好设置；更新视图或列表渲染。
 */
@Route(path = ARoutePath.ACTIVITY_COLOR_PICKER)
class ColorPickerActivity : BaseSkinActivity<ActivityColorPickerBinding>() {

    /**
     * color drawable: type ColorDrawable.
     * 颜色 drawable：类型为 ColorDrawable。
     */
    private lateinit var colorDrawable: ColorDrawable

    /**
     * color adapter: type ColorAdapter.
     * 颜色适配器：类型为 ColorAdapter。
     */
    private lateinit var colorAdapter: ColorAdapter

    /**
     * colors: initialized to arrayListOf(); type MutableList<ColorData>.
     * colors：初始值为 arrayListOf()；类型为 MutableList<ColorData>。
     */
    private var colors: MutableList<ColorData> = arrayListOf()

    /**
     * preferences manager: used by saveSkinColor, getSkinType, getSkinColor; type PrefsManager.
     * 偏好设置管理器：被 saveSkinColor、getSkinType、getSkinColor 使用；类型为 PrefsManager。
     */
    private lateinit var prefsManager: PrefsManager

    /**
     * custom color: used by setTint; type ColorData.
     * custom 颜色：被 setTint 使用；类型为 ColorData。
     */
    private lateinit var customColor: ColorData

    /**
     * select color: used by saveSkinColor, getColor, getSkinColor, setTint; initialized to Color.BLACK; type Int.
     * 选择颜色：被 saveSkinColor、getColor、getSkinColor、setTint 使用；初始值为 Color.BLACK；类型为 Int。
     */
    private var selectColor: Int = Color.BLACK

    /**
     * ColorData — Data model.
     * ColorData — 数据模型。
     * Skin color picker page: offers ColorData presets and a custom color, writing the choice to preferences and triggering the skin change.
     * 换肤颜色选择页：提供 ColorData 预设与自定义颜色，选择后写入偏好并触发换肤。
     * Main members: colorName, backgroundDrawable, backgroundColor.
     * 主要成员：colorName、backgroundDrawable、backgroundColor。
     * Key behavior: Updates views or list rendering.
     * 关键行为：更新视图或列表渲染。
     */
    data class ColorData(val colorName: String, val backgroundDrawable: Drawable? = null, val backgroundColor: Int)

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.activity_color_picker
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
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (ActivityColorPickerBinding)
     * @param binding 绑定（ActivityColorPickerBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(savedInstanceState: Bundle?, binding: ActivityColorPickerBinding) {
        binding.statusbarColorPicker.layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            StatusBarUtils.getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(binding.statusbarColorPicker)
        ThemeSelector.applyViewThemeStyle(binding.titlebarColorPicker)
        binding.titlebarColorPicker.addMenuButton(R.drawable.ic_save,
            resources.getDimension(R.dimen.title_bar_icon_size).toInt())
        binding.titlebarColorPicker.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

            override fun onIconBackClick(icon: AppCompatImageView) {
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
                if (position == 0) {
                    spmSelectContent("换肤")
                    if (colorAdapter.selectedPosition == 0) {
                        prefsManager.saveSkinColor(selectColor)
                    }
                    changeSkin()
                }
            }
        })
        prefsManager = PrefsManager(this)
        selectColor = ContextCompat.getColor(this, R.color.skin_theme_color_cyan)
        if (prefsManager.getSkinType() == 0) {
            selectColor = prefsManager.getSkinColor()
        }
        customColor = ColorData(
            ContextCompat.getString(this, R.string.color_name_custom), getDrawable(R.drawable.shape_color_default),
            ContextCompat.getColor(this, R.color.skin_theme_color_cyan))
        customColor.backgroundDrawable?.setTint(selectColor)
        colors = mutableListOf(
            customColor,
            ColorData(
                ContextCompat.getString(this, R.string.color_name_cyan), getDrawable(R.drawable.shape_color_cyan),
                ContextCompat.getColor(this, R.color.skin_theme_color_cyan)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_orange), getDrawable(R.drawable.shape_color_orange),
                ContextCompat.getColor(this, R.color.skin_theme_color_orange)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_black), getDrawable(R.drawable.shape_color_black),
                ContextCompat.getColor(this, R.color.skin_theme_color_black)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_green), getDrawable(R.drawable.shape_color_green),
                ContextCompat.getColor(this, R.color.skin_theme_color_green)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_red), getDrawable(R.drawable.shape_color_red),
                ContextCompat.getColor(this, R.color.skin_theme_color_red)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_blue), getDrawable(R.drawable.shape_color_blue),
                ContextCompat.getColor(this, R.color.skin_theme_color_blue)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_purple), getDrawable(R.drawable.shape_color_purple),
                ContextCompat.getColor(this, R.color.skin_theme_color_purple)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_yellow), getDrawable(R.drawable.shape_color_yellow),
                ContextCompat.getColor(this, R.color.skin_theme_color_yellow)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_pink), getDrawable(R.drawable.shape_color_pink),
                ContextCompat.getColor(this, R.color.skin_theme_color_pink)),
            ColorData(
                ContextCompat.getString(this, R.string.color_name_gold), getDrawable(R.drawable.shape_color_gold),
                ContextCompat.getColor(this, R.color.skin_theme_color_gold))
            )
        colorAdapter = ColorAdapter()
        colorAdapter.setList(colors)
        binding.rvColorPicker.layoutManager = LinearLayoutManager(this,
            LinearLayoutManager.HORIZONTAL, false)
        binding.rvColorPicker.itemAnimator = DefaultItemAnimator()
        binding.rvColorPicker.adapter = colorAdapter
        colorAdapter.selectedPosition = prefsManager.getSkinType()
        val skinThemeColor = ThemeSelector.getThemeColor(this)
        colorDrawable = skinThemeColor.toDrawable()
        colorAdapter.setOnItemClickListener { _, _, position ->
            // preset color
            // 预设颜色
            if (position > 0) {
                val color = colors[position].backgroundColor
                colorDrawable.color = color
                // Preview
                // 预览
                mBinding.statusbarColorPicker.setBackgroundColor(color)
                mBinding.titlebarColorPicker.setBackgroundColor(color)
            // custom color
            // 自定义颜色
            } else {
                // Preview
                // 预览
                mBinding.statusbarColorPicker.setBackgroundColor(selectColor)
                mBinding.titlebarColorPicker.setBackgroundColor(selectColor)
            }
            colorAdapter.selectedPosition = position
            colorAdapter.notifyDataSetChanged()
        }
        binding.colorRingView.setOnColorSelectListener(object : OnColorSelectListener {

            override fun onColorSelecting(color: Int) {
            }

            override fun onColorSelected(color: Int) {
                selectColor = color
                customColor.backgroundDrawable?.setTint(color)
                colorAdapter.setData(0, customColor)
                colorAdapter.notifyDataSetChanged()
                // If it is already the selected custom color, preview it
                // 如果当前就是选中的自定义颜色，预览
                if (colorAdapter.selectedPosition == 0) {
                    mBinding.statusbarColorPicker.setBackgroundColor(selectColor)
                    mBinding.titlebarColorPicker.setBackgroundColor(selectColor)
                }
            }
        })
    }
    
    /**
     * Change the skin.
     * 更换皮肤。
     *
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @return the resulting fun
     * @return 返回函数
     */
//    @TimeTrace
    private fun changeSkin() {
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (colorAdapter.selectedPosition) {
            0 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "custom",
                        "select_color" to selectColor
                    )
                )
                prefsManager.saveSkinType(0)
                SkinManager.changeSkin("custom")
            }
            1 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "cyan"
                    )
                )
                prefsManager.saveSkinType(1)
                SkinManager.changeSkin("cyan")
            }
            2 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "orange"
                    )
                )
                prefsManager.saveSkinType(2)
                SkinManager.changeSkin("orange")
            }
            3 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "black"
                    )
                )
                prefsManager.saveSkinType(3)
                SkinManager.changeSkin("black")
            }
            4 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "green"
                    )
                )
                prefsManager.saveSkinType(4)
                SkinManager.changeSkin("green")
            }
            5 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "red"
                    )
                )
                prefsManager.saveSkinType(5)
                SkinManager.changeSkin("red")
            }
            6 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "blue"
                    )
                )
                prefsManager.saveSkinType(6)
                SkinManager.changeSkin("blue")
            }
            7 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "purple"
                    )
                )
                prefsManager.saveSkinType(7)
                SkinManager.changeSkin("purple")
            }
            8 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "yellow"
                    )
                )
                prefsManager.saveSkinType(8)
                SkinManager.changeSkin("yellow")
            }
            9 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "pink"
                    )
                )
                prefsManager.saveSkinType(9)
                SkinManager.changeSkin("pink")
            }
            10 -> {
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_CHANGE_SKIN,
                    mapOf(
                        "skin_type" to "system",
                        "color" to "gold"
                    )
                )
                prefsManager.saveSkinType(10)
                SkinManager.changeSkin("gold")
            }
        }
        RxBus.getInstance().post(RefreshHomeItemEvent())
        RxBus.getInstance().post(ChangeSkinEvent())
        ThemeSelector.applyViewThemeStyle(mBinding.statusbarColorPicker)
        ThemeSelector.applyViewThemeStyle(mBinding.titlebarColorPicker)
        AchHelper.onThemeChanged(this)
        finish()
    }
}
