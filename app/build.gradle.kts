plugins { id("com.android.application") }
val buildCode = providers.gradleProperty("rockyBuildCode").orNull?.toIntOrNull()?.coerceAtLeast(1) ?: 1
android {
    namespace = "de.firetvstick2k2.rockysurvival"
    compileSdk { version = release(36) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "de.firetvstick2k2.rockysurvival"
        minSdk = 28
        targetSdk = 35
        versionCode = buildCode
        versionName = "0.1.$buildCode"
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }
    System.getenv("ANDROID_KEYSTORE_PATH")?.let { keyPath ->
        signingConfigs {
            create("release") {
                storeFile = file(keyPath)
                require(storeFile?.isFile == true) { "Release keystore not found" }
                storePassword = requireNotNull(System.getenv("ANDROID_KEYSTORE_PASSWORD"))
                keyAlias = requireNotNull(System.getenv("ANDROID_KEY_ALIAS"))
                keyPassword = requireNotNull(System.getenv("ANDROID_KEY_PASSWORD"))
            }
        }
        buildTypes {
            getByName("release") {
                signingConfig = signingConfigs.getByName("release")
                isMinifyEnabled = false
            }
        }
    }
    buildFeatures { aidl = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources { noCompress += "onnx" }
    packaging { resources.merges += setOf("META-INF/LICENSE", "META-INF/LICENSE.txt", "META-INF/NOTICE", "META-INF/NOTICE.txt", "META-INF/DEPENDENCIES") }
}
dependencies {
    implementation("androidx.core:core:1.13.1")
    // Same Media3 playback version as RMC DivX. No session/service or streaming dependencies.
    implementation("androidx.media3:media3-exoplayer:1.9.1")
    implementation("androidx.media3:media3-ui:1.9.1")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    // Published fixed Maven Central release, no network tile/routing provider.
    implementation("org.mapsforge:mapsforge-map-android:0.25.0")
    implementation("org.mapsforge:mapsforge-themes:0.25.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
