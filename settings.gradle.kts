/**
 * File: settings.gradle.kts
 * 文件：settings.gradle.kts
 * Package: Gradle build script
 * 包名：Gradle 构建脚本
 * Responsibility: Gradle settings script: configures plugin and dependency repositories (google/mavenCentral/jitpack), names the project DoraMusic and includes :app.
 * 职责：Gradle 设置脚本：配置插件仓库与版本解析策略、依赖仓库（google/mavenCentral/jitpack）、项目名 DoraMusic 并 include(:app)。
 * Role: Build script
 * 角色：构建脚本
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
//        maven { setUrl("aop_plugin") }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.namespace == "com.android.tools.build") {
                useModule("com.android.tools.build:gradle:8.1.0")
            }
            if (requested.id.namespace == "org.jetbrains.kotlin") {
                val kotlin_version = "2.2.21"
                useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin_version")
            }
            if (requested.id.namespace == "com.google.firebase") {
                useModule("com.google.firebase:firebase-crashlytics-gradle:2.9.2")
            }
//            if (requested.id.namespace == "com.dorachat") {
//                useModule("com.dorachat:dora-aop-plugin:1.0")
//            }
        }
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {  setUrl("https://jitpack.io") }
    }
}
rootProject.name = "DoraMusic"
include(":app")

