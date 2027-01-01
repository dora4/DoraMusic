/**
 * File: MusicControl.java
 * 文件：MusicControl.java
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Core playback controller: manages the MediaPlayer state machine, play queue and four play modes, progress timing and the seek gate, audio focus, bass boost and the 5-band equalizer, notifications and failure recovery.
 * 职责：核心播放控制器：管理 MediaPlayer 状态机、播放队列与四种播放模式、进度计时与拖动闸门、音频焦点、低音增强与 5 段均衡器、通知栏与播放失败恢复。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.os.PowerManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import dora.db.builder.WhereBuilder;
import dora.db.dao.DaoFactory;
import dora.db.dao.OrmDao;
import dora.db.table.OrmTable;
import dora.util.LogUtils;
import dora.util.RxBus;
import dora.util.TextUtils;
import site.doramusic.app.achievement.AchHelper;
import site.doramusic.app.conf.AppConfig;
import site.doramusic.app.db.Music;
import site.doramusic.app.event.PlayMusicEvent;
import site.doramusic.app.event.RefreshHomeItemEvent;
import site.doramusic.app.event.RefreshStatEvent;
import site.doramusic.app.event.UnplayableSongsChangedEvent;
import site.doramusic.app.stat.PlayStatManager;
import site.doramusic.app.track.EventType;
import site.doramusic.app.util.PrefsManager;

/**
 * Music playback flow control.
 * 音乐播放流程控制。
 *
 * Core playback controller: manages the MediaPlayer state machine, play queue and four play modes, progress timing and the seek gate, audio focus, bass boost and the 5-band equalizer, notifications and failure recovery.
 * 核心播放控制器：管理 MediaPlayer 状态机、播放队列与四种播放模式、进度计时与拖动闸门、音频焦点、低音增强与 5 段均衡器、通知栏与播放失败恢复。
 * Main members: mSeeking, mTotalPlayedMs, mCountedSongKey, mPlaySeq, MIN_VALID_PLAY_MS, mEffectAudioSessionId, MusicControl, resetTimer.
 * 主要成员：mSeeking、mTotalPlayedMs、mCountedSongKey、mPlaySeq、MIN_VALID_PLAY_MS、mEffectAudioSessionId、MusicControl、resetTimer。
 * Key behavior: Reads or writes persisted preferences; Reads or writes the local ORM/SQLite database; Drives the audio player or playback service.
 * 关键行为：读写本地持久化偏好设置；读写本地 ORM/SQLite 数据库；驱动音频播放器或播放服务。
 */
public class MusicControl implements MediaPlayer.OnCompletionListener, AppConfig {

    /**
     * random: used by setSeed, currentTimeMillis.
     * 随机：被 setSeed、currentTimeMillis 使用。
     */
    private final Random mRandom;

    /**
     * Holds the current play mode.
     * 保存当前的播放模式。
     */
    private int mPlayMode;

    /**
     * media player: used by setNeedCacheAudio, setWakeMode, setAudioAttributes, setOnCompletionListener.
     * 媒体播放器：被 setNeedCacheAudio、setWakeMode、setAudioAttributes、setOnCompletionListener 使用。
     */
    private final MediaPlayerProxy mMediaPlayer;

    /**
     * Holds the current playlist.
     * 保存当前的播放队列。
     */
    private final List<Music> mPlaylist;

    /**
     * Holds the current context.
     * 保存当前的上下文。
     */
    private final Context mContext;

    /**
     * Holds the current play index.
     * 保存当前的当前播放索引。
     */
    private int mCurPlayIndex;

    /**
     * Holds the current play state.
     * 保存当前的播放状态。
     */
    private int mPlayState;

    /**
     * Holds the current pending progress.
     * 保存当前的待处理进度。
     */
    private int mPendingProgress;

    /**
     * Holds the current music.
     * 保存当前的当前歌曲。
     */
    private Music mCurMusic;

    /**
     * Holds the current playing.
     * 保存当前的播放中。
     */
    private boolean mPlaying;

    /**
     * audio manager: used by getSystemService.
     * 音频管理器：被 getSystemService 使用。
     */
    private final AudioManager mAudioManager;

    /**
     * dao: used by getDao.
     * DAO：被 getDao 使用。
     */
    private final OrmDao<Music> mDao;

    /**
     * Holds the current preferences manager.
     * 保存当前的偏好设置管理器。
     */
    private final PrefsManager mPrefsManager;

    /**
     * True while dragging the seek bar: pausing only accumulates duration without flipping state, avoiding the progress snapping back on release.
     * 拖动进度条期间为 true：暂停只累加时长不翻转状态，避免松手后进度弹回起点。
     */
    private boolean mSeeking = false;

    /**
     * For analytics timing: cumulative effective playback milliseconds in this session.
     * 用于埋点计时：本次会话累计有效播放毫秒。
     */
    private int mLastPos;

    /**
     * total played ms: initialized to 0.
     * 总计 played ms：初始值为 0。
     */
    private long mTotalPlayedMs = 0;

    /** Achievement: fingerprint already counted for played songs, avoiding double counting on pause/resume or seek */
    /** 成就：已为“累计播放歌曲”计过数的指纹，避免暂停恢复/拖动重复计数 */
    private String mCountedSongKey = null;

    /** Achievement: playback sequence number; replaying the same song counts as a new play */
    /** 成就：起播序号，同一首重播也算新的一次播放 */
    private long mPlaySeq = 0;

    /**
     * Minimum effective playback duration to filter out song farming and accidental taps (in ms).
     * 最小有效播放时长，过滤刷歌和误触（单位ms）。
     */
    private static final long MIN_VALID_PLAY_MS = 3000;

    /**
     * Holds the current bass boost.
     * 保存当前的低音增强增强。
     */
    private BassBoost bassBoost;

    /**
     * Holds the current equalizer.
     * 保存当前的均衡器。
     */
    private Equalizer equalizer;

    /** audioSessionId the current audio effects are attached to, used to detect a rebuilt player session and re-apply */
    /** 当前音频效果所挂载的 audioSessionId，用于检测播放器会话重建后重新应用 */
    private int mEffectAudioSessionId = -1;
    
    /** Caches equalizer decibel values so effects can be re-attached on every prepare / playback start */
    /** 缓存均衡器分贝参数，供每次 prepare / 起播时自动重新挂载 */
    private int[] mEqualizerBandLevels = null;

    /**
     * Creates a new MusicControl instance.
     * 创建新的 MusicControl 实例。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    public MusicControl(Context context) {
        this.mContext = context;
        this.mAudioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        this.mPrefsManager = new PrefsManager(context);
        // default: list loop
        // 默认：列表循环
        this.mPlayMode = MPM_PLAYLIST_LOOP;
        // default: no audio file playing
        // 默认：没有正在播放的音频文件
        this.mPlayState = MPS_NO_FILE;
        this.mCurPlayIndex = -1;
        this.mPlaylist = new ArrayList<>();
        this.mDao = DaoFactory.INSTANCE.getDao(Music.class);
        this.mMediaPlayer = new MediaPlayerProxy();
        this.mMediaPlayer.setAudioCacheEnabled(true);
        // Hold a partial wake lock while playing so the CPU does not sleep
        // 播放音频的时候加锁，防止CPU休眠
        this.mMediaPlayer.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build();
        this.mMediaPlayer.setAudioAttributes(attrs);
        this.mMediaPlayer.setOnCompletionListener(this);
        this.mRandom = new Random();
        this.mRandom.setSeed(System.currentTimeMillis());
    }

    /**
     * Reset the timer and clear this session's timing data.
     * 重置计时器，清空本次会话计时数据。
     */
    private void resetTimer() {
        mTotalPlayedMs = 0;
        mLastPos = 0;
    }

    /**
     * Sets seeking.
     * 设置正在拖动进度。
     * @param seeking seeking (boolean)
     * @param seeking 正在拖动进度（boolean）
     */
    public void setSeeking(boolean seeking) {
        mSeeking = seeking;
    }

    /**
     * Checks whether seeking.
     * 判断是否正在拖动进度。
     * @return true when seeking holds
     * @return 当正在拖动进度成立时为 true
     */
    public boolean isSeeking() {
        return mSeeking;
    }

    /**
     * Releases effects.
     * 释放effects。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     */
    private void releaseEffects() {
        try {
            if (bassBoost != null) {
                bassBoost.release();
                bassBoost = null;
            }
        } catch (Exception e) {
            // Bass boost may already be released with its audio session; keep releasing the equalizer
            // 低音增强可能已随音频会话释放，继续释放均衡器
            LogUtils.w("MusicControl", "release BassBoost failed", e);
        }
        try {
            if (equalizer != null) {
                equalizer.release();
                equalizer = null;
            }
        } catch (Exception e) {
            // Release errors are not fatal here because the session is being torn down anyway
            // 此处正在销毁音频会话，释放失败并不影响后续清理
            LogUtils.w("MusicControl", "release Equalizer failed", e);
        }
        mEffectAudioSessionId = -1;
    }

    /**
     * Sets bass boost parameters.
     * 用于设置重低音参数。
     *
     * @param strength strength
     * @param strength 强度
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     */
    public void setBassBoost(int strength) {
        try {
            if (mMediaPlayer == null) return;
            int audioSessionId = mMediaPlayer.getAudioSessionId();
            if (audioSessionId == AudioManager.AUDIO_SESSION_ID_GENERATE || audioSessionId < 0) {
                LogUtils.e("BassBoost 初始化失败：无效的 audioSessionId");
                return;
            }
            // Avoid duplicate creation
            // 避免重复创建
            if (bassBoost != null) {
                bassBoost.release();
                bassBoost = null;
            }
            bassBoost = new BassBoost(0, audioSessionId);
            if (bassBoost.getStrengthSupported()) {
                BassBoost.Settings settings = new BassBoost.Settings();
                // clamp the range
                // 限制取值范围
                settings.strength = (short) Math.max(0, Math.min(1000, strength));
                bassBoost.setProperties(settings);
            }
            bassBoost.setEnabled(true);
            mEffectAudioSessionId = audioSessionId;
            bassBoost.setParameterListener((effect, status, param, value) -> {
                LogUtils.i("重低音参数改变");
            });
            LogUtils.i("BassBoost 初始化成功，强度=" + strength);
        } catch (Exception e) {
            // Effects are optional: playback continues without bass boost when binding fails
            // 音效属于可选项：绑定失败时播放继续，只是没有低音增强
            LogUtils.e("MusicControl", "BassBoost 初始化异常", e);
        }
    }

    /**
     * Get the frequencies supported by the equalizer. Bands depend only on the device, queried via global session 0,
     * 获取均衡器支持的频率。频段只与设备实现有关，使用全局 session 0 查询，
     * Avoids query failures when the audioSessionId is not ready right after player reset.
     * 避免播放器 reset 后 audioSessionId 尚未生成时查询失败。
     *
     * @return list of frequencies supported by the equalizer
     * @return 均衡器支持的频率列表
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     */
    public int[] getEqualizerFreq() {
        Equalizer tempEq = null;
        try {
            tempEq = new Equalizer(0, 0);
            short bands = tempEq.getNumberOfBands();
            int[] freqs = new int[bands];
            for (short i = 0; i < bands; i++) {
                int centerFreq = tempEq.getCenterFreq(i) / 1000;
                freqs[i] = centerFreq;
            }
            return freqs;
        } catch (Exception e) {
            // Return an empty band list so callers degrade to disabling the equalizer
            // 返回空频段列表，调用方降级为不启用均衡器
            LogUtils.e("MusicControl", "获取均衡器频率失败", e);
            return new int[0];
        } finally {
            if (tempEq != null) {
                try {
                    tempEq.release();
                } catch (Exception e) {
                    // Temporary equalizer is being discarded, so only log the failed release
                    // 临时均衡器即将丢弃，仅记录释放失败
                    LogUtils.w("MusicControl", "release temporary Equalizer failed", e);
                }
            }
        }
    }

    /**
     * Set equalizer parameters. Remembers them and attaches immediately when the current audioSessionId is valid;
     * 设置均衡器参数。记住参数并在当前 audioSessionId 有效时立即挂载；
     * If the player is not prepared yet, it is applied automatically on the next prepare / playback start.
     * 若此时播放器尚未 prepare，会在之后 prepare / 起播时自动重新应用。
     *
     * @param bandLevels equalizer band levels
     * @param bandLevels 均衡器参数
     */
    public void setEqualizer(int[] bandLevels) {
        mEqualizerBandLevels = bandLevels == null ? null : bandLevels.clone();
        applyEqualizerSettings();
    }

    /**
     * Attaches/updates the effect instance from the cached equalizer parameters
     * 根据缓存的均衡器参数附着或更新音效实例
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     */
    private void applyEqualizerSettings() {
        if (mMediaPlayer == null || mEqualizerBandLevels == null || mEqualizerBandLevels.length == 0) {
            return;
        }
        int audioSessionId = mMediaPlayer.getAudioSessionId();
        if (audioSessionId == AudioManager.AUDIO_SESSION_ID_GENERATE || audioSessionId < 0) {
            return;
        }
        if (!hasNonZero(mEqualizerBandLevels)) {
            // All zeros means off; release the effects to avoid needless resource use
            // 全 0 相当于关闭，释放效果避免无谓占用
            releaseEqualizer();
            return;
        }
        // Reuses the attached instance within the same session and only updates band gains; during playback, destroys and rebuilds within the same session
        // 同一会话复用已挂载实例，仅更新各段增益；播放中销毁并重建同 session 的
        // Equalizer briefly coexists with another same-priority effect, easily triggering native crashes
        // Equalizer 会让两个同优先级效果短暂共存，容易触发 native 层崩溃闪退
        if (equalizer != null && mEffectAudioSessionId == audioSessionId) {
            try {
                setEqualizerBandLevels(equalizer, mEqualizerBandLevels);
                if (!equalizer.getEnabled()) {
                    equalizer.setEnabled(true);
                }
                return;
            } catch (Exception e) {
                // Rebind a fresh equalizer because the old handle no longer accepts parameters
                // 旧均衡器句柄不再接受参数，释放后重新挂载
                LogUtils.e("MusicControl", "Equalizer 更新参数异常，重新挂载", e);
                releaseEqualizer();
            }
        }
        // Session changed or no instance yet: fully release the old instance, then create a new one
        // 会话变化或尚无实例：先彻底释放旧实例，再创建新实例
        releaseEqualizer();
        try {
            Equalizer eq = new Equalizer(1, audioSessionId);
            setEqualizerBandLevels(eq, mEqualizerBandLevels);
            eq.setEnabled(true);
            eq.setParameterListener(new Equalizer.OnParameterChangeListener() {
                @Override
                public void onParameterChange(Equalizer effect, int status, int param1, int param2, int value) {
                    LogUtils.i("均衡器参数改变:" + status + "," + param1 + "," + param2 + "," + value);
                }
            });
            equalizer = eq;
            mEffectAudioSessionId = audioSessionId;
        } catch (Exception e) {
            // The device may reject the effect chain; playback stays available without it
            // 设备可能拒绝该音效链，不影响正常播放
            LogUtils.e("MusicControl", "Equalizer 挂载异常", e);
            releaseEqualizer();
        }
    }

    /**
     * Releases equalizer.
     * 释放均衡器。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     */
    private void releaseEqualizer() {
        try {
            if (equalizer != null) {
                equalizer.release();
            }
        } catch (Exception e) {
            // Drop the reference regardless so a later call can attach a fresh equalizer
            // 无论释放成功与否都丢弃引用，便于后续重新挂载均衡器
            LogUtils.w("MusicControl", "release Equalizer handle failed", e);
        }
        equalizer = null;
    }

    /**
     * Converts the 5 custom decibel values (-12~12) and clamps them to the device's supported range
     * 转换 5 个自定义分贝值（-12~12），并钳制到设备支持的范围
     * @param eq parameter of type Equalizer
     * @param eq 类型为 Equalizer 的参数
     * @param bandLevels equalizer band levels
     * @param bandLevels 均衡器各频段增益
     */
    private void setEqualizerBandLevels(Equalizer eq, int[] bandLevels) {
        short minEQLevel = eq.getBandLevelRange()[0];
        short maxEQLevel = eq.getBandLevelRange()[1];
        int singleEQLevel = (maxEQLevel - minEQLevel) / 25;
        int bands = Math.min(bandLevels.length, eq.getNumberOfBands());
        for (short i = 0; i < bands; i++) {
            int level = singleEQLevel * bandLevels[i];
            level = Math.max(minEQLevel, Math.min(maxEQLevel, level));
            eq.setBandLevel(i, (short) level);
        }
    }

    /**
     * Checks whether non zero.
     * 判断是否包含non zero。
     * @param levels levels collection
     * @param levels levels集合
     * @return the resulting static boolean
     * @return 返回static boolean
     */
    private static boolean hasNonZero(int[] levels) {
        for (int level : levels) {
            if (level != 0) return true;
        }
        return false;
    }

    /**
     * After the player is prepared and audioSessionId is valid, re-attach bass boost and the equalizer per saved settings.
     * 在播放器 prepare 完成、audioSessionId 有效后，按已保存设置重新挂载重低音与均衡器。
     * MediaPlayer.reset() recreates the audioSessionId, so it must be called after reset and before playback starts,
     * MediaPlayer.reset() 会重建 audioSessionId，必须在 reset 之后、起播之前调用，
     * otherwise the effect attaches to the old session and stops working (audio effects vanish after a while).
     * 否则效果会挂到旧会话而失效（表现为播放一会后音效消失）。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     */
    private void applyAudioEffects() {
        if (mMediaPlayer == null) return;
        int audioSessionId = mMediaPlayer.getAudioSessionId();
        if (audioSessionId == AudioManager.AUDIO_SESSION_ID_GENERATE || audioSessionId < 0) {
            LogUtils.e("音频效果初始化失败：无效的 audioSessionId");
            return;
        }
        mEffectAudioSessionId = audioSessionId;
        if (mPrefsManager.getBassBoost()) {
            setBassBoost(1000);
        } else {
            setBassBoost(1);
        }
        if (mEqualizerBandLevels == null) {
            String saved = mPrefsManager.getEqualizerDecibels();
            if (!TextUtils.isNotEmpty(saved)) {
                return;
            }
            try {
                String[] values = saved.split(",");
                int[] freqs = getEqualizerFreq();
                int[] decibels = new int[freqs.length];
                for (int i = 0; i < decibels.length && i < values.length; i++) {
                    decibels[i] = Integer.parseInt(values[i]);
                }
                mEqualizerBandLevels = decibels;
            } catch (Exception e) {
                // Saved values are malformed: fall back to the device defaults for this session
                // 已保存的数值格式异常：本次会话回退使用设备默认值
                LogUtils.w("MusicControl", "parse saved equalizer decibels failed", e);
                return;
            }
        }
        applyEqualizerSettings();
    }

    /**
     * Fallback on start/resume: re-attach when the session was rebuilt or effects were lost
     * 启动/恢复时的兜底：会话重建或音效丢失时重新附着
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    private void ensureAudioEffects() {
        if (mMediaPlayer == null) return;
        int audioSessionId = mMediaPlayer.getAudioSessionId();
        if (audioSessionId == AudioManager.AUDIO_SESSION_ID_GENERATE || audioSessionId < 0) {
            return;
        }
        boolean eqActive = mEqualizerBandLevels != null && hasNonZero(mEqualizerBandLevels);
        if (mEffectAudioSessionId != audioSessionId
                || bassBoost == null
                || (eqActive && equalizer == null)) {
            applyAudioEffects();
        }
    }

    /**
     * Persist recently played songs.
     * 保存最近播放。
     *
     * @param music recently played song
     * @param music 最近播放的歌曲
     *
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     */
    private void saveRecentMusic(Music music) {
        // Update the locally cached songs
        // 更新本地缓存歌曲
        music.lastPlayTime = System.currentTimeMillis();
        mDao.update(WhereBuilder.Companion.create().addWhereEqualTo(OrmTable.INDEX_ID, music.id), music);
    }

    /**
     * Set the playback state.
     * 设置播放状态。
     *
     * @param playState playback state
     * @param playState 播放状态
     */
    public void setPlayState(int playState) {
        mPlaying = playState == MPS_PLAYING;
    }

    /**
     * Prepare the song about to be played.
     * 准备当前要播放的歌曲。
     *
     * @param music song
     * @param music 歌曲
     * @return whether loading succeeded
     * @return 是否加载成功
     */
    public boolean loadCurMusic(Music music) {
        if (prepare(seekPosById(mPlaylist, music.songId))) {
            this.mCurMusic = music;
            return true;
        }
        return false;
    }

    /**
     * Update the info of the currently playing song.
     * 修改当前播放歌曲的信息。
     *
     * @param music song
     * @param music 歌曲
     */
    public void setCurMusic(Music music) {
        this.mPlaylist.set(mCurPlayIndex, music);
        this.mCurMusic = music;
    }

    /**
     * Buffer preparation.
     * 缓冲准备。
     * The only settlement point: settles the interrupted duration of the previous song before switching.
     * 唯一结算点：切换前在此结算上一首中途时长。
     *
     * Searches forward from pos for the first song whose local file still exists; if the target song file was deleted
     * 从 pos 起向后查找首个本地文件仍存在的歌曲；若目标歌曲文件已被删除
     * or cannot be decoded, skip it automatically and try the next song, avoiding handing a bad path to
     * 或无法解码，则自动跳过、继续尝试下一首，避免把坏路径交给
     * MediaPlayer.setDataSource triggers a native crash; also implements skip-and-auto-play-next.
     * MediaPlayer.setDataSource 触发 native 崩溃，同时实现「跳过并自动播放下一首」。
     *
     * @param pos start index of the song in the list
     * @param pos 歌曲在列表中的起始索引
     * @return whether buffering succeeded
     * @return 是否缓冲成功
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     */
    public boolean prepare(int pos) {
        int size = mPlaylist.size();
        if (pos == -1 || pos >= size) {
            return false;
        }
        // Skip: ended mid-song (idempotent internally, repeated calls do not accumulate twice)
        // 切歌：中途结束（内部幂等，重复调用不会重复累加）
        commitCurrentPlayDuration(false);
        releaseEffects();
        boolean unplayableChanged = false;
        for (int candidate = pos; candidate < size; candidate++) {
            Music music = mPlaylist.get(candidate);
            String path = music == null ? null : music.data;
            // The local file must really exist, otherwise skip (network/proxy URLs do not take this path)
            // 本地文件必须真实存在，否则直接跳过（网络/代理 URL 不在此路径）
            if (!TextUtils.isNotEmpty(path) || !isLocalFileExists(path)) {
                unplayableChanged |= UnplayableSongs.markUnplayable(path);
                continue;
            }
            mCurPlayIndex = candidate;
            mPendingProgress = 0;
            mMediaPlayer.reset();
            try {
                mMediaPlayer.setDataSource(path);
                mMediaPlayer.prepare();
                mPlayState = MPS_PREPARE;
            } catch (Exception e) {
                // Corrupt file or decode failure: skip to the next song without recursion, avoiding stack overflow
                // 文件损坏或解码失败：跳过尝试下一首，不递归，避免栈溢出
                LogUtils.e("MusicControl", "跳过无法播放的歌曲：" + path, e);
                mPlayState = MPS_INVALID;
                unplayableChanged |= UnplayableSongs.markUnplayable(path);
                continue;
            }
            // Prepare succeeds: clear the unplayable flag so the list item recovers next time
            // 能正常准备播放：清除「无法播放」标记，下次列表 item 恢复正常
            unplayableChanged |= UnplayableSongs.markPlayable(path);
            // Audio effects must be attached after prepare completes: reset recreates the audioSessionId,
            // 必须在 prepare 完成后挂载音效：reset 会重建 audioSessionId，
            // Attaching earlier binds to a stale session, which makes audio effects vanish after playback starts
            // 之前提前挂载会绑到已失效的旧会话，导致播放一会后音效消失
            applyAudioEffects();
            mCurMusic = mPlaylist.get(mCurPlayIndex);
            // Achievement: on switching to a new song, clear the counting fingerprint so the next real playback start always counts once
            // 成就：切到新的一首，清计数指纹，让接下来真正起播时必定计一次
            mCountedSongKey = null;
            sendPlayMusicEvent();
            if (unplayableChanged) {
                RxBus.getInstance().post(new UnplayableSongsChangedEvent());
            }
            return true;
        }
        // No playable songs left after this one
        // 后面已无可播放的歌曲
        mPlayState = MPS_NO_FILE;
        if (unplayableChanged) {
            RxBus.getInstance().post(new UnplayableSongsChangedEvent());
        }
        return false;
    }

    /**
     * Whether the local audio path exists and is a file; non-local paths (content://, network) return true and are left to the player
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     * @return true when local file exists holds
     * @return 当本地文件 exists成立时为 true
     */
    private boolean isLocalFileExists(String path) {
        if (path.startsWith("content://") || path.startsWith("http://")
                || path.startsWith("https://") || path.startsWith("rtsp://")) {
            return true;
        }
        return new File(path).isFile();
    }

    /**
     * Achievement-specific: every playback start counts once toward "played songs" (PLAYED_SONGS).
     * 成就专用：起播即计一次“累计播放歌曲”（PLAYED_SONGS）。
     * Does not participate in playback logic; no duration threshold, any actual start counts.
     * 不参与任何播放逻辑；不设时长门槛，只要真正 start 就算。
     * De-duplicates by songId@seq: pausing/resuming or seeking does not double count, switching/replaying changes seq and counts again.
     * 用 songId@seq 去重：暂停恢复/拖动不会重复计数，切歌/重播 seq 变化会再计一次。
     */
    private void markSongPlayedOnce() {
        if (mCurMusic == null) {
            return;
        }
        String key = mCurMusic.songId + "@" + mPlaySeq;
        if (key.equals(mCountedSongKey)) {
            return;
        }
        mCountedSongKey = key;
        AchHelper.INSTANCE.onSongStarted(mContext);
    }

    /**
     * Internal replay method.
     * 内部重播方法。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    private boolean startNewPlay() {
        if (requestFocus(true)) {
            if (mPlayState == MPS_INVALID || mPlayState == MPS_NO_FILE) {
                return false;
            }
            ensureAudioEffects();
            mMediaPlayer.start();
            mPlayState = MPS_PLAYING;
            mCurMusic = mPlaylist.get(mCurPlayIndex);
            saveRecentMusic(mCurMusic);
            mLastPos = mMediaPlayer.getCurrentPosition();
            mTotalPlayedMs = 0;
            // ===== achievement: each playback start counts once =====
            // ===== 成就：起播即计一次播放 =====
            mPlaySeq++;
            markSongPlayedOnce();
            sendPlayMusicEvent();
            return true;
        }
        return false;
    }

    /**
     * Resume playback from pause. If currently in PREPARE (loaded via loadCurMusic but not started) or
     * 暂停恢复播放。若当前处于 PREPARE（loadCurMusic 后未 start）或
     * flipped back to PAUSE by commitCurrentPlayDuration while the player has actually stopped,
     * 被 commitCurrentPlayDuration  Flip 回 PAUSE 但播放器实际已停，
     * All fall back to starting playback here, no longer requiring mPlayState == MPS_PAUSE.
     * 都从这里兜底起播，不再硬性要求 mPlayState == MPS_PAUSE。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    public boolean resume() {
        if (!requestFocus(true)) {
            return false;
        }
        // No valid audio loaded: give up immediately
        // 未加载任何有效音频：直接放弃
        if (mPlayState == MPS_INVALID || mPlayState == MPS_NO_FILE) {
            return false;
        }
        if (mCurPlayIndex < 0 || mCurPlayIndex >= mPlaylist.size()) {
            return false;
        }
        // Key: the PREPARE state (first play tap after a cold-start loadCurMusic) also allows start
        // 关键：PREPARE 状态（冷启动 loadCurMusic 后第一次点播放）也允许 start
        if (mPlayState != MPS_PAUSE && mPlayState != MPS_PREPARE) {
            return false;
        }
        try {
            ensureAudioEffects();
            mMediaPlayer.start();
        } catch (IllegalStateException e) {
            // In extreme cases the player has been reset; fall back to the full playback flow
            // 极端情况下播放器已被 reset，退回完整播放流程
            LogUtils.e("MusicControl", "resume start 失败，回退 playById", e);
            return replay();
        }
        mPlayState = MPS_PLAYING;
        mCurMusic = mPlaylist.get(mCurPlayIndex);
        // PREPARE -> PLAYING counts as the first start and resets the timer; PAUSE -> PLAYING only shifts the base point
        // PREPARE → PLAYING 属于首次起播，重置计时；PAUSE → PLAYING 只挪基准点
        boolean firstStart = (mLastPos == 0 && mTotalPlayedMs == 0);
        if (mLastPos == 0 && mTotalPlayedMs == 0) {
            // First playback start: keep the initial values set by resetTimer
            // 首次起播，保持 resetTimer 后的初值即可
            mLastPos = mMediaPlayer.getCurrentPosition();
        } else {
            mLastPos = mMediaPlayer.getCurrentPosition();
        }
        // ===== achievement: pause/resume does not count as a played song, only a real playback start does (see markSongPlayedOnce) =====
        // ===== 成就：暂停恢复不计入“累计播放歌曲”，只有真正起播才计（见 markSongPlayedOnce） =====
        saveRecentMusic(mCurMusic);
        sendPlayMusicEvent();
        return true;
    }

    /**
     * Replay the current song (from the start, resetting the timer).
     * 重播当前歌曲（从头播放，会重置计时）。
     *
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    public boolean replay() {
        if (mCurPlayIndex < 0 || mCurPlayIndex >= mPlaylist.size()) {
            return false;
        }
        // Replay restarts from the beginning; settlement happens inside prepare
        // 重播属于重新从头放，结算由 prepare 内部完成
        if (!prepare(mCurPlayIndex)) {
            return false;
        }
        return startNewPlay();
    }

    /**
     * Play by song id.
     * 根据歌曲的id来播放。
     *
     * @param id song ID
     * @param id 歌曲ID
     * @return whether playback started successfully
     * @return 是否播放成功
     *
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    public boolean playById(int id) {
        if (requestFocus(true)) {
            int position = seekPosById(mPlaylist, id);
            if (position == -1) {
                return false;
            }
            mCurPlayIndex = position;
            if (!prepare(position)) {
                return false;
            }
            return replay();
        } else {
            return false;
        }
    }

    /**
     * Play a song by URL.
     * 根据URL播放歌曲。
     *
     * @param music song info
     * @param music 歌曲信息
     * @param url song URL
     * @param url 歌曲链接
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public void playByUrl(Music music, String url) {
        if (requestFocus(true)) {
            try {
                // Before starting a new song, settle the previous song's partial duration (outside the prepare path, settle explicitly once)
                // 起播新歌前，先结算上一首中途时长（非 prepare 路径，显式结算一次）
                commitCurrentPlayDuration(false);
                mMediaPlayer.setAudioCacheDirectoryPath(music.data);
                mMediaPlayer.setCachedProgressUpdateListener(new MediaPlayerProxy.OnCachedProgressUpdateListener() {
                    @Override
                    public void updateCachedProgress(int progress) {
                        mPendingProgress = progress;
                    }
                });
                String localProxyUrl = mMediaPlayer.getLocalURLAndSetRemoteSocketAddress(url);
                // insert at the current playback position
                // 插入到当前播放位置
                mPlaylist.add(mCurPlayIndex, music);
                mCurPlayIndex = Math.max(mCurPlayIndex, 0);
                mCurMusic = music;
                mMediaPlayer.startProxy();
                mMediaPlayer.reset();
                mMediaPlayer.setDataSource(localProxyUrl);
                mMediaPlayer.prepareAsync();
                mMediaPlayer.setOnPreparedListener(mp -> {
                    applyAudioEffects();
                    mMediaPlayer.start();
                    mPlayState = MPS_PLAYING;
                    mLastPos = mMediaPlayer.getCurrentPosition();
                    mTotalPlayedMs = 0;
                    mPlaySeq++;
                    markSongPlayedOnce();
                    sendPlayMusicEvent();
                });
            } catch (Exception e) {
                // Keep the previous state untouched: callers decide how to surface the failure
                // 保持原状态不变，由调用方决定如何提示失败
                LogUtils.e("MusicControl", "playByUrl failed: " + url, e);
            }
        }
    }

    /**
     * Play a song by local file path.
     * 根据本地文件路径播放歌曲。
     *
     * @param path file path
     * @param path 文件路径
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public void play(String path) {
        if (requestFocus(true)) {
            try {
                // Before starting a new song, settle the previous song's partial duration (outside the prepare path, settle explicitly once)
                // 起播新歌前，先结算上一首中途时长（非 prepare 路径，显式结算一次）
                commitCurrentPlayDuration(false);
                mMediaPlayer.stop();
                mMediaPlayer.reset();
                mMediaPlayer.setDataSource(path);
                mMediaPlayer.setOnPreparedListener(mp -> {
                    applyAudioEffects();
                    mMediaPlayer.start();
                    mPlayState = MPS_PLAYING;
                    mLastPos = mMediaPlayer.getCurrentPosition();
                    mTotalPlayedMs = 0;
                    mPlaySeq++;
                    markSongPlayedOnce();
                    sendPlayMusicEvent();
                });
                mMediaPlayer.prepare();
            } catch (IOException e) {
                // The file may be missing or unreadable; keep the previous state for the caller to inspect
                // 文件可能丢失或不可读，保持原状态供调用方判断
                LogUtils.e("MusicControl", "play local file failed: " + path, e);
            }
        }
    }

    /**
     * Stop playing the song.
     * 停止播放歌曲。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public void stop() {
        // Stop: ended mid-song (idempotent)
        // 停止：中途结束（幂等）
        commitCurrentPlayDuration(false);
        if (mMediaPlayer.isPlaying()) {
            mMediaPlayer.stop();
        }
    }

    /**
     * Holds the current audio focus listener.
     * 保存当前的音频音频焦点监听器。
     */
    AudioManager.OnAudioFocusChangeListener audioFocusListener = new AudioManager.OnAudioFocusChangeListener() {
        /**
         * Callback for audio focus change.
         * 音频音频焦点切换的回调。
         * Notes:
         * 说明：
         * - Manages audio focus and audio output routing.
         * - 管理音频焦点与音频输出路由。
         * - Branches into 4 conditional paths for the different states.
         * - 根据状态分为 4 个条件分支。
         * @param focusChange focus change (int)
         * @param focusChange 音频焦点切换（int）
         */
        public void onAudioFocusChange(int focusChange) {
            if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                pause();
            } else if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
                if (mCurMusic != null && !mPlaylist.isEmpty()) {
                    resume();
                }
            } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                mAudioManager.abandonAudioFocus(audioFocusListener);
                pause();
            }
        }
    };

    /**
     * Request audio focus.
     * 请求音频焦点。
     * @param steal true = user-initiated playback, abandon the old focus and request again to improve preemption odds
     * @param steal true=用户主动播放，先放弃旧焦点重新申请，提升抢占成功率
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    private boolean requestFocus(boolean steal) {
        if (steal) {
            try {
                mAudioManager.abandonAudioFocus(audioFocusListener);
            } catch (Exception e) {
                // Focus may already be held by another client; requesting again below still works
                // 焦点可能已归其他客户端所有，下面重新请求仍然有效
                LogUtils.w("MusicControl", "abandon audio focus before steal failed", e);
            }
        }
        int result = mAudioManager.requestAudioFocus(audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN);
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    /**
     * Requests focus.
     * 请求音频焦点。
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    private boolean requestFocus() {
        return requestFocus(false);
    }

    /**
     * Play the song at the given position in the playlist.
     * 根据位置播放列表中的歌曲。
     *
     * @param pos index of the song in the list
     * @param pos 歌曲在列表中的索引
     * @return whether playback started successfully
     * @return 是否播放成功
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     */
    public boolean play(int pos) {
        if (requestFocus(true)) {
            if (mCurPlayIndex == pos) {
                if (!mMediaPlayer.isPlaying()) {
                    // Pause and resume
                    // 暂停恢复
                    return resume();
                } else {
                    pause();
                }
                return true;
            }
            if (!prepare(pos)) {
                return false;
            }
            return replay();
        } else {
            return false;
        }
    }

    /**
     * Get the index of the currently playing song.
     * 获取当前播放歌曲的索引。
     *
     * @return index of the currently playing song
     * @return 当前播放歌曲的索引
     */
    public int getCurPlayIndex() {
        return mCurPlayIndex;
    }

    /**
     * Ensures the index is within the playlist range.
     * 保证索引在播放列表索引范围内。
     *
     * @param index song index
     * @param index 歌曲索引
     * @return index after clamping to bounds
     * @return 修正边界后的索引
     */
    private int reviseIndex(int index) {
        if (index < 0) {
            index = mPlaylist.size() - 1;
        }
        if (index >= mPlaylist.size()) {
            index = 0;
        }
        return index;
    }

    /**
     * Get the current playback position.
     * 获取当前歌曲播放的位置。
     *
     * @return position of the song in the list
     * @return 获取歌曲在列表中的位置
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public int position() {
        if (mPlayState == MPS_PLAYING || mPlayState == MPS_PAUSE) {
            return mMediaPlayer.getCurrentPosition();
        }
        return 0;
    }

    /**
     * Get the current song's duration.
     * 获取当前歌曲的时长。
     *
     * @return song duration in milliseconds
     * @return 歌曲时长，单位：毫秒
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public int duration() {
        if (mPlayState == MPS_INVALID || mPlayState == MPS_NO_FILE) {
            return 0;
        }
        return mMediaPlayer.getDuration();
    }

    /**
     * Seek to the given progress and play the song.
     * 跳到指定进度播放歌曲。
     *
     * @param progress progress
     * @param progress 进度
     * @return whether the operation succeeded
     * @return 是否成功
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     */
    public boolean seekTo(int progress) {
        if (mPlayState == MPS_INVALID || mPlayState == MPS_NO_FILE) {
            return false;
        }
        int pro = reviseSeekValue(progress);
        int time = mMediaPlayer.getDuration();
        if (time <= 0) {
            return false;
        }
        int curTime = (int) ((float) pro / 100 * time);
        // Settle this real playback segment into the total before dragging, avoiding lost time when the base is overwritten
        // 拖动前先把这一段真实播放时长结算进累计，避免后面基准被覆盖导致丢时长
        if (mPlayState == MPS_PLAYING) {
            int nowPos = mMediaPlayer.getCurrentPosition();
            int delta = nowPos - mLastPos;
            if (delta > 0) {
                mTotalPlayedMs += delta;
            }
        }
        mMediaPlayer.seekTo(curTime);
        // Writes the base point from the player's actual position, avoiding progress snapping back when the proxied seek has not applied
        // 以播放器真实落点为准回写基准，避免代理 seek 未生效时进度弹回
        mLastPos = mMediaPlayer.getCurrentPosition();
        return true;
    }

    /**
     * Get the song's play mode.
     * 获取歌曲的播放模式。
     *
     * @return play mode
     * @return 播放模式
     */
    public int getPlayMode() {
        return mPlayMode;
    }

    /**
     * Set the song's play mode.
     * 设置歌曲的播放模式。
     *
     * @param mode play mode
     * @param mode 播放模式
     */
    public void setPlayMode(int mode) {
        this.mPlayMode = mode;
    }

    /**
     * Clear the playlist.
     * 清空播放列表。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public void clear() {
        // Ended mid-song (idempotent)
        // 中途结束（幂等）
        commitCurrentPlayDuration(false);
        releaseEffects();
        mMediaPlayer.stop();
        mMediaPlayer.reset();
    }

    /**
     * Get the buffered progress for online playback.
     * 获取在线播放时缓冲的进度。
     *
     * @return buffered progress for online playback
     * @return 在线播放时缓冲的进度
     */
    public int pendingProgress() {
        return mPendingProgress;
    }

    /**
     * OnConnectCompletionListener — Media playback.
     * OnConnectCompletionListener — 媒体播放。
     * Core playback controller: manages the MediaPlayer state machine, play queue and four play modes, progress timing and the seek gate, audio focus, bass boost and the 5-band equalizer, notifications and failure recovery.
     * 核心播放控制器：管理 MediaPlayer 状态机、播放队列与四种播放模式、进度计时与拖动闸门、音频焦点、低音增强与 5 段均衡器、通知栏与播放失败恢复。
     * Key behavior: Drives the audio player or playback service.
     * 关键行为：驱动音频播放器或播放服务。
     */
    public interface OnConnectCompletionListener {

        /**
         * Callback for connect completion.
         * 连接完成的回调。
         * Notes:
         * 说明：
         * - Drives the audio player or playback service.
         * - 驱动音频播放器或播放服务。
         * @param service service (IMediaService)
         * @param service 服务（IMediaService）
         */
        void onConnectCompletion(IMediaService service);
    }

    /**
     * Get the currently playing song.
     * 获取当前正在播放的歌曲。
     *
     * @return current song info
     * @return 当前歌曲信息
     */
    public Music getCurMusic() {
        return mCurMusic;
    }

    /**
     * Checks whether the current song is playing.
     * 检测当前歌曲是否正在播放中。
     *
     * @return whether a song is playing
     * @return 是否正在播放歌曲
     */
    public boolean isPlaying() {
        return mPlaying;
    }

    /**
     * Pause the currently playing song. Pausing only accumulates duration; nothing is persisted or reported.
     * 暂停当前歌曲的播放。暂停只累加时长，不入库、不上报事件。
     *
     * @return whether pausing succeeded
     * @return 是否暂停成功
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 5 conditional paths for the different states.
     * - 根据状态分为 5 个条件分支。
     */
    public boolean pause() {
        if (mSeeking) {
            // pause called while dragging: only accumulates duration, does not actually pause or flip state
            // 拖动中调用 pause：只累加时长，不真正暂停、不翻转状态
            if (mPlayState == MPS_PLAYING) {
                int nowPos = mMediaPlayer.getCurrentPosition();
                int delta = nowPos - mLastPos;
                if (delta > 0) {
                    mTotalPlayedMs += delta;
                }
                mLastPos = nowPos;
            }
            return true;
        }
        if (mPlayState != MPS_PLAYING) {
            return false;
        }
        int nowPos = mMediaPlayer.getCurrentPosition();
        int delta = nowPos - mLastPos;
        if (delta > 0) {
            mTotalPlayedMs += delta;
        }
        mMediaPlayer.pause();
        mPlayState = MPS_PAUSE;
        mLastPos = nowPos;
        sendPlayMusicEvent();
        return true;
    }

    /**
     * Play the previous song.
     * 播放上一首。
     *
     * @return whether the operation succeeded
     * @return 是否成功
     *
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    public boolean prev() {
        // Switch to previous: settlement happens inside prepare
        // 切上一首：结算由 prepare 内部完成
        switch (mPlayMode) {
            // list loop
            // 列表循环
            case AppConfig.MPM_PLAYLIST_LOOP:
                return moveLeft();
            // sequential
            // 顺序播放
            case AppConfig.MPM_SEQUENTIAL_PLAYBACK:
                if (mCurPlayIndex != 0) {
                    return moveLeft();
                } else {
                    return prepare(mCurPlayIndex) && replay();
                }
            // shuffle
            // 随机播放
            case AppConfig.MPM_SHUFFLE_PLAYBACK:
                int index = getRandomIndex();
                if (index != -1) {
                    mCurPlayIndex = index;
                } else {
                    mCurPlayIndex = 0;
                }
                if (prepare(mCurPlayIndex)) {
                    return replay();
                }
                return false;
            // single repeat
            // 单曲循环
            case MPM_SINGLE_TRACK_LOOP:
                return prepare(mCurPlayIndex) && replay();
            default:
                return false;
        }
    }

    /**
     * Play the next song.
     * 播放下一首。
     *
     * @return whether the operation succeeded
     * @return 是否成功
     *
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    public boolean next() {
        // Switch to next: settlement happens inside prepare
        // 切下一首：结算由 prepare 内部完成
        switch (mPlayMode) {
            // list loop
            // 列表循环
            case MPM_PLAYLIST_LOOP:
                return moveRight();
            // sequential
            // 顺序播放
            case AppConfig.MPM_SEQUENTIAL_PLAYBACK:
                if (mCurPlayIndex != mPlaylist.size() - 1) {
                    return moveRight();
                } else {
                    return prepare(mCurPlayIndex) && replay();
                }
            // shuffle
            // 随机播放
            case AppConfig.MPM_SHUFFLE_PLAYBACK:
                int index = getRandomIndex();
                if (index != -1) {
                    mCurPlayIndex = index;
                } else {
                    mCurPlayIndex = 0;
                }
                if (prepare(mCurPlayIndex)) {
                    return replay();
                }
                return false;
            // single repeat
            // 单曲循环
            case MPM_SINGLE_TRACK_LOOP:
                return prepare(mCurPlayIndex) && replay();
            default:
                return false;
        }
    }

    /**
     * Callback for completion.
     * 完成的回调。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * Annotations: @Override.
     * 注解：@Override。
     * @param mp parameter of type MediaPlayer
     * @param mp 类型为 MediaPlayer 的参数
     */
    @Override
    public void onCompletion(MediaPlayer mp) {
        // Song finished: counts as one song
        // 整首播放完毕：计入一首
        commitCurrentPlayDuration(true);
        RxBus.getInstance().post(new RefreshStatEvent());
        if (!mPlaylist.isEmpty()) {
            next();
        }
    }

    /**
     * Get the playback index for shuffle mode.
     * 随机播放模式下获取播放索引。
     *
     * @return playback index for shuffle mode
     * @return 随机模式的播放索引
     */
    private int getRandomIndex() {
        int size = mPlaylist.size();
        if (size == 0) {
            return -1;
        }
        return Math.abs(mRandom.nextInt() % size);
    }

    /**
     * Clamp buffered playback progress to a valid range.
     * 修正缓冲播放的进度在合理的范围内。
     *
     * @param progress progress after clamping to bounds
     * @param progress 修正边界后的进度
     *
     * @return the resulting int
     * @return 返回int
     */
    private int reviseSeekValue(int progress) {
        if (progress < 0) {
            progress = 0;
        } else if (progress > 100) {
            progress = 100;
        }
        return progress;
    }

    /**
     * Refresh the songs in the playlist.
     * 刷新播放列表的歌曲。
     *
     * @param playlist playlist
     * @param playlist 播放列表
     */
    public void refreshPlaylist(List<Music> playlist) {
        mPlaylist.clear();
        mPlaylist.addAll(playlist);
        if (mPlaylist.isEmpty()) {
            mPlayState = MPS_NO_FILE;
            mCurPlayIndex = -1;
        }
    }

    /**
     * Play the previous song in the current play mode.
     * 在当前播放模式下播放上一首。
     *
     * @return whether the operation succeeded
     * @return 是否成功
     */
    public boolean moveLeft() {
        if (mPlayState == MPS_NO_FILE) {
            return false;
        }
        mCurPlayIndex--;
        mCurPlayIndex = reviseIndex(mCurPlayIndex);
        if (!prepare(mCurPlayIndex)) {
            return false;
        }
        return replay();
    }

    /**
     * Play the next song in the current play mode.
     * 在当前播放模式下播放下一首。
     *
     * @return whether the operation succeeded
     * @return 是否成功
     */
    public boolean moveRight() {
        if (mPlayState == MPS_NO_FILE) {
            return false;
        }
        mCurPlayIndex++;
        mCurPlayIndex = reviseIndex(mCurPlayIndex);
        if (!prepare(mCurPlayIndex)) {
            return false;
        }
        return replay();
    }

    /**
     * Send a music play/pause broadcast.
     * 发送音乐播放/暂停的广播。
     *
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     */
    private void sendPlayMusicEvent() {
        setPlayState(mPlayState);
        RxBus.getInstance().post(new PlayMusicEvent(mPlayState, mPendingProgress));
        RxBus.getInstance().post(new RefreshHomeItemEvent());
    }

    /**
     * Get the current playback state.
     * 获取当前的播放状态。
     *
     * @return current playback state
     * @return 当前的播放状态
     */
    public int getPlayState() {
        return mPlayState;
    }

    /**
     * Get the playlist.
     * 获取播放列表。
     *
     * @return playlist
     * @return 播放列表
     */
    public List<Music> getPlaylist() {
        return mPlaylist;
    }

    /**
     * Exit media playback.
     * 退出媒体播放。
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     */
    public void exit() {
        // Ended mid-song (idempotent)
        // 中途结束（幂等）
        commitCurrentPlayDuration(false);
        releaseEffects();
        mMediaPlayer.stop();
        mMediaPlayer.release();
        // Give the audio focus back so other apps can resume playback
        // 归还音频焦点，让其它应用可以恢复播放
        mAudioManager.abandonAudioFocus(audioFocusListener);
        // Reset playback state so a recycled controller never reports stale values
        // 重置播放状态，避免控制器被回收后仍返回过期数据
        mPlayState = MPS_INVALID;
        mPlaying = false;
        mCurMusic = null;
        mPendingProgress = 0;
        mCurPlayIndex = -1;
        mPlaylist.clear();
    }

    /**
     * Finds the position of a song in the current playlist by its id.
     * 根据歌曲的ID，寻找出歌曲在当前播放列表中的位置。
     *
     * @param playlist playlist
     * @param playlist 播放列表
     * @param id song ID
     * @param id 歌曲ID
     * @return position of the song in the playlist
     * @return 歌曲在播放列表中的位置
     *
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     */
    public int seekPosById(List<Music> playlist, int id) {
        if (id == -1) {
            return -1;
        }
        int result = -1;
        if (playlist != null) {
            for (int i = 0; i < playlist.size(); i++) {
                if (id == playlist.get(i).songId) {
                    result = i;
                    break;
                }
            }
        }
        return result;
    }

    /**
     * Remove the given song from the play queue.
     * 从播放队列移除指定歌曲。
     * If the currently playing song is removed, playback stops and the duration is settled first.
     * 若移除的是当前正在播放的歌曲，则先停止播放并结算时长。
     * If another song is removed, it only leaves the queue and current playback is unaffected.
     * 若移除的是其它歌曲，仅从队列移除，不影响当前播放。
     *
     * @return whether anything was removed
     * @return 是否发生了移除
     *
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 9 conditional paths for the different states.
     * - 根据状态分为 9 个条件分支。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     */
    public boolean removeFromPlaylist(Music music) {
        if (music == null || music.data == null) return false;
        int index = -1;
        for (int i = 0; i < mPlaylist.size(); i++) {
            Music m = mPlaylist.get(i);
            if (m != null && music.data.equals(m.data)) {
                index = i;
                break;
            }
        }
        if (index == -1) return false;
        boolean isCurrent = (index == mCurPlayIndex);
        if (isCurrent) {
            // Delete the currently playing song: ended mid-song (idempotent)
            // 删除当前播放歌曲：中途结束（幂等）
            commitCurrentPlayDuration(false);
            if (mMediaPlayer.isPlaying()) {
                mMediaPlayer.stop();
            }
            releaseEffects();
            mMediaPlayer.reset();
        }
        mPlaylist.remove(index);
        if (isCurrent) {
            // Delete current: mark no-file only if the queue is empty; otherwise stay in the Removed state with the index moved to the new position so the caller decides the next song
            // 删当前：队列空了才置无文件；否则停在“已移除”状态，索引落到新位置，供上层决定播下一首
            if (mPlaylist.isEmpty()) {
                mPlayState = MPS_NO_FILE;
                mCurPlayIndex = -1;
                mCurMusic = null;
                mPlaying = false;
            } else {
                // Points the index at the same position after removal (clamped to the end), so the caller decides the next song
                // 让索引指向移除后的同一位置（越界则钳到末尾），供上层决定播下一首
                if (mCurPlayIndex >= mPlaylist.size()) {
                    mCurPlayIndex = mPlaylist.size() - 1;
                }
                mCurMusic = mPlaylist.get(mCurPlayIndex);
                mPlayState = MPS_PREPARE;
                mPlaying = false;
            }
        } else {
            // Delete non-current: only fix the index, current playback and mCurMusic stay unchanged
            // 删非当前：仅修正索引，当前播放与 mCurMusic 均不变
            if (index < mCurPlayIndex) {
                mCurPlayIndex--;
            }
        }
        sendPlayMusicEvent();
        return true;
    }

    /**
     * Settles the current song's played duration and dispatches analytics events.
     * 结算当前歌曲已播放时长，分发埋点事件。
     * The only settlement entry, idempotent: it leaves the PLAYING state immediately after settling to prevent double counting or reporting.
     * 唯一结算入口，具备幂等性：结算后立刻脱离 PLAYING 态，避免重复累加/重复上报。
     *
     * @param isComplete true = whole song finished, EVENT_TYPE_PLAY_FINISH_COMPLETE
     * @param isComplete true = 整首播放完成 EVENT_TYPE_PLAY_FINISH_COMPLETE
     * false = stopped midway EVENT_TYPE_PLAY_FINISH_PARTIAL
     * false = 中途停止 EVENT_TYPE_PLAY_FINISH_PARTIAL
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Branches into 13 conditional paths for the different states.
     * - 根据状态分为 13 个条件分支。
     */
    private void commitCurrentPlayDuration(boolean isComplete) {
        if (mCurMusic == null) {
            resetTimer();
            return;
        }
        if (mSeeking) {
            // While dragging: only accumulate deltas, no settlement, no state flip
            // 拖动中：只累加增量，不结算、不翻转状态
            if (mPlayState == MPS_PLAYING) {
                int nowPos = mMediaPlayer.getCurrentPosition();
                int delta = nowPos - mLastPos;
                if (delta > 0) {
                    mTotalPlayedMs += delta;
                }
                mLastPos = nowPos;
            }
            return;
        }
        // If currently playing, fold in the final delta and leave PLAYING immediately to stay idempotent
        // 如果当前正在播放，先把最后这一段增量算进去，并立刻脱离 PLAYING，保证幂等
        if (mPlayState == MPS_PLAYING) {
            int nowPos = mMediaPlayer.getCurrentPosition();
            int delta = nowPos - mLastPos;
            if (delta > 0) {
                mTotalPlayedMs += delta;
            }
            mPlayState = MPS_PAUSE;
        }
        long playedMs = mTotalPlayedMs;
        // Cap: prefers the real MediaPlayer duration, falling back to MediaStore duration
        // 封顶：优先用 MediaPlayer 真实时长，兜底用 MediaStore duration
        int realDuration = 0;
        try {
            realDuration = mMediaPlayer.getDuration();
        } catch (Exception e) {
            // Duration is only used to cap the played time; fall back to the MediaStore value
            // 时长只用于封顶已播时间，失败时回退使用 MediaStore 的时长
            LogUtils.w("MusicControl", "read player duration failed", e);
        }
        if (realDuration > 0) {
            playedMs = Math.min(playedMs, realDuration);
            mTotalPlayedMs = playedMs;
        } else if (mCurMusic.duration > 0) {
            playedMs = Math.min(playedMs, mCurMusic.duration);
            mTotalPlayedMs = playedMs;
        }
        if (!isComplete) {
            // The minimum-duration filter applies only to mid-song stops; full plays are exempt so very short audio is not swallowed
            // 中途停止才做最小有效过滤；整首放完不受此限制，避免极短音频被吞
            if (playedMs < MIN_VALID_PLAY_MS) {
                resetTimer();
                return;
            }
        } else {
            // Song finished: if the accumulated duration is clearly below the real duration (e.g. silent sections), correct it to the real duration so a full play counts
            // 整首播放完毕：若累计时长明显小于真实时长（如含静音段），按真实时长补正，保证完整播放有效
            if (realDuration > 0 && playedMs < realDuration / 2) {
                playedMs = realDuration;
            }
        }
        long fullDuration = realDuration > 0 ? realDuration : (mCurMusic.duration > 0 ? mCurMusic.duration : playedMs);
        // ===== achievement: fully played / switched away mid-song (idempotent, never double counts) =====
        // ===== 成就：完整播完 / 中途切走（本方法幂等，不会重复计数） =====
        if (isComplete) {
            AchHelper.INSTANCE.onFullyPlayed(mContext);
        } else {
            AchHelper.INSTANCE.onSkipped(mContext);
        }
        if (isComplete) {
            PlayStatManager.sendPlayEvent(EventType.EVENT_TYPE_PLAY_FINISH_COMPLETE, playedMs);
            PlayStatManager.addPlayRecord(mCurMusic.songId, mCurMusic.musicName, fullDuration, playedMs);
        } else {
            PlayStatManager.sendPlayEvent(EventType.EVENT_TYPE_PLAY_FINISH_PARTIAL, playedMs);
            PlayStatManager.addPartialPlayRecord(mCurMusic.songId, mCurMusic.musicName, fullDuration, playedMs);
        }
        resetTimer();
        RxBus.getInstance().post(new RefreshStatEvent());
    }
}