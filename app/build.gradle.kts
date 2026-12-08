import java.io.FileInputStream
import java.util.Properties

val envFile = rootProject.file(".env")
val envProps = Properties()
if (envFile.exists()) {
    envFile.inputStream().use { envProps.load(it) }
}

val apiKey = envProps.getProperty("GROQ_API_KEY") ?: ""
val apiModel = envProps.getProperty("GROQ_MODEL") ?: "llama-3.3-70b-versatile"

plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.plume.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.plume.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GROQ_API_KEY", "\"$apiKey\"")
        buildConfigField("String", "GROQ_MODEL", "\"$apiModel\"")
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.okhttp)
    implementation(libs.markwon)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}