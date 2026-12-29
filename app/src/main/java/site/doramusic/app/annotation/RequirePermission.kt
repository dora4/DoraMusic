/**
 * File: RequirePermission.kt
 * 文件：RequirePermission.kt
 * Package: site.doramusic.app.annotation
 * 包名：site.doramusic.app.annotation
 * Responsibility: Legacy AOP annotation, fully commented out: once declared Android runtime permissions to request before a method runs, kept for design reference.
 * 职责：已整体注释掉的 AOP 注解历史定义：原用于声明方法执行前需要动态申请的 Android 权限列表，现保留为设计参考。
 * Role: Annotation (legacy, commented out)
 * 角色：注解（历史，已整体注释）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.annotation

/**
 * Detect permissions that must be requested at runtime.
 * 检测需要动态申请的权限。
 */
//@Retention(AnnotationRetention.RUNTIME)
//@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
//annotation class RequirePermission(vararg val value: String)