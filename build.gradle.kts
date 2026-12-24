plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "app.golos"
    compileSdk = 35
    defaultConfig {
        applicationId = "app.golos"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
        ndk { abiFilters += "arm64-v8a" }
    }
    androidResources { noCompress += "onnx" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation(files("libs/sherpa-onnx.aar")) }
