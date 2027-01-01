plugins { id("com.android.library") }
android { namespace = "com.jcc.ai.vision"; compileSdk = 34; defaultConfig { minSdk = 26 } }
dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
}
