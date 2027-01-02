plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.jcc.ai.app"
    compileSdk = 34
    defaultConfig { applicationId = "com.jcc.ai.app"; minSdk = 26; targetSdk = 34; versionCode = 1; versionName = "0.1" }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    signingConfigs {
        create("stableDebug") {
            storeFile = file("jcc-debug.jks")
            storePassword = "jcc12345"
            keyAlias = "jcc"
            keyPassword = "jcc12345"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("stableDebug") }
    }
}
dependencies {
    implementation(project(":vision"))
    implementation(project(":state-manager"))
    implementation(project(":decision-engine"))
    implementation(project(":simulator"))
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.material3:material3:1.3.0")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
}
