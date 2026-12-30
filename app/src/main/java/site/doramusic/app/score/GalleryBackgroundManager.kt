/**
 * File: GalleryBackgroundManager.kt
 * 文件：GalleryBackgroundManager.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Gacha gallery background manager: decides gallery completion unlocks, reads and selects gallery backgrounds, and migrates the legacy background field for users on v2.6.2 or earlier.
 * 职责：抽卡画廊背景管理器：判断图鉴集齐解锁状态、读取/选择画廊背景，并兼容 v2.6.2 及以前老用户的历史背景字段。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.content.Context
import androidx.annotation.DrawableRes
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import dora.util.SPUtils

/**
 * Gacha gallery background manager.
 * 抽卡画廊背景管理器。
 *
 * Gacha gallery background manager: decides gallery completion unlocks, reads and selects gallery backgrounds, and migrates the legacy background field for users on v2.6.2 or earlier.
 * 抽卡画廊背景管理器：判断图鉴集齐解锁状态、读取/选择画廊背景，并兼容 v2.6.2 及以前老用户的历史背景字段。
 * Annotations: @Deprecated.
 * 注解：@Deprecated。
 * Main members: KEY_SELECTED_GALLERY_BACKGROUND, galleryId, nameRes, backgroundRes, backgrounds, isUnlocked.
 * 主要成员：KEY_SELECTED_GALLERY_BACKGROUND、galleryId、nameRes、backgroundRes、backgrounds、isUnlocked。
 * Key behavior: Updates views or list rendering.
 * 关键行为：更新视图或列表渲染。
 */
@Deprecated("逐步迁移到PlayerBgFactory.createGalleryBackgrounds")
object GalleryBackgroundManager {

    /**
     * Kept for backward compatibility with users who completed the gallery on v2.6.2 or earlier; the field is removed in later versions.
     * 保留此属性的原因是，兼容v2.6.2及以前就获得完整图鉴的老用户，后期版本移除此字段。
     */
    const val KEY_SELECTED_GALLERY_BACKGROUND = "selected_gallery_background"

    /**
     * Background — Core logic / engine.
     * Background — 核心逻辑 / 引擎。
     * Gacha gallery background manager: decides gallery completion unlocks, reads and selects gallery backgrounds, and migrates the legacy background field for users on v2.6.2 or earlier.
     * 抽卡画廊背景管理器：判断图鉴集齐解锁状态、读取/选择画廊背景，并兼容 v2.6.2 及以前老用户的历史背景字段。
     * Annotations: @DrawableRes.
     * 注解：@DrawableRes。
     * Main members: galleryId, nameRes, backgroundRes.
     * 主要成员：galleryId、nameRes、backgroundRes。
     * Key behavior: Updates views or list rendering.
     * 关键行为：更新视图或列表渲染。
     */
    data class Background(
        val galleryId: String?,
        val nameRes: Int,
        @DrawableRes val backgroundRes: Int
    )

    /**
     * Holds the current backgrounds.
     * 保存当前的backgrounds。
     */
    val backgrounds = listOf(
//        Background(
//            galleryId = null,
//            nameRes = R.string.background_default,
//            backgroundRes = R.drawable.bg_default
//        ),
        Background(
            galleryId = AppConfig.GALLERY_RAIN_FOREST,
            nameRes = R.string.rain_forest,
            backgroundRes = R.drawable.bg_rain_forest
        ),
        Background(
            galleryId = AppConfig.GALLERY_GLACIER,
            nameRes = R.string.glacier,
            backgroundRes = R.drawable.bg_glacier
        ),
//        Background(
//            galleryId = AppConfig.GALLERY_DESERT,
//            nameRes = R.string.desert,
//            backgroundRes = R.drawable.bg_desert
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_CITY,
//            nameRes = R.string.city,
//            backgroundRes = R.drawable.bg_city
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_COUNTRYSIDE,
//            nameRes = R.string.countryside,
//            backgroundRes = R.drawable.bg_countryside
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_PLATEAU,
//            nameRes = R.string.plateau,
//            backgroundRes = R.drawable.bg_plateau
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_BEACH,
//            nameRes = R.string.beach,
//            backgroundRes = R.drawable.bg_beach
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_MOUNTAIN,
//            nameRes = R.string.mountain,
//            backgroundRes = R.drawable.bg_mountain
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_UNDERSEA,
//            nameRes = R.string.undersea,
//            backgroundRes = R.drawable.bg_undersea
//        ),
//        Background(
//            galleryId = AppConfig.GALLERY_HIGHWAY,
//            nameRes = R.string.highway,
//            backgroundRes = R.drawable.bg_highway
//        )
    )

    /**
     * Checks whether unlocked.
     * 判断是否已解锁。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param background background (Background)
     * @param background 背景（Background）
     * @return true when unlocked holds
     * @return 当已解锁成立时为 true
     */
    fun isUnlocked(
        context: Context,
        background: Background
    ): Boolean {
        val galleryId = background.galleryId ?: return true
        return SPUtils.readBoolean(context, galleryId)
    }

    /**
     * Returns selected background.
     * 返回选中的背景。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting background, or null when unavailable
     * @return 返回背景，不可用时为 null
     */
    fun getSelectedBackgroundItem(context: Context): Background? {
        val galleryId = SPUtils.readString(
            context,
            KEY_SELECTED_GALLERY_BACKGROUND,
            ""
        )
        return backgrounds.firstOrNull {
            it.galleryId == galleryId
        }
    }

    /**
     * Selects background.
     * 选择背景。
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param background background (Background)
     * @param background 背景（Background）
     */
    fun selectBackground(
        context: Context,
        background: Background
    ) {
        if (!isUnlocked(context, background)) {
            return
        }
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeString(
            context,
            KEY_SELECTED_GALLERY_BACKGROUND,
            background.galleryId ?: ""
        )
    }
}