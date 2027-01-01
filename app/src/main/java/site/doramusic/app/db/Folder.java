/**
 * File: Folder.java
 * 文件：Folder.java
 * Package: site.doramusic.app.db
 * 包名：site.doramusic.app.db
 * Responsibility: Folder ORM table and Parcelable entity: records the local music directory, song count and sort letter for folder browsing and sorting.
 * 职责：文件夹 ORM 表与 Parcelable 实体：记录本地音乐目录、歌曲数量与排序字母，供按文件夹浏览与排序。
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
import dora.db.constraint.NotNull;
import dora.db.constraint.PrimaryKey;
import dora.db.constraint.Unique;
import dora.db.migration.OrmMigration;
import dora.db.table.Column;
import dora.db.table.Ignore;
import dora.db.table.OrmTable;
import dora.db.table.Table;
import site.doramusic.app.sort.Sort;

/**
 * Folder table.
 * 文件夹表。
 *
 * Folder ORM table and Parcelable entity: records the local music directory, song count and sort letter for folder browsing and sorting.
 * 文件夹 ORM 表与 Parcelable 实体：记录本地音乐目录、歌曲数量与排序字母，供按文件夹浏览与排序。
 * Annotations: @Table.
 * 注解：@Table。
 * Main members: COLUMN_ID, COLUMN_FOLDER_NAME, COLUMN_FOLDER_PATH, describeContents, writeToParcel, Folder, CREATOR, createFromParcel.
 * 主要成员：COLUMN_ID、COLUMN_FOLDER_NAME、COLUMN_FOLDER_PATH、describeContents、writeToParcel、Folder、CREATOR、createFromParcel。
 * Key behavior: Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地 ORM/SQLite 数据库。
 */
@Table("folder_v2")
public class Folder implements OrmTable, Parcelable, Sort {

    /**
     * column ID: used by putInt, getInt; immutable constant; initialized to "_id".
     * 列 ID：被 putInt、getInt 使用；不可变常量；初始值为 "_id"。
     */
    public static final String COLUMN_ID = "_id";

    /**
     * column folder name: used by putString, getString; immutable constant; initialized to "folder_name".
     * 列文件夹名称：被 putString、getString 使用；不可变常量；初始值为 "folder_name"。
     */
    public static final String COLUMN_FOLDER_NAME = "folder_name";

    /**
     * column folder path: used by putString, getString; immutable constant; initialized to "folder_path".
     * 列文件夹路径：被 putString、getString 使用；不可变常量；初始值为 "folder_path"。
     */
    public static final String COLUMN_FOLDER_PATH = "folder_path";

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
     * name: used by putString, getString; maps to database column COLUMN_FOLDER_NAME.
     * 名称：被 putString、getString 使用；映射到数据库列 COLUMN_FOLDER_NAME。
     */
    @Column(COLUMN_FOLDER_NAME)
    public String name;

    /**
     * path: used by putString, getString; maps to database column COLUMN_FOLDER_PATH.
     * 路径：被 putString、getString 使用；映射到数据库列 COLUMN_FOLDER_PATH。
     */
    @Unique
    @NotNull
    @Column(COLUMN_FOLDER_PATH)
    public String path;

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
        bundle.putString(COLUMN_FOLDER_NAME, name);
        bundle.putString(COLUMN_FOLDER_PATH, path);
        dest.writeBundle(bundle);
    }

    /**
     * Creates a new Folder instance.
     * 创建新的 Folder 实例。
     */
    public Folder() {
    }

    /**
     * creator: initialized to new Creator<Folder>().
     * creator：初始值为 new Creator<Folder>()。
     */
    public static Creator<Folder> CREATOR = new Creator<Folder>() {

        /**
         * Creates from parcel.
         * 创建从 Parcel。
         * Annotations: @Override.
         * 注解：@Override。
         * @param source origin of the event or data
         * @param source 事件或数据的来源
         * @return the resulting folder
         * @return 返回文件夹
         */
        @Override
        public Folder createFromParcel(Parcel source) {
            Folder folder = new Folder();
            Bundle bundle = source.readBundle(getClass().getClassLoader());
            folder.id = bundle.getInt(COLUMN_ID);
            folder.name = bundle.getString(COLUMN_FOLDER_NAME);
            folder.path = bundle.getString(COLUMN_FOLDER_PATH);
            return folder;
        }

        /**
         * Handles new array.
         * 处理new array。
         * Annotations: @Override.
         * 注解：@Override。
         * @param size number of elements
         * @param size 元素数量
         * @return the resulting folder
         * @return 返回folder[]
         */
        @Override
        public Folder[] newArray(int size) {
            return new Folder[size];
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
