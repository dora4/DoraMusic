/**
 * File: PlayerBgFactory.kt
 * 文件：PlayerBgFactory.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Player background factory: merges system, gallery and store background sources by PlayerBgId into the full selectable background list.
 * 职责：播放器背景工厂：按 PlayerBgId 汇总系统背景、图鉴背景与商城背景三类数据源，生成完整可选背景列表。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.content.Context
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig

/**
 * PlayerBgFactory — Core logic / engine.
 * PlayerBgFactory — 核心逻辑 / 引擎。
 * Player background factory: merges system, gallery and store background sources by PlayerBgId into the full selectable background list.
 * 播放器背景工厂：按 PlayerBgId 汇总系统背景、图鉴背景与商城背景三类数据源，生成完整可选背景列表。
 * Main members: getAllBackgroundList, createGalleryBackgrounds, createSystemBackgrounds, createMallBackgrounds.
 * 主要成员：getAllBackgroundList、createGalleryBackgrounds、createSystemBackgrounds、createMallBackgrounds。
 */
object PlayerBgFactory {

    /**
     * Returns all background list.
     * 返回全部背景列表。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting mutable list player background
     * @return 返回mutable list<player background>
     */
    // All backgrounds summary
    // 全部背景汇总
    fun getAllBackgroundList(context: Context): MutableList<PlayerBackground> {
        return mutableListOf<PlayerBackground>().apply {
            addAll(createGalleryBackgroundItems(context))
            addAll(createSystemBackgroundItems(context))
            addAll(createMallBackgroundItems(context))
        }
    }

    /**
     * Creates gallery backgrounds.
     * 创建图鉴 backgrounds。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list player background
     * @return 返回list<player background>
     */
    // Gallery background
    // 图鉴背景
    fun createGalleryBackgroundItems(context: Context): List<PlayerBackground> {
        return listOf(
            PlayerBackground(
                id = AppConfig.GALLERY_RAIN_FOREST,
                name = context.getString(R.string.rain_forest),
                imageRes = R.drawable.bg_rain_forest,
                bgType = PlayerBackground.BACKGROUND_TYPE_GALLERY
            ),
            PlayerBackground(
                id = AppConfig.GALLERY_GLACIER,
                name = context.getString(R.string.glacier),
                imageRes = R.drawable.bg_glacier,
                bgType = PlayerBackground.BACKGROUND_TYPE_GALLERY
            )
        )
    }

    /**
     * Creates system backgrounds.
     * 创建system backgrounds。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list player background
     * @return 返回list<player background>
     */
    // System unlocked background
    // 系统解锁背景
    fun createSystemBackgroundItems(context: Context): List<PlayerBackground> {
        return listOf(
            PlayerBackground(
                id = PlayerBgId.SYSTEM_BACKGROUND_1,
                name = context.getString(R.string.bg_name_system_1),
                imageRes = R.drawable.bg_system_1,
                bgType = PlayerBackground.BACKGROUND_TYPE_SYSTEM
            ),
            PlayerBackground(
                id = PlayerBgId.SYSTEM_BACKGROUND_2,
                name = context.getString(R.string.bg_name_system_2),
                imageRes = R.drawable.bg_system_2,
                bgType = PlayerBackground.BACKGROUND_TYPE_SYSTEM
            ),
            PlayerBackground(
                id = PlayerBgId.SYSTEM_BACKGROUND_3,
                name = context.getString(R.string.bg_name_system_3),
                imageRes = R.drawable.bg_system_3,
                bgType = PlayerBackground.BACKGROUND_TYPE_SYSTEM
            ),
            PlayerBackground(
                id = PlayerBgId.SYSTEM_BACKGROUND_4,
                name = context.getString(R.string.bg_name_system_4),
                imageRes = R.drawable.bg_system_4,
                bgType = PlayerBackground.BACKGROUND_TYPE_SYSTEM
            )
        )
    }

    /**
     * Creates mall backgrounds.
     * 创建mall backgrounds。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list player background
     * @return 返回list<player background>
     */
    // Paid store background
    // 商城付费背景
    fun createMallBackgroundItems(context: Context): List<PlayerBackground> {
        return listOf(
            PlayerBackground(
                id = PlayerBgId.MALL_BACKGROUND_1,
                name = context.getString(R.string.bg_name_mall_1),
                price = 10000,
                imageRes = R.drawable.bg_mall_1,
                bgType = PlayerBackground.BACKGROUND_TYPE_MALL
            ),
            PlayerBackground(
                id = PlayerBgId.MALL_BACKGROUND_2,
                name = context.getString(R.string.bg_name_mall_2),
                price = 20000,
                imageRes = R.drawable.bg_mall_2,
                bgType = PlayerBackground.BACKGROUND_TYPE_MALL
            ),
            PlayerBackground(
                id = PlayerBgId.MALL_BACKGROUND_3,
                name = context.getString(R.string.bg_name_mall_3),
                price = 30000,
                imageRes = R.drawable.bg_mall_3,
                bgType = PlayerBackground.BACKGROUND_TYPE_MALL
            ),
            PlayerBackground(
                id = PlayerBgId.MALL_BACKGROUND_4,
                name = context.getString(R.string.bg_name_mall_4),
                price = 40000,
                imageRes = R.drawable.bg_mall_4,
                bgType = PlayerBackground.BACKGROUND_TYPE_MALL
            )
        )
    }

    /**
     * PlayerBgId — Core logic / engine.
     * PlayerBgId — 核心逻辑 / 引擎。
     * Player background factory: merges system, gallery and store background sources by PlayerBgId into the full selectable background list.
     * 播放器背景工厂：按 PlayerBgId 汇总系统背景、图鉴背景与商城背景三类数据源，生成完整可选背景列表。
     * Main members: MALL_BACKGROUND_1, MALL_BACKGROUND_2, MALL_BACKGROUND_3, MALL_BACKGROUND_4, SYSTEM_BACKGROUND_1, SYSTEM_BACKGROUND_2, SYSTEM_BACKGROUND_3, SYSTEM_BACKGROUND_4.
     * 主要成员：MALL_BACKGROUND_1、MALL_BACKGROUND_2、MALL_BACKGROUND_3、MALL_BACKGROUND_4、SYSTEM_BACKGROUND_1、SYSTEM_BACKGROUND_2、SYSTEM_BACKGROUND_3、SYSTEM_BACKGROUND_4。
     */
    object PlayerBgId {
        /**
         * mall background 1: immutable constant; initialized to "mall_bg_1".
         * mall 背景 1：不可变常量；初始值为 "mall_bg_1"。
         */
        const val MALL_BACKGROUND_1 = "mall_bg_1"
        /**
         * mall background 2: immutable constant; initialized to "mall_bg_2".
         * mall 背景 2：不可变常量；初始值为 "mall_bg_2"。
         */
        const val MALL_BACKGROUND_2 = "mall_bg_2"
        /**
         * mall background 3: immutable constant; initialized to "mall_bg_3".
         * mall 背景 3：不可变常量；初始值为 "mall_bg_3"。
         */
        const val MALL_BACKGROUND_3 = "mall_bg_3"
        /**
         * mall background 4: immutable constant; initialized to "mall_bg_4".
         * mall 背景 4：不可变常量；初始值为 "mall_bg_4"。
         */
        const val MALL_BACKGROUND_4 = "mall_bg_4"

        /**
         * system background 1: immutable constant; initialized to "system_bg_1".
         * system 背景 1：不可变常量；初始值为 "system_bg_1"。
         */
        const val SYSTEM_BACKGROUND_1 = "system_bg_1"
        /**
         * system background 2: immutable constant; initialized to "system_bg_2".
         * system 背景 2：不可变常量；初始值为 "system_bg_2"。
         */
        const val SYSTEM_BACKGROUND_2 = "system_bg_2"
        /**
         * system background 3: immutable constant; initialized to "system_bg_3".
         * system 背景 3：不可变常量；初始值为 "system_bg_3"。
         */
        const val SYSTEM_BACKGROUND_3 = "system_bg_3"
        /**
         * system background 4: immutable constant; initialized to "system_bg_4".
         * system 背景 4：不可变常量；初始值为 "system_bg_4"。
         */
        const val SYSTEM_BACKGROUND_4 = "system_bg_4"
    }
}
