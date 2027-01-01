/**
 * File: Music.java
 * 文件：Music.java
 * Package: site.doramusic.app.db
 * 包名：site.doramusic.app.db
 * Responsibility: Song ORM table and Parcelable entity: maps MediaStore scan fields plus favorite, recently played and pinyin search keys, with version migrations, AIDL Parcel transport and comparators.
 * 职责：歌曲 ORM 表与 Parcelable 实体：映射 MediaStore 扫描字段与收藏、最近播放、拼音检索键等业务字段，定义版本迁移、AIDL Parcel 传递与排序比较。
 * Role: Data access / persistence
 * 角色：数据访问与持久化
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.db;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

import dora.db.constraint.AssignType;
import dora.db.constraint.PrimaryKey;
import dora.db.migration.OrmMigration;
import dora.db.table.Column;
import dora.db.table.Ignore;
import dora.db.table.OrmTable;
import dora.db.table.Since;
import dora.db.table.Table;
import site.doramusic.app.sort.Sort;

/**
 * Song table.
 * 歌曲表。
 *
 * Song ORM table and Parcelable entity: maps MediaStore scan fields plus favorite, recently played and pinyin search keys, with version migrations, AIDL Parcel transport and comparators.
 * 歌曲 ORM 表与 Parcelable 实体：映射 MediaStore 扫描字段与收藏、最近播放、拼音检索键等业务字段，定义版本迁移、AIDL Parcel 传递与排序比较。
 * Annotations: @Table.
 * 注解：@Table。
 * Main members: COLUMN_ID, COLUMN_SONG_ID, COLUMN_ALBUM_ID, COLUMN_ALBUM_NAME, COLUMN_DURATION, COLUMN_MUSIC_NAME, COLUMN_ARTIST, COLUMN_DATA.
 * 主要成员：COLUMN_ID、COLUMN_SONG_ID、COLUMN_ALBUM_ID、COLUMN_ALBUM_NAME、COLUMN_DURATION、COLUMN_MUSIC_NAME、COLUMN_ARTIST、COLUMN_DATA。
 * Key behavior: Queries MediaStore through a ContentResolver; Reads or writes the local ORM/SQLite database.
 * 关键行为：通过 ContentResolver 查询系统媒体库 MediaStore；读写本地 ORM/SQLite 数据库。
 */
@Table("music_v2")
public class Music implements OrmTable, Parcelable, Sort {

    /**
     * column ID: used by putInt; immutable constant; initialized to "_id".
     * 列 ID：被 putInt 使用；不可变常量；初始值为 "_id"。
     */
    public static final String COLUMN_ID = "_id";

    /**
     * column song ID: used by putInt; immutable constant; initialized to "song_id".
     * 列歌曲 ID：被 putInt 使用；不可变常量；初始值为 "song_id"。
     */
    public static final String COLUMN_SONG_ID = "song_id";

    /**
     * column album ID: immutable constant; initialized to "album_id".
     * 列专辑 ID：不可变常量；初始值为 "album_id"。
     */
    public static final String COLUMN_ALBUM_ID = "album_id";

    /**
     * column album name: immutable constant; initialized to "album_name".
     * 列专辑名称：不可变常量；初始值为 "album_name"。
     */
    public static final String COLUMN_ALBUM_NAME = "album_name";

    /**
     * column duration: immutable constant; initialized to "duration".
     * 列时长：不可变常量；初始值为 "duration"。
     */
    public static final String COLUMN_DURATION = "duration";

    /**
     * column music name: immutable constant; initialized to "music_name".
     * 列歌曲名称：不可变常量；初始值为 "music_name"。
     */
    public static final String COLUMN_MUSIC_NAME = "music_name";

    /**
     * column artist: immutable constant; initialized to "artist".
     * 列歌手：不可变常量；初始值为 "artist"。
     */
    public static final String COLUMN_ARTIST = "artist";

    /**
     * column data: immutable constant; initialized to "data".
     * 列数据：不可变常量；初始值为 "data"。
     */
    public static final String COLUMN_DATA = "data";

    /**
     * column folder: immutable constant; initialized to "folder".
     * 列文件夹：不可变常量；初始值为 "folder"。
     */
    public static final String COLUMN_FOLDER = "folder";

    /**
     * column music name key: immutable constant; initialized to "music_name_key".
     * 列歌曲名称键：不可变常量；初始值为 "music_name_key"。
     */
    public static final String COLUMN_MUSIC_NAME_KEY = "music_name_key";

    /**
     * column artist key: immutable constant; initialized to "artist_key".
     * 列歌手键：不可变常量；初始值为 "artist_key"。
     */
    public static final String COLUMN_ARTIST_KEY = "artist_key";

    /**
     * column favorite: immutable constant; initialized to "favorite".
     * 列收藏：不可变常量；初始值为 "favorite"。
     */
    public static final String COLUMN_FAVORITE = "favorite";

    /**
     * column last play time: immutable constant; initialized to "last_play_time".
     * 列最后一个播放 time：不可变常量；初始值为 "last_play_time"。
     */
    public static final String COLUMN_LAST_PLAY_TIME = "last_play_time";

    /**
     * is favorite: immutable constant; initialized to 1.
     * 判断收藏：不可变常量；初始值为 1。
     */
    public static final int IS_FAVORITE = 1;

    /**
     * The _id in the database.
     * 数据库中的_id。
     */
    @Column(COLUMN_ID)
    @PrimaryKey(AssignType.AUTO_INCREMENT)
    public int id;

    /**
     * song ID: used by putInt; maps to database column COLUMN_SONG_ID; initialized to -1.
     * 歌曲 ID：被 putInt 使用；映射到数据库列 COLUMN_SONG_ID；初始值为 -1。
     */
    @Column(COLUMN_SONG_ID)
    public int songId = -1;

    /**
     * album ID: maps to database column COLUMN_ALBUM_ID; initialized to -1.
     * 专辑 ID：映射到数据库列 COLUMN_ALBUM_ID；初始值为 -1。
     */
    @Column(COLUMN_ALBUM_ID)
    public int albumId = -1;

    /**
     * Album name.
     * 专辑名称。
     * <p>
     * Written directly from MediaStore.Audio.Media.ALBUM during scanning,
     * 扫描时直接从 MediaStore.Audio.Media.ALBUM 写入，
     * The album page (Album) is derived from this and no longer resolves via MediaStore.Albums._ID,
     * 专辑页（Album）据此派生，不再依赖 MediaStore.Albums._ID 反查，
     * Avoids "Unknown album" on devices where ALBUM_ID cannot be joined to Albums._ID.
     * 避免部分机型上 ALBUM_ID 与 Albums._ID 关联不上导致“未知专辑”。
     * </p>
     */
    @Since(version = 9)
    @Column(COLUMN_ALBUM_NAME)
    public String albumName;

    /**
     * duration: maps to database column COLUMN_DURATION.
     * 时长：映射到数据库列 COLUMN_DURATION。
     */
    @Column(COLUMN_DURATION)
    public int duration;

    /**
     * music name: maps to database column COLUMN_MUSIC_NAME.
     * 歌曲名称：映射到数据库列 COLUMN_MUSIC_NAME。
     */
    @Column(COLUMN_MUSIC_NAME)
    public String musicName;

    /**
     * artist: maps to database column COLUMN_ARTIST.
     * 歌手：映射到数据库列 COLUMN_ARTIST。
     */
    @Column(COLUMN_ARTIST)
    public String artist;

    /**
     * data: maps to database column COLUMN_DATA.
     * 数据：映射到数据库列 COLUMN_DATA。
     */
    @Column(COLUMN_DATA)
    public String data;

    /**
     * folder: maps to database column COLUMN_FOLDER.
     * 文件夹：映射到数据库列 COLUMN_FOLDER。
     */
    @Column(COLUMN_FOLDER)
    public String folder;

    /**
     * music name key: maps to database column COLUMN_MUSIC_NAME_KEY.
     * 歌曲名称键：映射到数据库列 COLUMN_MUSIC_NAME_KEY。
     */
    @Column(COLUMN_MUSIC_NAME_KEY)
    public String musicNameKey;

    /**
     * artist key: maps to database column COLUMN_ARTIST_KEY.
     * 歌手键：映射到数据库列 COLUMN_ARTIST_KEY。
     */
    @Column(COLUMN_ARTIST_KEY)
    public String artistKey;

    /**
     * favorite: maps to database column COLUMN_FAVORITE.
     * 收藏：映射到数据库列 COLUMN_FAVORITE。
     */
    @Column(COLUMN_FAVORITE)
    public int favorite;

    /**
     * last play time: maps to database column COLUMN_LAST_PLAY_TIME.
     * 最后一个播放 time：映射到数据库列 COLUMN_LAST_PLAY_TIME。
     */
    @Column(COLUMN_LAST_PLAY_TIME)
    public long lastPlayTime;

    /**
     * sort letter: excluded from ORM mapping.
     * 排序首字母：不参与 ORM 映射。
     */
    @Ignore
    private String sortLetter;

    /**
     * type: excluded from ORM mapping.
     * 类型：不参与 ORM 映射。
     */
    @Ignore
    private Type type;

    /**
     * Cover path, used by online songs.
     * 封面路径，在线歌曲用。
     */
    @Ignore
    private String coverPath;

    /**
     * Returns migrations.
     * 返回migrations。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * Annotations: @NonNull, @Override.
     * 注解：@NonNull, @Override。
     * @return the resulting orm migration
     * @return 返回orm migration[]
     */
    @NonNull
    @Override
    public OrmMigration[] getMigrations() {
        return new OrmMigration[0];
    }

    /**
     * Type — Data access / persistence.
     * Type — 数据访问与持久化。
     * Song ORM table and Parcelable entity: maps MediaStore scan fields plus favorite, recently played and pinyin search keys, with version migrations, AIDL Parcel transport and comparators.
     * 歌曲 ORM 表与 Parcelable 实体：映射 MediaStore 扫描字段与收藏、最近播放、拼音检索键等业务字段，定义版本迁移、AIDL Parcel 传递与排序比较。
     */
    public enum Type {
        LOCAL, ONLINE
    }

    /**
     * Creates a new Music instance.
     * 创建新的 Music 实例。
     */
    public Music() {
    }

    /**
     * Handles describe contents.
     * 处理describe contents。
     * Annotations: @Override.
     * 注解：@Override。
     * @return the resulting int
     * @return 返回int
     */
    @Override
    public int describeContents() {
        return 0;
    }

    /**
     * Writes to parcel.
     * 写入转为 Parcel。
     * Annotations: @Override.
     * 注解：@Override。
     * @param dest dest (Parcel)
     * @param dest dest 参数（类型 Parcel）
     * @param flags flags collection
     * @param flags flags集合
     */
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        Bundle bundle = new Bundle();
        bundle.putInt(COLUMN_ID, id);
        bundle.putInt(COLUMN_SONG_ID, songId);
        bundle.putInt(COLUMN_ALBUM_ID, albumId);
        bundle.putString(COLUMN_ALBUM_NAME, albumName);
        bundle.putInt(COLUMN_DURATION, duration);
        bundle.putString(COLUMN_MUSIC_NAME, musicName);
        bundle.putString(COLUMN_ARTIST, artist);
        bundle.putString(COLUMN_DATA, data);
        bundle.putString(COLUMN_FOLDER, folder);
        bundle.putString(COLUMN_MUSIC_NAME_KEY, musicNameKey);
        bundle.putString(COLUMN_ARTIST_KEY, artistKey);
        bundle.putInt(COLUMN_FAVORITE, favorite);
        bundle.putLong(COLUMN_LAST_PLAY_TIME, lastPlayTime);
        dest.writeBundle(bundle);
    }

    /**
     * Handles equals.
     * 判断是否相等目标。
     * Annotations: @Override, @Nullable.
     * 注解：@Override, @Nullable。
     * @param obj obj (Object)
     * @param obj obj 参数（类型 Object）
     * @return true when the condition holds, otherwise false
     * @return 条件成立时为 true，否则为 false
     */
    @Override
    public boolean equals(@Nullable Object obj) {
        assert obj != null;
        return id == ((Music)obj).id;
    }

    /**
     * creator: immutable constant; initialized to new Creator<Music>().
     * creator：不可变常量；初始值为 new Creator<Music>()。
     */
    public static final Creator<Music> CREATOR = new Creator<Music>() {

        /**
         * Creates from parcel.
         * 创建从 Parcel。
         * Annotations: @Override.
         * 注解：@Override。
         * @param source origin of the event or data
         * @param source 事件或数据的来源
         * @return the resulting music
         * @return 返回歌曲
         */
        @Override
        public Music createFromParcel(Parcel source) {
            Music music = new Music();
            Bundle bundle = source.readBundle(getClass().getClassLoader());
            music.id = bundle.getInt(COLUMN_ID);
            music.songId = bundle.getInt(COLUMN_SONG_ID);
            music.albumId = bundle.getInt(COLUMN_ALBUM_ID);
            music.albumName = bundle.getString(COLUMN_ALBUM_NAME);
            music.duration = bundle.getInt(COLUMN_DURATION);
            music.musicName = bundle.getString(COLUMN_MUSIC_NAME);
            music.artist = bundle.getString(COLUMN_ARTIST);
            music.data = bundle.getString(COLUMN_DATA);
            music.folder = bundle.getString(COLUMN_FOLDER);
            music.musicNameKey = bundle.getString(COLUMN_MUSIC_NAME_KEY);
            music.artistKey = bundle.getString(COLUMN_ARTIST_KEY);
            music.favorite = bundle.getInt(COLUMN_FAVORITE);
            music.lastPlayTime = bundle.getLong(COLUMN_LAST_PLAY_TIME);
            return music;
        }

        /**
         * Handles new array.
         * 处理new array。
         * Annotations: @Override.
         * 注解：@Override。
         * @param size number of elements
         * @param size 元素数量
         * @return the resulting music
         * @return 返回music[]
         */
        @Override
        public Music[] newArray(int size) {
            return new Music[size];
        }
    };

    /**
     * Checks whether upgrade recreated.
     * 判断是否升级 recreated。
     * Annotations: @Override.
     * 注解：@Override。
     * @return true when upgrade recreated holds
     * @return 当升级 recreated成立时为 true
     */
    @Override
    public boolean isUpgradeRecreated() {
        return false;
    }

    /**
     * Returns sort letter.
     * 返回排序首字母。
     * Annotations: @Override.
     * 注解：@Override。
     * @return the resulting string
     * @return 返回string
     */
    @Override
    public String getSortLetter() {
        return sortLetter;
    }

    /**
     * Sets sort letter.
     * 设置排序首字母。
     * Annotations: @Override.
     * 注解：@Override。
     * @param sortLetter sort letter (String)
     * @param sortLetter 排序首字母（String）
     */
    @Override
    public void setSortLetter(String sortLetter) {
        this.sortLetter = sortLetter;
    }

    /**
     * Sets type.
     * 设置类型。
     * @param type type discriminator
     * @param type 类型标识
     */
    public void setType(Type type) {
        this.type = type;
    }

    /**
     * Returns type.
     * 返回类型。
     * @return the resulting type
     * @return 返回类型
     */
    public Type getType() {
        return type;
    }

    /**
     * Sets cover path.
     * 设置封面路径。
     * @param coverPath cover path (String)
     * @param coverPath 封面路径（String）
     */
    public void setCoverPath(String coverPath) {
        this.coverPath = coverPath;
    }

    /**
     * Returns cover path.
     * 返回封面路径。
     * @return the resulting string
     * @return 返回string
     */
    public String getCoverPath() {
        return coverPath;
    }

    /**
     * Handles compare to.
     * 处理compare 转为。
     * Annotations: @Override.
     * 注解：@Override。
     * @param sort sort (Sort)
     * @param sort 排序（Sort）
     * @return the resulting int
     * @return 返回int
     */
    @Override
    public int compareTo(Sort sort) {
        return getSortLetter().compareTo(sort.getSortLetter());
    }

    /**
     * De-duplication fingerprint: title + artist + album + duration (all trimmed and lower-cased).
     * 去重指纹：曲名 + 歌手 + 专辑 + 时长（都 trim + 转小写）。
     * Falls back to the file path when title or artist is missing.
     * 曲名或歌手缺失时退化为文件路径。
     * Returns null when neither can be identified, meaning no de-duplication and avoiding false matches.
     * 两者都无法识别时返回 null，表示不参与去重，避免误判。
     *
     * Annotations: @Nullable.
     * 注解：@Nullable。
     * @return the resulting string
     * @return 返回string
     */
    @Nullable
    public String fingerprint() {
        String name = musicName == null ? "" : musicName.trim().toLowerCase(Locale.getDefault());
        String artistStr = artist == null ? "" : artist.trim().toLowerCase(Locale.getDefault());
        String album = albumName == null ? "" : albumName.trim().toLowerCase(Locale.getDefault());
        if (!name.isEmpty() && !artistStr.isEmpty()) {
            return name + "|" + artistStr + "|" + album + "|" + duration;
        }
        String path = data == null ? "" : data.trim().toLowerCase(Locale.getDefault());
        return path.isEmpty() ? null : path;
    }
}
