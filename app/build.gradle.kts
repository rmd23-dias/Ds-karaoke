plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.dsgame.dskaraoke"
    compileSdk = 35
    defaultConfig {
        applicationId = "id.dsgame.dskaraoke"
        minSdk = 23
        targetSdk = 28
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "YOUTUBE_API_KEY", "\"\${providers.gradleProperty("YOUTUBE_API_KEY").orElse("").get()}\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
