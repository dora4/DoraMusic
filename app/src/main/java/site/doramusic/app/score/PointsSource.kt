/**
 * File: PointsSource.kt
 * 文件：PointsSource.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
 * 职责：音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * PointsSource — Core logic / engine.
 * PointsSource — 核心逻辑 / 引擎。
 * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
 * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
 * Annotations: @JvmField.
 * 注解：@JvmField。
 * Main members: desc.
 * 主要成员：desc。
 */
enum class PointsSource(@JvmField val desc: String) {

    /**
     * Listening time (from the timer)
     * 收听时长（来自计时器）
     * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
     * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
     */
    LISTEN_MUSIC(GlobalContext.get().getString(R.string.listening_reward)),

    /**
     * Daily login reward
     * 每日登录奖励
     * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
     * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
     */
    DAILY_LOGIN(GlobalContext.get().getString(R.string.daily_login_reward)),

    /**
     * Complete a task
     * 完成任务
     * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
     * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
     */
    TASK(GlobalContext.get().getString(R.string.task_reward)),

    /**
     * Campaign/operations events
     * 运营活动事件
     * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
     * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
     */
    EVENT(GlobalContext.get().getString(R.string.event_reward)),

    /**
     * Draw (usually negative points)
     * 抽卡（通常为负音符）
     * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
     * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
     */
    GACHA(GlobalContext.get().getString(R.string.gacha_cost)),

    /**
     * Redeem an item (usually negative points)
     * 兑换物品（通常为负音符）
     * Note source enum defining reward origins such as listening timer, daily login, check-in and achievements.
     * 音符来源枚举：定义听歌计时、每日登录、签到、成就等奖励来源。
     */
    EXCHANGE(GlobalContext.get().getString(R.string.exchange_cost));
}
