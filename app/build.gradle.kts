/**
 * File: build.gradle.kts
 * 文件：build.gradle.kts
 * Package: Gradle build script
 * 包名：Gradle 构建脚本
 * Responsibility: App module build script: declares Android SDK 36 / minSdk 24 / Java 17, the beta/alpha/dev product flavors, CI signing from environment variables, the Dora suite plus ARouter/ExoPlayer/Coroutines dependencies, and a libFileTree() helper that loads jars/aars from libs.
 * 职责：app 模块构建脚本：声明 Android SDK 36 / minSdk 24 / Java 17、beta/alpha/dev 三套产品风味、基于环境变量的 CI 签名配置、Dora 全家桶与 ARouter/ExoPlayer/Coroutines 依赖，以及 libFileTree() 加载 libs 目录下 jar/aar 的辅助函数。
 * Role: Build script
 * 角色：构建脚本
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
plugins {
    id("com.android.application")
    id("kotlin-android")
    id("kotlin-kapt")
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
//    id("com.dorachat.aop")
}

android {
    namespace = "site.doramusic.app"
    compileSdk = 36

    val code = 195
    val version = "2.7.5"
    defaultConfig {
        applicationId = "site.doramusic.app"
        minSdk = 24
        versionCode = code
        versionName = version
        buildFeatures {
            dataBinding = true
            aidl = true
            buildConfig = true
        }
        // Automated test
        // 自动化测试
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    sourceSets {
        getByName("main") {
            jniLibs.setSrcDirs(arrayListOf("src/main/jniLibs"))
        }
    }
    packagingOptions {
        jniLibs {
            useLegacyPackaging = true
        }
    }
    flavorDimensions("app")
    productFlavors {
        // Production / public beta environment
        // 线上/公测环境
        create("beta") {
            dimension = "app"
            versionNameSuffix = "-beta"
            buildConfigField("String", "APP_VERSION", "\"v$version\"")
        }
        // Internal / staging environment
        // 内测/预发环境
        create("alpha") {
            dimension = "app"
            applicationIdSuffix = ".alpha"
            versionNameSuffix = "-alpha"
            buildConfigField("String", "APP_VERSION", "\"v$version\"")
        }
        // Development / debug environment
        // 开发/调试环境
        create("dev") {
            dimension = "app"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("String", "APP_VERSION", "\"v$version\"")
        }
    }
    signingConfigs {
        create("release") {
            val storePath = System.getenv("ANDROID_STORE_FILE")
            val alias = System.getenv("ANDROID_KEY_ALIAS")
            // Identical to CI: STORE_PASSWORD / KEY_PASSWORD
            // 与 CI 完全一致：STORE_PASSWORD / KEY_PASSWORD
            val storePass = System.getenv("ANDROID_STORE_PASSWORD")
                ?: System.getenv("ANDROID_KEYSTORE_PASSWORD")
            val keyPass = System.getenv("ANDROID_KEY_PASSWORD")
                ?: storePass
            if (!storePath.isNullOrBlank() && !alias.isNullOrBlank() && !storePass.isNullOrBlank()) {
                // CI passes an absolute path; project.file also accepts relative paths (relative to the module directory)
                // CI 传的是绝对路径，project.file 也兼容相对路径（相对模块目录）
                storeFile = project.file(storePath)
                storePassword = storePass
                keyAlias = alias
                keyPassword = keyPass ?: storePass
                // keytool in CI uses PKCS12
                // CI 里 keytool 用的是 PKCS12
                storeType = "PKCS12"
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            // Local development uses the default debug signing; CI also runs a release build
            // 本地开发用默认 debug 签名，CI 上也会走 release
            signingConfig = signingConfigs.getByName("release")
                .takeIf { System.getenv("ANDROID_STORE_FILE") != null }
        }
    }
    compileOptions {
        sourceCompatibility(JavaVersion.VERSION_17)
        targetCompatibility(JavaVersion.VERSION_17)
    }
}

kapt {
    generateStubs = true
    correctErrorTypes = true
    arguments {
        arg("AROUTER_MODULE_NAME", project.name)
    }
}

kotlin {
    // With multiple JDKs installed, the build picks the JVM automatically; otherwise set it manually in the IDE
    // 安装了多jdk的情况下，编译时自动帮你选jvm，否则需要手动操作IDE
    jvmToolchain(17)
}

/**
 * Handles lib file tree.
 * 处理lib 文件 tree。
 * @return the resulting configurable file tree
 * @return 返回configurable 文件 tree
 */
fun libFileTree(): ConfigurableFileTree {
    val map = hashMapOf<String, Any>()
    map["include"] = arrayOf("*.jar", "*.aar")
    map["dir"] = "libs"
    return fileTree(map)
}

dependencies {
    implementation(libFileTree())
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")

    // Dora suite
    // Dora全家桶
    implementation("com.github.dora4:dora:1.3.71")
    implementation("com.github.dora4:dora-arouter-support:1.11")
    implementation("com.github.dora4:dora-firebase-support:1.14")
    implementation("com.github.dora4:dora-brvah-support:1.6")
    implementation("com.github.dora4:dora-glide-support:1.7")
    implementation("com.github.dora4:dora-walletconnect-support:2.1.37") {
        exclude(group = "com.madgag.spongycastle", module = "core")
    }

    implementation("com.github.dora4:dcache-android:3.6.16")

    implementation("com.github.dora4:dview-titlebar:1.41")
    implementation("com.github.dora4:dview-menu-panel:1.50")
    implementation("com.github.dora4:dview-toggle-button:1.5")
    implementation("com.github.dora4:dview-alert-dialog:1.43")
    implementation("com.github.dora4:dview-loading-dialog:1.7")
    implementation("com.github.dora4:dview-colors:1.1")
    implementation("com.github.dora4:dview-skins:1.12")
    implementation("com.github.dora4:dview-bottom-dialog:1.14")
    implementation("com.github.dora4:dview-avatar:1.5")
    implementation("com.github.dora4:dview-flipper-view:1.10")
    implementation("com.github.dora4:dview-coupon-view:1.16")
    implementation("com.github.dora4:dview-sidebar:1.7")
    implementation("com.github.dora4:dview-rotate-view:1.19")
    implementation("com.github.dora4:dview-equalizer-view:1.2")
    implementation("com.github.dora4:dview-radio-group:1.0")
    implementation("com.github.dora4:dview-color-picker:1.1")
    implementation("com.github.dora4:dview-popup-window:1.9")
    implementation("com.github.dora4:dview-indicator-view:1.3")
    implementation("com.github.dora4:dview-poker-view:1.2")
    implementation("com.github.dora4:dview-flow-layout:1.3")
    implementation("com.github.dora4:dview-mark-view:1.2")
    implementation("com.github.dora4:dview-empty-layout:1.14")
    implementation("com.github.dora4:dview-swipe-layout:1.1")
    implementation("com.github.dora4:dview-breathing-view:1.2")
    implementation("com.github.dora4:dview-radar-view:1.0")
    implementation("com.github.dora4:dview-banner-view:1.13")
    implementation("com.github.dora4:dview-marquee-view:1.1")
    implementation("com.github.dora4:dview-wave-view:1.1")
    implementation("com.github.dora4:dview-tabbar:1.14")
    implementation("com.github.dora4:dview-expandable-layout:1.6")

    implementation("com.github.dora4:dorachat-authsdk:1.2.0")

    // ARouter
    implementation("com.alibaba:arouter-api:1.5.2")
    kapt("com.alibaba:arouter-compiler:1.5.2")

    // AgentWeb
    implementation("com.github.Justson.AgentWeb:agentweb-core:v5.0.0-alpha.1-androidx") // (required)
//    implementation("com.github.Justson.AgentWeb:agentweb-filechooser:v5.0.0-alpha.1-androidx") // (optional)
// implementation("com.github.Justson.AgentWeb:agentweb-filechooser:v5.0.0-alpha.1-androidx") // (可选)
//    implementation("com.github.Justson:Downloader:v5.0.0-androidx") // (optional)
// implementation("com.github.Justson:Downloader:v5.0.0-androidx") // (可选)

    // AspectJ
//    implementation("org.aspectj:aspectjrt:1.9.19")

    // leakcanary
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")

    // exoplayer
    implementation("com.google.android.exoplayer:exoplayer:2.19.1")

    testImplementation(kotlin("test"))
    // Instrumented test essentials: AndroidJUnit4, InstrumentationRegistry
    // 插桩测试核心：AndroidJUnit4、InstrumentationRegistry
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("junit:junit:4.13.2")
    // Espresso
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-contrib:3.6.1")
    androidTestImplementation("androidx.test:core-ktx:1.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
}