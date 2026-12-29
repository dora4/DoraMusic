/**
 * File: IMediaService.aidl
 * 文件：IMediaService.aidl
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: AIDL remote interface between the main process and the playback service: playback control, queue and current-song management, progress/seek gate, equalizer and bass boost, play mode and notification updates.
 * 职责：定义主进程与播放服务之间的 AIDL 远程接口：播放控制、播放队列与当前歌曲管理、进度/拖动闸门、均衡器与低音增强、播放模式、通知栏更新等全部跨进程方法。
 * Role: AIDL interface
 * 角色：AIDL 接口
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
// IMediaService.aidl
package site.doramusic.app.media;

import site.doramusic.app.db.Music;
import android.graphics.Bitmap;

interface IMediaService {

    /**
     * Starts playback at the given queue index.
     * 从给定队列索引开始播放。
     * @param pos position of the item in the list
     * @param pos 条目在列表中的位置
     * @return true when playback starts
     * @return 开始播放时返回 true
     */
    boolean play(int pos);
    /**
     * Plays the song with the given database id.
     * 播放指定数据库 ID 的歌曲。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @return true when playback starts
     * @return 开始播放时返回 true
     */
    boolean playById(int id);
    /**
     * Plays a local file directly, bypassing the play queue.
     * 直接播放本地文件，绕过播放队列。
     * @param path absolute file path
     * @param path 本地文件的绝对路径
     */
    void playByPath(String path);
    /**
     * Plays a remote URL, optionally with song metadata.
     * 播放远程链接，可选携带歌曲元数据。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @param url remote URL of the resource
     * @param url 资源的远程链接地址
     */
    void playByUrl(in Music music, String url);
    /**
     * Replays the current song from the beginning.
     * 从头重播当前歌曲。
     * @return true when replay starts
     * @return 开始重播时返回 true
     */
    boolean replay();
    /**
     * Pauses playback and records the effective listening duration.
     * 暂停播放并记录有效收听时长。
     * @return true when paused
     * @return 暂停成功时返回 true
     */
    boolean pause();
    /** True while dragging the seek bar: pausing only accumulates duration without flipping state, avoiding snap-back on release. */
    /** 拖动进度条期间为 true：暂停只累加时长，不翻转播放状态，避免松手回弹。 */
    boolean resume();
    /**
     * Switches to the previous song in the queue.
     * 切换到队列中的上一首歌曲。
     * @return true when playback switches
     * @return 切换成功时返回 true
     */
    boolean prev();
    /**
     * Switches to the next song according to the play mode.
     * 按播放模式切换到下一首歌曲。
     * @return true when playback switches
     * @return 切换成功时返回 true
     */
    boolean next();
    /**
     * Stops playback and releases the player resources.
     * 停止播放并释放播放器资源。
     */
    void stop();
    /**
     * Returns the total duration of the current song.
     * 返回当前歌曲的总时长。
     * @return duration in milliseconds
     * @return 时长（毫秒）
     */
    int duration();
    /**
     * Returns the current playback position.
     * 返回当前播放位置。
     * @return position in milliseconds
     * @return 位置（毫秒）
     */
    int position();
    /**
     * Returns the progress buffered while the seek bar is being dragged.
     * 返回拖动进度条期间缓存的进度。
     * @return pending progress value
     * @return 待处理的进度值
     */
    int pendingProgress();
    /**
     * Seeks to the given playback position.
     * 跳转到指定播放位置。
     * @param progress target progress value
     * @param progress 目标进度值
     * @return true when the seek is accepted
     * @return 接受跳转时返回 true
     */
    boolean seekTo(int progress);
    /** Seek bar drag gate, driven by the UI layer in onStart/onStopTrackingTouch. */
    /** 拖动进度条闸门，由 UI 层在 onStart/onStopTrackingTouch 中调用。 */
    void setSeeking(boolean seeking);
    /**
     * Returns whether the seek bar is currently being dragged.
     * 返回进度条当前是否正在被拖动。
     * @return true while dragging
     * @return 拖动中返回 true
     */
    boolean isSeeking();
    /**
     * Replaces the play queue with the given list.
     * 用给定列表替换播放队列。
     * @param playlist the list of songs
     * @param playlist 歌曲列表
     */
    void refreshPlaylist(in List<Music> playlist);
    /** Remove the given song from the play queue (does not stop current playback). */
    /** 从播放队列移除指定歌曲（不停止当前播放）。 */
    boolean removeFromPlaylist(in Music music);

    /**
     * Sets the bass boost strength.
     * 设置低音增强强度。
     * @param strength boost strength
     * @param strength 增强强度
     */
    void setBassBoost(int strength);
    /**
     * Sets the gain of each of the five equalizer bands.
     * 设置均衡器五个频段的增益。
     * @param bandLevels equalizer band levels
     * @param bandLevels 均衡器各频段增益
     */
    void setEqualizer(in int[] bandLevels);
    /**
     * Returns the center frequencies of the equalizer bands.
     * 返回均衡器各频段的中心频率。
     * @return frequencies in Hz
     * @return 频率（Hz）
     */
    int[] getEqualizerFreq();

    /**
     * Returns the current playback state constant.
     * 返回当前播放状态常量。
     * @return playback state constant
     * @return 播放状态常量
     */
    int getPlayState();
    /**
     * Returns the current play mode constant.
     * 返回当前播放模式常量。
     * @return play mode constant
     * @return 播放模式常量
     */
    int getPlayMode();
    /**
     * Switches the play mode and syncs the button state.
     * 切换播放模式并同步按钮状态。
     * @param mode the play mode to apply
     * @param mode 要应用的播放模式
     */
    void setPlayMode(int mode);
    /**
     * Returns the database id of the currently playing song.
     * 返回当前播放歌曲的数据库 ID。
     * @return song id
     * @return 歌曲 ID
     */
    int getCurMusicId();
    /**
     * Loads and switches to the given song as the current one.
     * 加载并切换为指定的当前歌曲。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     * @return true when loaded
     * @return 加载成功时返回 true
     */
    boolean loadCurMusic(in Music music);
    /**
     * Sets the current song reference without changing the player state.
     * 设置当前歌曲引用，不改变播放器状态。
     * @param music the target Music entity
     * @param music 目标歌曲实体
     */
    void setCurMusic(in Music music);
    /**
     * Returns the current song entity.
     * 返回当前歌曲实体。
     * @return the current Music entity
     * @return 当前歌曲实体
     */
    Music getCurMusic();
    /**
     * Returns the current play queue.
     * 返回当前播放队列。
     * @return list of queued songs
     * @return 队列中的歌曲列表
     */
    List<Music> getPlaylist();
    /**
     * Returns whether the player is currently playing.
     * 返回播放器当前是否正在播放。
     * @return true while playing
     * @return 播放中返回 true
     */
    boolean isPlaying();
    /**
     * Updates the cover and title of the foreground notification.
     * 更新前台通知的封面与标题。
     * @param bitmap image content
     * @param bitmap 图片内容
     * @param title title text
     * @param title 标题文本
     * @param name display name
     * @param name 显示名称
     */
    void updateNotification(in Bitmap bitmap, String title, String name);
    /**
     * Updates the favorite state shown in the notification.
     * 更新通知中显示的收藏状态。
     * @param favorite favorite (int)
     * @param favorite 收藏（int）
     */
    void updateFavorite(int favorite);
    /**
     * Cancels the playback notification.
     * 取消播放通知。
     */
    void cancelNotification();
}
