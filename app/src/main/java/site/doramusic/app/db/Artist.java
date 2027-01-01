/**
 * File: Artist.java
 * 文件：Artist.java
 * Package: site.doramusic.app.db
 * 包名：site.doramusic.app.db
 * Responsibility: Artist ORM table and Parcelable entity: stores artist name, track count and sort letter, with migration definitions, comparators and Parcel serialization.
 * 职责：歌手 ORM 表与 Parcelable 实体：记录歌手名、曲目数与排序字母，提供迁移定义、比较器与 Parcel 序列化。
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
 * Artist table.
 * 歌手表。
 *
 * Artist ORM table and Parcelable entity: stores artist name, track count and sort letter, with migration definitions, comparators and Parcel serialization.
 * 歌手 ORM 表与 Parcelable 实体：记录歌手名、曲目数与排序字母，提供迁移定义、比较器与 Parcel 序列化。
 * Annotations: @Table.
 * 注解：@Table。
 * Main members: COLUMN_ID, COLUMN_ARTIST_NAME, COLUMN_NUMBER_OF_TRACKS, describeContents, Artist, writeToParcel, CREATOR, createFromParcel.
 * 主要成员：COLUMN_ID、COLUMN_ARTIST_NAME、COLUMN_NUMBER_OF_TRACKS、describeContents、Artist、writeToParcel、CREATOR、createFromParcel。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("artist_v2")
public class Artist implements OrmTable, Parcelable, Sort {

    /**
     * column ID: used by putInt, getInt; immutable constant; initialized to "_id".
     * 列 ID：被 putInt、getInt 使用；不可变常量；初始值为 "_id"。
     */
    public static final String COLUMN_ID = "_id";

    /**
     * column artist name: used by putString, getString; immutable constant; initialized to "artist_name".
     * 列歌手名称：被 putString、getString 使用；不可变常量；初始值为 "artist_name"。
     */
    public static final String COLUMN_ARTIST_NAME = "artist_name";

    /**
     * column number of tracks: used by putInt, getInt; immutable constant; initialized to "number_of_tracks".
     * 列 number 的 tracks：被 putInt、getInt 使用；不可变常量；初始值为 "number_of_tracks"。
     */
    public static final String COLUMN_NUMBER_OF_TRACKS = "number_of_tracks";

    /**
     * sort letter: excluded from ORM mapping.
     * 排序首字母：不参与 ORM 映射。
     */
    @Ignore
    private String sortLetter;

    /**
     * ID: used by putInt, getInt; maps to database column COLUMN_ID; primary key of the table (auto-increment).
     * ID：被 putInt、getInt 使用；映射到数据库列 COLUMN_ID；表的主键（自增）。
     */
    @Column(COLUMN_ID)
    @PrimaryKey(AssignType.AUTO_INCREMENT)
    public int id;

    /**
     * name: used by putString, getString; maps to database column COLUMN_ARTIST_NAME.
     * 名称：被 putString、getString 使用；映射到数据库列 COLUMN_ARTIST_NAME。
     */
    @Column(COLUMN_ARTIST_NAME)
    public String name;

    /**
     * Number of tracks.
     * 曲目数。
     */
    @Column(COLUMN_NUMBER_OF_TRACKS)
    public int number_of_tracks;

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
     * Creates a new Artist instance.
     * 创建新的 Artist 实例。
     */
    public Artist() {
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
        bundle.putString(COLUMN_ARTIST_NAME, name);
        bundle.putInt(COLUMN_NUMBER_OF_TRACKS, number_of_tracks);
        dest.writeBundle(bundle);
    }

    /**
     * creator: immutable constant; initialized to new Creator<Artist>().
     * creator：不可变常量；初始值为 new Creator<Artist>()。
     */
    public static final Creator<Artist> CREATOR = new Creator<Artist>() {

        /**
         * Creates from parcel.
         * 创建从 Parcel。
         * Annotations: @Override.
         * 注解：@Override。
         * @param source origin of the event or data
         * @param source 事件或数据的来源
         * @return the resulting artist
         * @return 返回歌手
         */
        @Override
        public Artist createFromParcel(Parcel source) {
            Bundle bundle = source.readBundle(getClass().getClassLoader());
            Artist artist = new Artist();
            artist.id = bundle.getInt(COLUMN_ID);
            artist.name = bundle.getString(COLUMN_ARTIST_NAME);
            artist.number_of_tracks = bundle.getInt(COLUMN_NUMBER_OF_TRACKS);
            return artist;
        }

        /**
         * Handles new array.
         * 处理new array。
         * Annotations: @Override.
         * 注解：@Override。
         * @param size number of elements
         * @param size 元素数量
         * @return the resulting artist
         * @return 返回artist[]
         */
        @Override
        public Artist[] newArray(int size) {
            return new Artist[size];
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
     * @param sort sort (Sort)
     * @param sort 排序（Sort）
     * @return the resulting int
     * @return 返回int
     */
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
