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
 * 音乐播放流程控制。
 */
public class MusicControl implements MediaPlayer.OnCompletionListener, AppConfig {

    private final Random mRandom;
    private int mPlayMode;
    private final MediaPlayerProxy mMediaPlayer;
    private final List<Music> mPlaylist;
    private final Context mContext;
    private int mCurPlayIndex;
    private int mPlayState;
    private int mPendingProgress;
    private Music mCurMusic;
    private boolean mPlaying;
    private final AudioManager mAudioManager;
    private final OrmDao<Music> mDao;
    private final PrefsManager mPrefsManager;

    /**
     * 拖动进度条期间为 true：暂停只累加时长不翻转状态，避免松手后进度弹回起点。
     */
    private boolean mSeeking = false;

    /**
     * 用于埋点计时：本次会话累计有效播放毫秒。
     */
    private int mLastPos;

    private long mTotalPlayedMs = 0;

    /** 成就：已为“累计播放歌曲”计过数的指纹，避免暂停恢复/拖动重复计数 */
    private String mCountedSongKey = null;

    /** 成就：起播序号，同一首重播也算新的一次播放 */
    private long mPlaySeq = 0;

    /**
     * 最小有效播放时长，过滤刷歌和误触（单位ms）。
     */
    private static final long MIN_VALID_PLAY_MS = 3000;

    private BassBoost bassBoost;
    private Equalizer equalizer;
    /** 当前音频效果所挂载的 audioSessionId，用于检测播放器会话重建后重新应用 */
    private int mEffectAudioSessionId = -1;
    /** 缓存均衡器分贝参数，供每次 prepare / 起播时自动重新挂载 */
    private int[] mEqualizerBandLevels = null;

    public MusicControl(Context context) {
        this.mContext = context;
        this.mAudioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        this.mPrefsManager = new PrefsManager(context);
        this.mPlayMode = MPM_PLAYLIST_LOOP;    // 默认列表循环
        this.mPlayState = MPS_NO_FILE;  // 默认没有音频文件播放
        this.mCurPlayIndex = -1;
        this.mPlaylist = new ArrayList<>();
        this.mDao = DaoFactory.INSTANCE.getDao(Music.class);
        this.mMediaPlayer = new MediaPlayerProxy();
        this.mMediaPlayer.setNeedCacheAudio(true);
        this.mMediaPlayer.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK); // 播放音频的时候加锁，防止CPU休眠
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build();
        this.mMediaPlayer.setAudioAttributes(attrs);
        this.mMediaPlayer.setOnCompletionListener(this);
        this.mRandom = new Random();
        this.mRandom.setSeed(System.currentTimeMillis());
    }

    /**
     * 重置计时器，清空本次会话计时数据。
     */
    private void resetTimer() {
        mTotalPlayedMs = 0;
        mLastPos = 0;
    }

    public void setSeeking(boolean seeking) {
        mSeeking = seeking;
    }

    public boolean isSeeking() {
        return mSeeking;
    }

    private void releaseEffects() {
        try {
            if (bassBoost != null) {
                bassBoost.release();
                bassBoost = null;
            }
        } catch (Exception ignore) {}
        try {
            if (equalizer != null) {
                equalizer.release();
                equalizer = null;
            }
        } catch (Exception ignore) {}
        mEffectAudioSessionId = -1;
    }

    /**
     * 用于设置重低音参数。
     *
     * @param strength 强度
     */
    public void setBassBoost(int strength) {
        try {
            if (mMediaPlayer == null) return;
            int audioSessionId = mMediaPlayer.getAudioSessionId();
            if (audioSessionId == AudioManager.AUDIO_SESSION_ID_GENERATE || audioSessionId < 0) {
                LogUtils.e("BassBoost 初始化失败：无效的 audioSessionId");
                return;
            }
            // 避免重复创建
            if (bassBoost != null) {
                bassBoost.release();
                bassBoost = null;
            }
            bassBoost = new BassBoost(0, audioSessionId);
            if (bassBoost.getStrengthSupported()) {
                BassBoost.Settings settings = new BassBoost.Settings();
                settings.strength = (short) Math.max(0, Math.min(1000, strength)); // 限制范围
                bassBoost.setProperties(settings);
            }
            bassBoost.setEnabled(true);
            mEffectAudioSessionId = audioSessionId;
            bassBoost.setParameterListener((effect, status, param, value) -> {
                LogUtils.i("重低音参数改变");
            });
            LogUtils.i("BassBoost 初始化成功，强度=" + strength);
        } catch (Exception e) {
            LogUtils.e("BassBoost 初始化异常：" + e.getMessage());
        }
    }

    /**
     * 获取均衡器支持的频率。频段只与设备实现有关，使用全局 session 0 查询，
     * 避免播放器 reset 后 audioSessionId 尚未生成时查询失败。
     *
     * @return 均衡器支持的频率列表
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
            LogUtils.e("获取均衡器频率失败：" + e.getMessage());
            return new int[0];
        } finally {
            if (tempEq != null) {
                try {
                    tempEq.release();
                } catch (Exception ignore) {}
            }
        }
    }

    /**
     * 设置均衡器参数。记住参数并在当前 audioSessionId 有效时立即挂载；
     * 若此时播放器尚未 prepare，会在之后 prepare / 起播时自动重新应用。
     *
     * @param bandLevels 均衡器参数
     */
    public void setEqualizer(int[] bandLevels) {
        mEqualizerBandLevels = bandLevels == null ? null : bandLevels.clone();
        applyEqualizer();
    }

    /** 按缓存的均衡器参数挂载/更新音效实例 */
    private void applyEqualizer() {
        if (mMediaPlayer == null || mEqualizerBandLevels == null || mEqualizerBandLevels.length == 0) {
            return;
        }
        int audioSessionId = mMediaPlayer.getAudioSessionId();
        if (audioSessionId == AudioManager.AUDIO_SESSION_ID_GENERATE || audioSessionId < 0) {
            return;
        }
        if (!hasNonZero(mEqualizerBandLevels)) {
            // 全 0 相当于关闭，释放效果避免无谓占用
            releaseEqualizer();
            return;
        }
        // 同一会话复用已挂载实例，仅更新各段增益；播放中销毁并重建同 session 的
        // Equalizer 会让两个同优先级效果短暂共存，容易触发 native 层崩溃闪退
        if (equalizer != null && mEffectAudioSessionId == audioSessionId) {
            try {
                setEqualizerBandLevels(equalizer, mEqualizerBandLevels);
                if (!equalizer.getEnabled()) {
                    equalizer.setEnabled(true);
                }
                return;
            } catch (Exception e) {
                LogUtils.e("Equalizer 更新参数异常，重新挂载：" + e.getMessage());
                releaseEqualizer();
            }
        }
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
            LogUtils.e("Equalizer 挂载异常：" + e.getMessage());
            releaseEqualizer();
        }
    }

    private void releaseEqualizer() {
        try {
            if (equalizer != null) {
                equalizer.release();
            }
        } catch (Exception ignore) {}
        equalizer = null;
    }

    /** 把 5 段自定义分贝值（-12~12）换算并钳制到设备实际支持范围内 */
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

    private static boolean hasNonZero(int[] levels) {
        for (int level : levels) {
            if (level != 0) return true;
        }
        return false;
    }

    /**
     * 在播放器 prepare 完成、audioSessionId 有效后，按已保存设置重新挂载重低音与均衡器。
     * MediaPlayer.reset() 会重建 audioSessionId，必须在 reset 之后、起播之前调用，
     * 否则效果会挂到旧会话而失效（表现为播放一会后音效消失）。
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
            } catch (Exception ignore) {
                return;
            }
        }
        applyEqualizer();
    }

    /** 起播/恢复时兜底：会话被系统重建或效果丢失则重新挂载 */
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
     * 保存最近播放。
     *
     * @param music 最近播放的歌曲
     */
    private void saveRecentMusic(Music music) {
        // 更新本地缓存歌曲
        music.lastPlayTime = System.currentTimeMillis();
        mDao.update(WhereBuilder.Companion.create().addWhereEqualTo(OrmTable.INDEX_ID, music.id), music);
    }

    /**
     * 设置播放状态。
     *
     * @param playState 播放状态
     */
    public void setPlayState(int playState) {
        mPlaying = playState == MPS_PLAYING;
    }

    /**
     * 准备当前要播放的歌曲。
     *
     * @param music 歌曲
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
     * 修改当前播放歌曲的信息。
     *
     * @param music 歌曲
     */
    public void setCurMusic(Music music) {
        this.mPlaylist.set(mCurPlayIndex, music);
        this.mCurMusic = music;
    }

    /**
     * 缓冲准备。
     * 唯一结算点：切换前在此结算上一首中途时长。
     *
     * 从 pos 起向后查找首个本地文件仍存在的歌曲；若目标歌曲文件已被删除
     * 或无法解码，则自动跳过、继续尝试下一首，避免把坏路径交给
     * MediaPlayer.setDataSource 触发 native 崩溃，同时实现「跳过并自动播放下一首」。
     *
     * @param pos 歌曲在列表中的起始索引
     * @return 是否缓冲成功
     */
    public boolean prepare(int pos) {
        int size = mPlaylist.size();
        if (pos == -1 || pos >= size) {
            return false;
        }
        // 切歌：中途结束（内部幂等，重复调用不会重复累加）
        commitCurrentPlayDuration(false);
        releaseEffects();
        boolean unplayableChanged = false;
        for (int candidate = pos; candidate < size; candidate++) {
            Music music = mPlaylist.get(candidate);
            String path = music == null ? null : music.data;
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
                // 文件损坏或解码失败：跳过尝试下一首，不递归，避免栈溢出
                LogUtils.e("跳过无法播放的歌曲：" + path + " " + e.getMessage());
                mPlayState = MPS_INVALID;
                unplayableChanged |= UnplayableSongs.markUnplayable(path);
                continue;
            }
            // 能正常准备播放：清除「无法播放」标记，下次列表 item 恢复正常
            unplayableChanged |= UnplayableSongs.markPlayable(path);
            // 必须在 prepare 完成后挂载音效：reset 会重建 audioSessionId，
            // 之前提前挂载会绑到已失效的旧会话，导致播放一会后音效消失
            applyAudioEffects();
            mCurMusic = mPlaylist.get(mCurPlayIndex);
            // 成就：切到新的一首，清计数指纹，让接下来真正起播时必定计一次
            mCountedSongKey = null;
            sendPlayMusicEvent();
            if (unplayableChanged) {
                RxBus.getInstance().post(new UnplayableSongsChangedEvent());
            }
            return true;
        }
        // 后面已无可播放的歌曲
        mPlayState = MPS_NO_FILE;
        if (unplayableChanged) {
            RxBus.getInstance().post(new UnplayableSongsChangedEvent());
        }
        return false;
    }

    /** 本地音频路径是否存在且为文件；非本地路径（content://、网络）返回 true 交给播放器处理 */
    private boolean isLocalFileExists(String path) {
        if (path.startsWith("content://") || path.startsWith("http://")
                || path.startsWith("https://") || path.startsWith("rtsp://")) {
            return true;
        }
        return new File(path).isFile();
    }

    /**
     * 成就专用：起播即计一次“累计播放歌曲”（PLAYED_SONGS）。
     * 不参与任何播放逻辑；不设时长门槛，只要真正 start 就算。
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
     * 内部重播方法。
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
            // ===== 成就：起播即计一次播放 =====
            mPlaySeq++;
            markSongPlayedOnce();
            sendPlayMusicEvent();
            return true;
        }
        return false;
    }

    /**
     * 暂停恢复播放。若当前处于 PREPARE（loadCurMusic 后未 start）或
     * 被 commitCurrentPlayDuration  Flip 回 PAUSE 但播放器实际已停，
     * 都从这里兜底起播，不再硬性要求 mPlayState == MPS_PAUSE。
     */
    public boolean resume() {
        if (!requestFocus(true)) {
            return false;
        }
        // 未加载任何有效音频：直接放弃
        if (mPlayState == MPS_INVALID || mPlayState == MPS_NO_FILE) {
            return false;
        }
        if (mCurPlayIndex < 0 || mCurPlayIndex >= mPlaylist.size()) {
            return false;
        }
        // 关键：PREPARE 状态（冷启动 loadCurMusic 后第一次点播放）也允许 start
        if (mPlayState != MPS_PAUSE && mPlayState != MPS_PREPARE) {
            return false;
        }
        try {
            ensureAudioEffects();
            mMediaPlayer.start();
        } catch (IllegalStateException e) {
            // 极端情况下播放器已被 reset，退回完整播放流程
            LogUtils.e("resume start 失败，回退 playById：" + e.getMessage());
            return replay();
        }
        mPlayState = MPS_PLAYING;
        mCurMusic = mPlaylist.get(mCurPlayIndex);
        // PREPARE → PLAYING 属于首次起播，重置计时；PAUSE → PLAYING 只挪基准点
        boolean firstStart = (mLastPos == 0 && mTotalPlayedMs == 0);
        if (mLastPos == 0 && mTotalPlayedMs == 0) {
            // 首次起播，保持 resetTimer 后的初值即可
            mLastPos = mMediaPlayer.getCurrentPosition();
        } else {
            mLastPos = mMediaPlayer.getCurrentPosition();
        }
        // ===== 成就：暂停恢复不计入“累计播放歌曲”，只有真正起播才计（见 markSongPlayedOnce） =====
        saveRecentMusic(mCurMusic);
        sendPlayMusicEvent();
        return true;
    }

    /**
     * 重播当前歌曲（从头播放，会重置计时）。
     */
    public boolean replay() {
        if (mCurPlayIndex < 0 || mCurPlayIndex >= mPlaylist.size()) {
            return false;
        }
        // 重播属于重新从头放，结算由 prepare 内部完成
        if (!prepare(mCurPlayIndex)) {
            return false;
        }
        return startNewPlay();
    }

    /**
     * 根据歌曲的id来播放。
     *
     * @param id 歌曲ID
     * @return 是否播放成功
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
     * 根据URL播放歌曲。
     *
     * @param music 歌曲信息
     * @param url 歌曲链接
     */
    public void playByUrl(Music music, String url) {
        if (requestFocus(true)) {
            try {
                // 起播新歌前，先结算上一首中途时长（非 prepare 路径，显式结算一次）
                commitCurrentPlayDuration(false);
                mMediaPlayer.setAudioCachePath(music.data);
                mMediaPlayer.setOnCachedProgressUpdateListener(new MediaPlayerProxy.OnCachedProgressUpdateListener() {
                    @Override
                    public void updateCachedProgress(int progress) {
                        mPendingProgress = progress;
                    }
                });
                String localProxyUrl = mMediaPlayer.getLocalURLAndSetRemoteSocketAddress(url);
                mPlaylist.add(mCurPlayIndex, music);    // 插入到当前播放位置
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
                e.printStackTrace();
            }
        }
    }

    /**
     * 根据本地文件路径播放歌曲。
     *
     * @param path 文件路径
     */
    public void play(String path) {
        if (requestFocus(true)) {
            try {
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
                e.printStackTrace();
            }
        }
    }

    /**
     * 停止播放歌曲。
     */
    public void stop() {
        // 停止：中途结束（幂等）
        commitCurrentPlayDuration(false);
        if (mMediaPlayer.isPlaying()) {
            mMediaPlayer.stop();
        }
    }

    AudioManager.OnAudioFocusChangeListener audioFocusListener = new AudioManager.OnAudioFocusChangeListener() {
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
     * 请求音频焦点。
     * @param steal true=用户主动播放，先放弃旧焦点重新申请，提升抢占成功率
     */
    private boolean requestFocus(boolean steal) {
        if (steal) {
            try {
                mAudioManager.abandonAudioFocus(audioFocusListener);
            } catch (Exception ignore) {
            }
        }
        int result = mAudioManager.requestAudioFocus(audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN);
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private boolean requestFocus() {
        return requestFocus(false);
    }

    /**
     * 根据位置播放列表中的歌曲。
     *
     * @param pos 歌曲在列表中的索引
     * @return 是否播放成功
     */
    public boolean play(int pos) {
        if (requestFocus(true)) {
            if (mCurPlayIndex == pos) {
                if (!mMediaPlayer.isPlaying()) {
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
     * 获取当前播放歌曲的索引。
     *
     * @return 当前播放歌曲的索引
     */
    public int getCurPlayIndex() {
        return mCurPlayIndex;
    }

    /**
     * 保证索引在播放列表索引范围内。
     *
     * @param index 歌曲索引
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
     * 获取当前歌曲播放的位置。
     *
     * @return 获取歌曲在列表中的位置
     */
    public int position() {
        if (mPlayState == MPS_PLAYING || mPlayState == MPS_PAUSE) {
            return mMediaPlayer.getCurrentPosition();
        }
        return 0;
    }

    /**
     * 获取当前歌曲的时长。
     *
     * @return 歌曲时长，单位：毫秒
     */
    public int duration() {
        if (mPlayState == MPS_INVALID || mPlayState == MPS_NO_FILE) {
            return 0;
        }
        return mMediaPlayer.getDuration();
    }

    /**
     * 跳到指定进度播放歌曲。
     *
     * @param progress 进度
     * @return 是否成功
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
        // 拖动前先把这一段真实播放时长结算进累计，避免后面基准被覆盖导致丢时长
        if (mPlayState == MPS_PLAYING) {
            int nowPos = mMediaPlayer.getCurrentPosition();
            int delta = nowPos - mLastPos;
            if (delta > 0) {
                mTotalPlayedMs += delta;
            }
        }
        mMediaPlayer.seekTo(curTime);
        // 以播放器真实落点为准回写基准，避免代理 seek 未生效时进度弹回
        mLastPos = mMediaPlayer.getCurrentPosition();
        return true;
    }

    /**
     * 获取歌曲的播放模式。
     *
     * @return 播放模式
     */
    public int getPlayMode() {
        return mPlayMode;
    }

    /**
     * 设置歌曲的播放模式。
     *
     * @param mode 播放模式
     */
    public void setPlayMode(int mode) {
        this.mPlayMode = mode;
    }

    /**
     * 清空播放列表。
     */
    public void clear() {
        // 中途结束（幂等）
        commitCurrentPlayDuration(false);
        releaseEffects();
        mMediaPlayer.stop();
        mMediaPlayer.reset();
    }

    /**
     * 获取在线播放时缓冲的进度。
     *
     * @return 在线播放时缓冲的进度
     */
    public int pendingProgress() {
        return mPendingProgress;
    }

    public interface OnConnectCompletionListener {

        void onConnectCompletion(IMediaService service);
    }

    /**
     * 获取当前正在播放的歌曲。
     *
     * @return 当前歌曲信息
     */
    public Music getCurMusic() {
        return mCurMusic;
    }

    /**
     * 检测当前歌曲是否正在播放中。
     *
     * @return 是否正在播放歌曲
     */
    public boolean isPlaying() {
        return mPlaying;
    }

    /**
     * 暂停当前歌曲的播放。暂停只累加时长，不入库、不上报事件。
     *
     * @return 是否暂停成功
     */
    public boolean pause() {
        if (mSeeking) {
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
     * 播放上一首。
     *
     * @return 是否成功
     */
    public boolean prev() {
        // 切上一首：结算由 prepare 内部完成
        switch (mPlayMode) {
            case AppConfig.MPM_PLAYLIST_LOOP:    // 列表循环
                return moveLeft();
            case AppConfig.MPM_SEQUENTIAL_PLAYBACK:    // 顺序播放
                if (mCurPlayIndex != 0) {
                    return moveLeft();
                } else {
                    return prepare(mCurPlayIndex) && replay();
                }
            case AppConfig.MPM_SHUFFLE_PLAYBACK:   // 随机播放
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
            case MPM_SINGLE_TRACK_LOOP:  // 单曲循环
                return prepare(mCurPlayIndex) && replay();
            default:
                return false;
        }
    }

    /**
     * 播放下一首。
     *
     * @return 是否成功
     */
    public boolean next() {
        // 切下一首：结算由 prepare 内部完成
        switch (mPlayMode) {
            case MPM_PLAYLIST_LOOP:    // 列表循环
                return moveRight();
            case AppConfig.MPM_SEQUENTIAL_PLAYBACK:    // 顺序播放
                if (mCurPlayIndex != mPlaylist.size() - 1) {
                    return moveRight();
                } else {
                    return prepare(mCurPlayIndex) && replay();
                }
            case AppConfig.MPM_SHUFFLE_PLAYBACK:   // 随机播放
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
            case MPM_SINGLE_TRACK_LOOP:  // 单曲循环
                return prepare(mCurPlayIndex) && replay();
            default:
                return false;
        }
    }

    @Override
    public void onCompletion(MediaPlayer mp) {
        // 整首播放完毕：计入一首
        commitCurrentPlayDuration(true);
        RxBus.getInstance().post(new RefreshStatEvent());
        if (!mPlaylist.isEmpty()) {
            next();
        }
    }

    /**
     * 随机播放模式下获取播放索引。
     *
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
     * 修正缓冲播放的进度在合理的范围内。
     *
     * @param progress 修正边界后的进度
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
     * 刷新播放列表的歌曲。
     *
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
     * 在当前播放模式下播放上一首。
     *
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
     * 在当前播放模式下播放下一首。
     *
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
     * 发送音乐播放/暂停的广播。
     */
    private void sendPlayMusicEvent() {
        setPlayState(mPlayState);
        RxBus.getInstance().post(new PlayMusicEvent(mPlayState, mPendingProgress));
        RxBus.getInstance().post(new RefreshHomeItemEvent());
    }

    /**
     * 获取当前的播放状态。
     *
     * @return 当前的播放状态
     */
    public int getPlayState() {
        return mPlayState;
    }

    /**
     * 获取播放列表。
     *
     * @return 播放列表
     */
    public List<Music> getPlaylist() {
        return mPlaylist;
    }

    /**
     * 退出媒体播放。
     */
    public void exit() {
        // 中途结束（幂等）
        commitCurrentPlayDuration(false);
        releaseEffects();
        mMediaPlayer.stop();
        mMediaPlayer.release();
        mCurPlayIndex = -1;
        mPlaylist.clear();
    }

    /**
     * 根据歌曲的ID，寻找出歌曲在当前播放列表中的位置。
     *
     * @param playlist 播放列表
     * @param id 歌曲ID
     * @return 歌曲在播放列表中的位置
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
     * 从播放队列移除指定歌曲。
     * 若移除的是当前正在播放的歌曲，则先停止播放并结算时长。
     * 若移除的是其它歌曲，仅从队列移除，不影响当前播放。
     *
     * @return 是否发生了移除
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
            // 删当前：队列空了才置无文件；否则停在“已移除”状态，索引落到新位置，供上层决定播下一首
            if (mPlaylist.isEmpty()) {
                mPlayState = MPS_NO_FILE;
                mCurPlayIndex = -1;
                mCurMusic = null;
                mPlaying = false;
            } else {
                // 让索引指向移除后的同一位置（越界则钳到末尾），供上层决定播下一首
                if (mCurPlayIndex >= mPlaylist.size()) {
                    mCurPlayIndex = mPlaylist.size() - 1;
                }
                mCurMusic = mPlaylist.get(mCurPlayIndex);
                mPlayState = MPS_PREPARE;
                mPlaying = false;
            }
        } else {
            // 删非当前：仅修正索引，当前播放与 mCurMusic 均不变
            if (index < mCurPlayIndex) {
                mCurPlayIndex--;
            }
        }
        sendPlayMusicEvent();
        return true;
    }

    /**
     * 结算当前歌曲已播放时长，分发埋点事件。
     * 唯一结算入口，具备幂等性：结算后立刻脱离 PLAYING 态，避免重复累加/重复上报。
     *
     * @param isComplete true = 整首播放完成 EVENT_TYPE_PLAY_FINISH_COMPLETE
     *                   false = 中途停止 EVENT_TYPE_PLAY_FINISH_PARTIAL
     */
    private void commitCurrentPlayDuration(boolean isComplete) {
        if (mCurMusic == null) {
            resetTimer();
            return;
        }
        if (mSeeking) {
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
        // 封顶：优先用 MediaPlayer 真实时长，兜底用 MediaStore duration
        int realDuration = 0;
        try {
            realDuration = mMediaPlayer.getDuration();
        } catch (Exception ignore) {
        }
        if (realDuration > 0) {
            playedMs = Math.min(playedMs, realDuration);
            mTotalPlayedMs = playedMs;
        } else if (mCurMusic.duration > 0) {
            playedMs = Math.min(playedMs, mCurMusic.duration);
            mTotalPlayedMs = playedMs;
        }
        if (!isComplete) {
            // 中途停止才做最小有效过滤；整首放完不受此限制，避免极短音频被吞
            if (playedMs < MIN_VALID_PLAY_MS) {
                resetTimer();
                return;
            }
        } else {
            // 整首播放完毕：若累计时长明显小于真实时长（如含静音段），按真实时长补正，保证完整播放有效
            if (realDuration > 0 && playedMs < realDuration / 2) {
                playedMs = realDuration;
            }
        }
        long fullDuration = realDuration > 0 ? realDuration : (mCurMusic.duration > 0 ? mCurMusic.duration : playedMs);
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