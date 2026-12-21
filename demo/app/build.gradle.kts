plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.easemob.demo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.easemob.demo"
        minSdk = 21
        targetSdk = 35
        versionCode = 10
        versionName = "0.3.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // 环信 5.x SDK（由宿主直接引入）
    implementation("io.hyphenate:hyphenate-chat:5.2.1")
    // 环信 UIKit 5.x 核心与三个独立二期插件（通过 settings.gradle.kts includeBuild 本地集成）
    implementation("io.github.easemobcommunity:emkit:0.3.2")
    implementation("io.github.easemobcommunity:emkit-reaction:0.3.2")
    implementation("io.github.easemobcommunity:emkit-thread:0.3.2")
    implementation("io.github.easemobcommunity:emkit-translate:0.3.2")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
