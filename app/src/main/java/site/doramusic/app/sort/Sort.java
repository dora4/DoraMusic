/**
 * File: Sort.java
 * 文件：Sort.java
 * Package: site.doramusic.app.sort
 * 包名：site.doramusic.app.sort
 * Responsibility: Sortable entity interface declaring getters/setters for the pinyin sort letter, shared by ORM entities and comparators.
 * 职责：可排序实体接口：声明设置/获取拼音排序字母的方法，供 ORM 实体与比较器共用。
 * Role: Utility helpers
 * 角色：工具类
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.sort;

/**
 * Alphabetical sorting interface used for sorting.
 * 按字母排序的接口，用于排序。
 *
 * Sortable entity interface declaring getters/setters for the pinyin sort letter, shared by ORM entities and comparators.
 * 可排序实体接口：声明设置/获取拼音排序字母的方法，供 ORM 实体与比较器共用。
 */
public interface Sort extends Comparable<Sort> {

    /**
     * Set the letter of the attribute used for sorting.
     * 设置用于排序的属性的字母。
     *
     * @param sortLetter letter of the attribute used for sorting
     * @param sortLetter 用于排序的属性的字母
     */
    void setSortLetter(String sortLetter);

    /**
     * Get the letter of the attribute used for sorting.
     * 获取用于排序的属性的字母。
     *
     * @return letter of the attribute used for sorting
     * @return 用于排序的属性的字母
     */
    String getSortLetter();
}
