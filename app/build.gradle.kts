plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.supermanh.usbeject"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.supermanh.usbeject"
        minSdk = 21
        targetSdk = 34
        versionCode = 130
        versionName = "1.30"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // ky bang debug key de cai duoc ngay (app dung ca nhan)
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
