/**
 * File: build.gradle.kts
 * 文件：build.gradle.kts
 * Package: Gradle build script
 * 包名：Gradle 构建脚本
 * Responsibility: Top-level Gradle build script: declares Android Application 8.9.1, Kotlin Android 2.2.21 and Google Services plugin versions and applies them with apply(false) for submodules to use on demand.
 * 职责：顶层 Gradle 构建脚本：声明 Android Application 8.9.1、Kotlin Android 2.2.21、Google Services 插件版本并 apply(false) 供子模块按需应用。
 * Role: Build script
 * 角色：构建脚本
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
// Top-level build file where you can add configuration options common to all sub-projects/modules.
// 顶层构建脚本：可在此为所有子项目/模块添加公共配置项。
plugins {
    id("com.android.application") version("8.9.1") apply(false)
    id("org.jetbrains.kotlin.android") version("2.2.21") apply(false)
    id("com.google.gms.google-services") version("4.3.15") apply(false)
}