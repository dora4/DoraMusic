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
        // 线上/公测环境
        create("beta") {
            dimension = "app"
            versionNameSuffix = "-beta"
            buildConfigField("String", "APP_VERSION", "\"v$version\"")
        }
        // 内测/预发环境
        create("alpha") {
            dimension = "app"
            applicationIdSuffix = ".alpha"
            versionNameSuffix = "-alpha"
            buildConfigField("String", "APP_VERSION", "\"v$version\"")
        }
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
            val storePass = System.getenv("ANDROID_STORE_PASSWORD")
            val keyPass = System.getenv("ANDROID_KEY_PASSWORD")
            // 仅当四个签名变量都存在时才配置 release 签名，
            // 跑 debug / 纯单元测试时缺变量直接跳过，不会 require 失败
            if (storePath != null && alias != null && storePass != null && keyPass != null) {
                // 支持绝对路径，也支持相对仓库根目录的路径
                storeFile = rootProject.file(storePath)
                keyAlias = alias
                storePassword = storePass
                keyPassword = keyPass
                enableV1Signing = true
                enableV2Signing = true
            } else {
                // CI 没注入环境变量时给一个占位，避免 validateSigning 阶段直接 NPE
                // 真正打 release 包时一定要在 workflow 里注入完整 env
                storeFile = rootProject.file("app/doramusic.jks")
                keyAlias = ""
                storePassword = ""
                keyPassword = ""
                enableV1Signing = false
                enableV2Signing = false
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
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
    // 安装了多jdk的情况下，编译时自动帮你选jvm，否则需要手动操作IDE
    jvmToolchain(17)
}

fun libFileTree() : ConfigurableFileTree {
    val map = hashMapOf<String, Any>()
    map["include"] = arrayOf("*.jar", "*.aar")
    map["dir"] = "libs"
    return fileTree(map)
}

dependencies {
    implementation(libFileTree())
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")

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
    implementation("com.github.Justson.AgentWeb:agentweb-core:v5.0.0-alpha.1-androidx") // (必选)
//    implementation("com.github.Justson.AgentWeb:agentweb-filechooser:v5.0.0-alpha.1-androidx") // (可选)
//    implementation("com.github.Justson:Downloader:v5.0.0-androidx") // (可选)

    // AspectJ
//    implementation("org.aspectj:aspectjrt:1.9.19")

    // leakcanary
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")

    // exoplayer
    implementation("com.google.android.exoplayer:exoplayer:2.19.1")

    testImplementation(kotlin("test"))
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