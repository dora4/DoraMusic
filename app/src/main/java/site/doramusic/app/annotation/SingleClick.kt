/**
 * File: SingleClick.kt
 * 文件：SingleClick.kt
 * Package: site.doramusic.app.annotation
 * 包名：site.doramusic.app.annotation
 * Responsibility: Legacy AOP annotation, fully commented out: once wove debounce logic at compile time to prevent rapid duplicate clicks, kept for design reference.
 * 职责：已整体注释掉的 AOP 注解历史定义：原用于编译期织入防抖逻辑，避免短时间内重复触发点击，现保留为设计参考。
 * Role: Annotation (legacy, commented out)
 * 角色：注解（历史，已整体注释）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.annotation

/**
 * Prevents repeated click events in a short window.
 * 防止短时间内多次触发点击事件。
 */
//@Retention(AnnotationRetention.RUNTIME)
//@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
//annotation class SingleClick