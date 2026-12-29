plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.febihub.ilmek"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.febihub.ilmek"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "2.1.0"
    }
    signingConfigs {
        // Herkese açık anahtar: yalnız elden kurulum içindir. Play Store'a çıkarken ayrı ve gizli bir anahtar kullanılmalı.
        create("elden") {
            storeFile = rootProject.file("imza/ilmek-elden.jks")
            storePassword = "ilmek-elden"
            keyAlias = "ilmek"
            keyPassword = "ilmek-elden"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("elden")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    dependenciesInfo { includeInApk = false; includeInBundle = false }
    packaging { resources.excludes += setOf("kotlin/**", "META-INF/*.version", "META-INF/*.kotlin_module", "DebugProbesKt.bin", "kotlin-tooling-metadata.json") }
    lint { abortOnError = true; checkReleaseBuilds = true; disable += setOf("OldTargetApi", "GradleDependency", "AndroidGradlePluginVersion") }
}
// Bağımlılık yok: oyun yalnız Kotlin'in kendi kitaplığını ve Android'i kullanır.
