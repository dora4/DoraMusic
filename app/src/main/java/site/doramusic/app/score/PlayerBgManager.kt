/**
 * File: PlayerBgManager.kt
 * 文件：PlayerBgManager.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Global player background manager: holds the shared background data source so the adapter and player query consistently, reads and writes the selected background and migrates the legacy default key.
 * 职责：播放器背景全局管理器：持有全局背景数据源供 Adapter 与播放器查询一致，读写选中背景并兼容老用户 default 键迁移。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.content.Context
import dora.util.SPUtils
import dora.util.RxBus
import site.doramusic.app.event.PlayerBackgroundChangedEvent

/**
 * PlayerBgManager — Core logic / engine.
 * PlayerBgManager — 核心逻辑 / 引擎。
 * Global player background manager: holds the shared background data source so the adapter and player query consistently, reads and writes the selected background and migrates the legacy default key.
 * 播放器背景全局管理器：持有全局背景数据源供 Adapter 与播放器查询一致，读写选中背景并兼容老用户 default 键迁移。
 * Main members: KEY_SELECTED_BACKGROUND, KEY_OLD_GALLERY_BACKGROUND, DEFAULT_BACKGROUND, allBgList, getSelectedBgId, newSelected, oldGalleryId, selectBg.
 * 主要成员：KEY_SELECTED_BACKGROUND、KEY_OLD_GALLERY_BACKGROUND、DEFAULT_BACKGROUND、allBgList、getSelectedBgId、newSelected、oldGalleryId、selectBg。
 * Key behavior: Reads or writes persisted preferences; Publishes an event to subscribers.
 * 关键行为：读写本地持久化偏好设置；向订阅方发布事件。
 */
object PlayerBgManager {

    /**
     * key selected background: used by readString, writeString; immutable constant; initialized to "selected_background".
     * 键选中的背景：被 readString、writeString 使用；不可变常量；初始值为 "selected_background"。
     */
    const val KEY_SELECTED_BACKGROUND = "selected_background"

    /**
     * key old gallery background: used by readString, remove; immutable constant.
     * 键 old 图鉴背景：被 readString、remove 使用；不可变常量。
     */
    @Deprecated("后期移除")
    // legacy key
    // 老 key
    const val KEY_OLD_GALLERY_BACKGROUND = GalleryBackgroundManager.KEY_SELECTED_GALLERY_BACKGROUND
    
    /**
     * default background: used by readString; immutable constant; initialized to "default".
     * 默认背景：被 readString 使用；不可变常量；初始值为 "default"。
     */
    const val DEFAULT_BACKGROUND = "default"

    /**
     * all background list: initialized to mutableListOf(); type MutableList<PlayerBackground>.
     * 全部背景列表：初始值为 mutableListOf()；类型为 MutableList<PlayerBackground>。
     */
    // Global background data source, assigned during Activity init so the adapter and player query consistently
    // 全局背景数据源，Activity初始化时赋值，保证Adapter、播放器查询一致
    var allBgList: MutableList<PlayerBackground> = mutableListOf()

    /**
     * Get the currently selected background id, defaulting to default.
     * 获取当前选中背景id，默认 default。
     * Legacy compatibility: if the new key is default, try migrating from the old gallery background key.
     * 兼容老用户：如果新key是default，尝试读取老图鉴背景key做迁移。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting string
     * @return 返回string
     */
    fun getSelectedBackgroundId(context: Context): String {
        val newSelected = SPUtils.readString(context, KEY_SELECTED_BACKGROUND, DEFAULT_BACKGROUND)
        // Migrate old data only when the new key was never set by the user (idempotent: skipped once migrated)
        // 新key还没有被用户设置过，才尝试迁移老数据（幂等：已经迁移过就不再走）
        if (newSelected == DEFAULT_BACKGROUND) {
            val oldGalleryId = SPUtils.readString(context, KEY_OLD_GALLERY_BACKGROUND, "")
            if (oldGalleryId.isNotEmpty()) {
                // Legacy users with a selected gallery background are migrated to the new key
                // 老用户有选中图鉴背景，迁移到新key
                SPUtils.writeString(context, KEY_SELECTED_BACKGROUND, oldGalleryId)
                // Clear the old key after migration to avoid reading stale data later
                // 迁移之后清除老key，避免后续再次读取老数据
                SPUtils.remove(context, KEY_OLD_GALLERY_BACKGROUND)
                return oldGalleryId
            }
        }
        return newSelected
    }

    /**
     * Select a background, persist it and send a refresh event.
     * 选中背景，持久化保存 + 发送刷新事件。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param bgId background ID (String)
     * @param bgId 背景 ID（String）
     */
    fun selectBackground(context: Context, bgId: String) {
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeString(context, KEY_SELECTED_BACKGROUND, bgId)
        val targetBg = findBackgroundById(bgId)
        RxBus.getInstance().post(PlayerBackgroundChangedEvent(targetBg?.imageRes))
    }

    /**
     * Find the background entity by id.
     * 根据id查找背景实体。
     *
     * @param bgId background ID (String)
     * @param bgId 背景 ID（String）
     * @return the resulting player background, or null when unavailable
     * @return 返回播放器背景，不可用时为 null
     */
    fun findBackgroundById(bgId: String): PlayerBackground? {
        if (bgId == DEFAULT_BACKGROUND) return null
        return allBgList.firstOrNull { it.id == bgId }
    }
}
