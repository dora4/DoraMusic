/**
 * File: Album.java
 * 文件：Album.java
 * Package: site.doramusic.app.db
 * 包名：site.doramusic.app.db
 * Responsibility: Album ORM table and Parcelable entity: holds album name, cover, song count and related fields, with cached pinyin sort letters, migration definitions and cross-component transport.
 * 职责：专辑 ORM 表与 Parcelable 实体：承载专辑名、封面、歌曲数等信息，实现拼音排序字母缓存、数据库迁移定义与跨组件传递。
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

import dora.db.constraint.AssignType;
import dora.db.constraint.PrimaryKey;
import dora.db.migration.OrmMigration;
import dora.db.table.Column;
import dora.db.table.Ignore;
import dora.db.table.OrmTable;
import dora.db.table.Table;
import site.doramusic.app.sort.Sort;

/**
 * Album table.
 * 专辑表。
 *
 * Album ORM table and Parcelable entity: holds album name, cover, song count and related fields, with cached pinyin sort letters, migration definitions and cross-component transport.
 * 专辑 ORM 表与 Parcelable 实体：承载专辑名、封面、歌曲数等信息，实现拼音排序字母缓存、数据库迁移定义与跨组件传递。
 * Annotations: @Table.
 * 注解：@Table。
 * Main members: COLUMN_ID, COLUMN_ALBUM_NAME, COLUMN_ALBUM_ID, COLUMN_NUMBER_OF_SONGS, COLUMN_ALBUM_COVER_PATH, album_id, number_of_songs, describeContents.
 * 主要成员：COLUMN_ID、COLUMN_ALBUM_NAME、COLUMN_ALBUM_ID、COLUMN_NUMBER_OF_SONGS、COLUMN_ALBUM_COVER_PATH、album_id、number_of_songs、describeContents。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("album_v2")
public class Album implements OrmTable, Parcelable, Sort {

    /**
     * column ID: used by putInt, getInt; immutable constant; initialized to "_id".
     * 列 ID：被 putInt、getInt 使用；不可变常量；初始值为 "_id"。
     */
    public static final String COLUMN_ID = "_id";

    /**
     * column album name: used by putString, getString; immutable constant; initialized to "album_name".
     * 列专辑名称：被 putString、getString 使用；不可变常量；初始值为 "album_name"。
     */
    public static final String COLUMN_ALBUM_NAME = "album_name";

    /**
     * column album ID: used by putInt, getInt; immutable constant; initialized to "album_id".
     * 列专辑 ID：被 putInt、getInt 使用；不可变常量；初始值为 "album_id"。
     */
    public static final String COLUMN_ALBUM_ID = "album_id";

    /**
     * column number of songs: used by putInt, getInt; immutable constant; initialized to "number_of_songs".
     * 列 number 的 songs：被 putInt、getInt 使用；不可变常量；初始值为 "number_of_songs"。
     */
    public static final String COLUMN_NUMBER_OF_SONGS = "number_of_songs";

    /**
     * column album cover path: used by putString, getString; immutable constant; initialized to "album_cover_path".
     * 列专辑封面路径：被 putString、getString 使用；不可变常量；初始值为 "album_cover_path"。
     */
    public static final String COLUMN_ALBUM_COVER_PATH = "album_cover_path";

    /**
     * ID: used by putInt, getInt; maps to database column COLUMN_ID; primary key of the table (auto-increment).
     * ID：被 putInt、getInt 使用；映射到数据库列 COLUMN_ID；表的主键（自增）。
     */
    @Column(COLUMN_ID)
    @PrimaryKey(AssignType.AUTO_INCREMENT)
    public int id;

    /**
     * sort letter: excluded from ORM mapping.
     * 排序首字母：不参与 ORM 映射。
     */
    @Ignore
    private String sortLetter;

    /**
     * album name: used by putString, getString; maps to database column COLUMN_ALBUM_NAME.
     * 专辑名称：被 putString、getString 使用；映射到数据库列 COLUMN_ALBUM_NAME。
     */
    // Album name
    // 专辑名称
    @Column(COLUMN_ALBUM_NAME)
    public String album_name;

    /**
     * album ID: used by putInt, getInt; maps to database column COLUMN_ALBUM_ID; initialized to -1.
     * 专辑 ID：被 putInt、getInt 使用；映射到数据库列 COLUMN_ALBUM_ID；初始值为 -1。
     */
    // Album id in the database
    // 专辑在数据库中的id
    @Column(COLUMN_ALBUM_ID)
    public int album_id = -1;

    /**
     * number of songs: used by putInt, getInt; maps to database column COLUMN_NUMBER_OF_SONGS; initialized to 0.
     * number 的 songs：被 putInt、getInt 使用；映射到数据库列 COLUMN_NUMBER_OF_SONGS；初始值为 0。
     */
    // Song count of the album
    // 专辑的歌曲数目
    @Column(COLUMN_NUMBER_OF_SONGS)
    public int number_of_songs = 0;

    /**
     * album cover path: used by putString, getString; maps to database column COLUMN_ALBUM_COVER_PATH.
     * 专辑封面路径：被 putString、getString 使用；映射到数据库列 COLUMN_ALBUM_COVER_PATH。
     */
    // Album cover image path
    // 专辑封面图片路径
    @Column(COLUMN_ALBUM_COVER_PATH)
    public String album_cover_path;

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
     * Creates a new Album instance.
     * 创建新的 Album 实例。
     */
    public Album() {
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
        bundle.putString(COLUMN_ALBUM_NAME, album_name);
        bundle.putString(COLUMN_ALBUM_COVER_PATH, album_cover_path);
        bundle.putInt(COLUMN_NUMBER_OF_SONGS, number_of_songs);
        bundle.putInt(COLUMN_ALBUM_ID, album_id);
        dest.writeBundle(bundle);
    }

    /**
     * creator: immutable constant; initialized to new Creator<Album>().
     * creator：不可变常量；初始值为 new Creator<Album>()。
     */
    public static final Creator<Album> CREATOR = new Creator<Album>() {

        /**
         * Creates from parcel.
         * 创建从 Parcel。
         * Annotations: @Override.
         * 注解：@Override。
         * @param source origin of the event or data
         * @param source 事件或数据的来源
         * @return the resulting album
         * @return 返回专辑
         */
        @Override
        public Album createFromParcel(Parcel source) {
            Album album = new Album();
            Bundle bundle = source.readBundle(getClass().getClassLoader());
            album.id = bundle.getInt(COLUMN_ID);
            album.album_name = bundle.getString(COLUMN_ALBUM_NAME);
            album.album_cover_path = bundle.getString(COLUMN_ALBUM_COVER_PATH);
            album.number_of_songs = bundle.getInt(COLUMN_NUMBER_OF_SONGS);
            album.album_id = bundle.getInt(COLUMN_ALBUM_ID);
            return album;
        }

        /**
         * Handles new array.
         * 处理new array。
         * Annotations: @Override.
         * 注解：@Override。
         * @param size number of elements
         * @param size 元素数量
         * @return the resulting album
         * @return 返回album[]
         */
        @Override
        public Album[] newArray(int size) {
            return new Album[size];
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
}
