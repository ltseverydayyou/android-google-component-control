plugins {
    id("com.android.application")
}

android {
    namespace = "com.google.android.safetycore"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.google.android.safetycore"
        minSdk = 23
        targetSdk = 24
        versionCode = 2147483647
        versionName = "2147483647-placeholder"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}
