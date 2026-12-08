plugins {
    id("com.android.application")
}

android {
    namespace = "vn.linh.doomcalendar"
    compileSdk = 36

    defaultConfig {
        applicationId = "vn.linh.doomcalendar"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "1.5.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
}
