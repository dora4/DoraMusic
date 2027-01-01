/**
 * File: MusicTimer.java
 * 文件：MusicTimer.java
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: Playback timer: periodically refreshes progress, accumulates effective playback duration (note source), grants notes every minute, and saves stats when stopped.
 * 职责：播放计时器：定时刷新播放进度、累计有效播放时长（音符来源）、每分钟自动奖励音符，并在停止时保存统计。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util;

import android.content.Context;
import android.os.Handler;
import android.os.Message;

import java.util.Timer;
import java.util.TimerTask;

import dora.util.GlobalContext;
import dora.util.SPUtils;
import site.doramusic.app.conf.AppConfig;
import site.doramusic.app.achievement.engine.AchievementEngine;
import site.doramusic.app.achievement.event.AchieveEvent;
import site.doramusic.app.media.MediaManager;
import site.doramusic.app.score.PointsManager;
import site.doramusic.app.score.PointsSource;

/**
 * Music playback timer.
 * 音乐播放定时器。
 * Features:
 * 功能：
 * 1. Periodically refresh playback progress
 * 1. 定时刷新播放进度
 * 2. Count effective playback duration (notes)
 * 2. 统计有效播放时长（音符）
 * 3. Automatically grant notes every minute
 * 3. 每分钟自动奖励音符
 * 4. Global cumulative listening minutes, used to unlock the player system background and achievement pushes
 * 4. 全局累计听歌分钟，用于解锁播放器系统背景 + 成就推送
 * SPUtils only supports int/string/boolean, so fractional time is stored as int seconds
 * SPUtils 只支持 int/string/boolean，碎片时间改用秒（int）存储
 *
 * Playback timer: periodically refreshes progress, accumulates effective playback duration (note source), grants notes every minute, and saves stats when stopped.
 * 播放计时器：定时刷新播放进度、累计有效播放时长（音符来源）、每分钟自动奖励音符，并在停止时保存统计。
 * Main members: REFRESH_PROGRESS_EVENT, INTERVAL_TIME, REWARD_INTERVAL, REWARD_POINTS, ONE_MINUTE_SEC, KEY_TOTAL_PLAY_MINUTES, KEY_PENDING_SECONDS, UNLOCK_BG1_MIN.
 * 主要成员：REFRESH_PROGRESS_EVENT、INTERVAL_TIME、REWARD_INTERVAL、REWARD_POINTS、ONE_MINUTE_SEC、KEY_TOTAL_PLAY_MINUTES、KEY_PENDING_SECONDS、UNLOCK_BG1_MIN。
 */
public class MusicTimer {

    /**
     * Event to refresh the progress bar.
     * 刷新进度条事件。
     */
    public static final int REFRESH_PROGRESS_EVENT = 0x100;

    /**
     * Timer refresh interval (0.5 seconds).
     * 定时器刷新间隔（0.5秒）。
     */
    private static final int INTERVAL_TIME = 500;

    /**
     * How many milliseconds between point rewards (1 minute).
     * 每多少毫秒奖励一次积分（1分钟）。
     */
    private static final long REWARD_INTERVAL = 60_000L;

    /**
     * Number of notes per reward.
     * 每次奖励音符数量。
     */
    private static final int REWARD_POINTS = 1;

    /**
     * one minute sec: immutable constant; initialized to 60.
     * one minute sec：不可变常量；初始值为 60。
     */
    private static final int ONE_MINUTE_SEC = 60;

    /**
     * Total playback duration baseline, used for unlockables and achievements; a different algorithm from playback stats.
     * 总播放时长基准，用于解锁功能和成就等，和播放统计不是同一套算法。
     */
    public static final String KEY_TOTAL_PLAY_MINUTES = AppConfig.KEY_TOTAL_PLAY_MINUTES;
    /**
     * key pending seconds: used by readInteger, writeInteger; immutable constant; initialized to "pending_seconds".
     * 键待处理 seconds：被 readInteger、writeInteger 使用；不可变常量；初始值为 "pending_seconds"。
     */
    private static final String KEY_PENDING_SECONDS = "pending_seconds";

    /**
     * unlock background 1 min: immutable constant; initialized to 1.
     * 解锁 bg1 最小：不可变常量；初始值为 1。
     */
    private static final int UNLOCK_BG1_MIN = 1;

    /**
     * unlock background 2 min: immutable constant; initialized to 10.
     * 解锁 bg2 最小：不可变常量；初始值为 10。
     */
    private static final int UNLOCK_BG2_MIN = 10;

    /**
     * unlock background 3 min: immutable constant; initialized to 60.
     * 解锁 bg3 最小：不可变常量；初始值为 60。
     */
    private static final int UNLOCK_BG3_MIN = 60;

    /**
     * unlock background 4 min: immutable constant; initialized to 120.
     * 解锁 bg4 最小：不可变常量；初始值为 120。
     */
    private static final int UNLOCK_BG4_MIN = 120;

    /**
     * system background 1: immutable constant; initialized to "system_bg_1".
     * system 背景 1：不可变常量；初始值为 "system_bg_1"。
     */
    public static final String SYSTEM_BACKGROUND_1 = "system_bg_1";

    /**
     * system background 2: immutable constant; initialized to "system_bg_2".
     * system 背景 2：不可变常量；初始值为 "system_bg_2"。
     */
    public static final String SYSTEM_BACKGROUND_2 = "system_bg_2";

    /**
     * system background 3: immutable constant; initialized to "system_bg_3".
     * system 背景 3：不可变常量；初始值为 "system_bg_3"。
     */
    public static final String SYSTEM_BACKGROUND_3 = "system_bg_3";

    /**
     * system background 4: immutable constant; initialized to "system_bg_4".
     * system 背景 4：不可变常量；初始值为 "system_bg_4"。
     */
    public static final String SYSTEM_BACKGROUND_4 = "system_bg_4";

    /**
     * Holds the current handler.
     * 保存当前的处理器。
     */
    private final Handler[] mHandler;

    /**
     * timer: used by schedule.
     * 计时器：被 schedule 使用。
     */
    private final Timer mTimer;

    /**
     * timer task: used by schedule, cancel.
     * 计时器任务：被 schedule、cancel 使用。
     */
    private TimerTask mTimerTask;

    /**
     * Holds the current what.
     * 保存当前的what。
     */
    private final int what;

    /**
     * timer start: initialized to false.
     * 计时器启动：初始值为 false。
     */
    private boolean mTimerStart = false;

    /**
     * play duration: initialized to 0L.
     * 播放时长：初始值为 0L。
     */
    private long playDuration = 0L;

    /**
     * total play minutes: used by readInteger.
     * 总计播放 minutes：被 readInteger 使用。
     */
    private int totalPlayMinutes;

    /**
     * Fractional seconds 0 ~ 59.
     * 碎片秒数 0 ~ 59。
     */
    private int pendingSeconds;

    /**
     * Half-second counter: 0 = first 500ms, 1 = second 500ms, together one second.
     * 半秒计数器：0=第一次500ms，1=第二次500ms，凑成1秒。
     */
    private int halfTick = 0;

    /**
     * Creates a new MusicTimer instance.
     * 创建新的 MusicTimer 实例。
     * @param handler handler (Handler...)
     * @param handler 处理器（Handler...）
     */
    public MusicTimer(Handler... handler) {
        this.mHandler = handler;
        this.what = REFRESH_PROGRESS_EVENT;
        this.mTimer = new Timer();
        Context context = GlobalContext.get();
        totalPlayMinutes = SPUtils.readInteger(context, KEY_TOTAL_PLAY_MINUTES, 0);
        pendingSeconds = SPUtils.readInteger(context, KEY_PENDING_SECONDS, 0);
    }

    /**
     * Start the timer.
     * 启动定时器。
     */
    public void startTimer() {
        if (mHandler == null || mTimerStart) {
            return;
        }
        mTimerTask = new MusicTimerTask();
        mTimer.schedule(mTimerTask, INTERVAL_TIME, INTERVAL_TIME);
        mTimerStart = true;
    }

    /**
     * Stop the timer.
     * 停止定时器。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     */
    public void stopTimer() {
        if (!mTimerStart) {
            return;
        }
        mTimerStart = false;
        if (mTimerTask != null) {
            mTimerTask.cancel();
            mTimerTask = null;
        }
        Context context = GlobalContext.get();
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.writeInteger(context, KEY_PENDING_SECONDS, pendingSeconds);
    }

    /**
     * Get cumulative playback duration (milliseconds).
     * 获取累计播放时长（毫秒）。
     *
     * @return the resulting long
     * @return 返回长按
     */
    public long getPlayDuration() {
        return playDuration;
    }

    /**
     * Reset the played duration.
     * 重置播放时长。
     */
    public void resetPlayDuration() {
        playDuration = 0L;
    }

    /**
     * Returns total play minutes.
     * 返回总计播放 minutes。
     * @return the resulting int
     * @return 返回int
     */
    public int getTotalPlayMinutes() {
        return totalPlayMinutes;
    }

    /**
     * MusicTimerTask — Media playback.
     * MusicTimerTask — 媒体播放。
     * Playback timer: periodically refreshes progress, accumulates effective playback duration (note source), grants notes every minute, and saves stats when stopped.
     * 播放计时器：定时刷新播放进度、累计有效播放时长（音符来源）、每分钟自动奖励音符，并在停止时保存统计。
     * Main members: run.
     * 主要成员：run。
     * Key behavior: Reads or writes persisted preferences; Drives the audio player or playback service.
     * 关键行为：读写本地持久化偏好设置；驱动音频播放器或播放服务。
     */
    class MusicTimerTask extends TimerTask {
        
        /**
         * Handles run.
         * 处理run。
         * Notes:
         * 说明：
         * - Reads or writes persisted preferences.
         * - 读写本地持久化偏好设置。
         * - Drives the audio player or playback service.
         * - 驱动音频播放器或播放服务。
         * - Branches into 9 conditional paths for the different states.
         * - 根据状态分为 9 个条件分支。
         * Annotations: @Override.
         * 注解：@Override。
         */
        @Override
        public void run() {
            if (MediaManager.INSTANCE.getPlayState() == AppConfig.MPS_PLAYING) {
                playDuration += INTERVAL_TIME;
                // Grant notes once per minute
                // 每分钟奖励一次音符
                if (playDuration >= REWARD_INTERVAL) {
                    playDuration = 0L;
                    PointsManager.INSTANCE.addPoints(
                            PointsSource.LISTEN_MUSIC.desc,
                            REWARD_POINTS
                    );
                }
                Context context = GlobalContext.get();
                halfTick++;
                if (halfTick >= 2) {
                    halfTick = 0;
                    pendingSeconds++;
                    if (pendingSeconds >= ONE_MINUTE_SEC) {
                        pendingSeconds = 0;
                        totalPlayMinutes++;
                        // Reads or writes user preferences for persistence
                        // 读写用户偏好设置以持久化配置
                        SPUtils.writeInteger(context, KEY_TOTAL_PLAY_MINUTES, totalPlayMinutes);
                        AchievementEngine.Companion.get(context)
                                .onEvent(AchieveEvent.PLAY_MINUTES, totalPlayMinutes);
                        // Unlock check
                        // 解锁判断
                        if (totalPlayMinutes >= UNLOCK_BG1_MIN && !SPUtils.readBoolean(context, SYSTEM_BACKGROUND_1, false)) {
                            // Reads or writes user preferences for persistence
                            // 读写用户偏好设置以持久化配置
                            SPUtils.writeBoolean(context, SYSTEM_BACKGROUND_1, true);
                        }
                        if (totalPlayMinutes >= UNLOCK_BG2_MIN && !SPUtils.readBoolean(context, SYSTEM_BACKGROUND_2, false)) {
                            // Reads or writes user preferences for persistence
                            // 读写用户偏好设置以持久化配置
                            SPUtils.writeBoolean(context, SYSTEM_BACKGROUND_2, true);
                        }
                        if (totalPlayMinutes >= UNLOCK_BG3_MIN && !SPUtils.readBoolean(context, SYSTEM_BACKGROUND_3, false)) {
                            // Reads or writes user preferences for persistence
                            // 读写用户偏好设置以持久化配置
                            SPUtils.writeBoolean(context, SYSTEM_BACKGROUND_3, true);
                        }
                        if (totalPlayMinutes >= UNLOCK_BG4_MIN && !SPUtils.readBoolean(context, SYSTEM_BACKGROUND_4, false)) {
                            // Reads or writes user preferences for persistence
                            // 读写用户偏好设置以持久化配置
                            SPUtils.writeBoolean(context, SYSTEM_BACKGROUND_4, true);
                        }
                    }
                    // Reads or writes user preferences for persistence
                    // 读写用户偏好设置以持久化配置
                    SPUtils.writeInteger(context, KEY_PENDING_SECONDS, pendingSeconds);
                }
            }
            // Refresh the UI
            // 刷新UI
            if (mHandler != null) {
                for (Handler handler : mHandler) {
                    Message msg = handler.obtainMessage(what);
                    msg.sendToTarget();
                }
            }
        }
    }
}