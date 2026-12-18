plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.sherubhai3d.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sherubhai3d.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true }
    // Compose Compiler is now a Gradle plugin (Kotlin 2.0+):
    // org.jetbrains.kotlin.plugin.compose — applied above. Do NOT
    // bring back composeOptions / kotlinCompilerExtensionVersion.

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.activity:activity-compose:1.9.2")
    // Schedules the twice-daily Sheru reminder notifications
    // (see SheruReminders.kt). Survives reboots; no server needed.
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    // In-app update prompt: when a newer version is on Google Play, the
    // app offers "Update now / Later" (see MainActivity).
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.3.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.5")
    // Provides Theme.Material3.DayNight.NoActionBar used by themes.xml —
    // the Compose material3 library does NOT include that XML theme.
    implementation("com.google.android.material:material:1.12.0")
    // 3D lion: Google Filament renders the sheru.glb model (see
    // app/src/main/assets/README.txt). No model file = the app uses the
    // 2D drawing instead, so it still runs without it.
    // Filament 1.75.0 is the newest version that builds with this project's
    // compileSdk 35: 1.76.0 and later require compileSdk 37.
    implementation("com.google.android.filament:filament-android:1.75.0")
    implementation("com.google.android.filament:gltfio-android:1.75.0")
    implementation("com.google.android.filament:filament-utils-android:1.75.0")
    // Video playback (Videos tab): Media3 ExoPlayer + PlayerView UI.
    // Streams Sheru's videos from Cloudinary (see CloudinaryConfig.kt).
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    // HLS (.m3u8) support is a separate module — without it ExoPlayer
    // crashes instantly on the Videos tab with ClassNotFoundException
    // HlsMediaSource$Factory the moment it gets an HLS URL.
    implementation("androidx.media3:media3-exoplayer-hls:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    // Shop images hosted on Cloudinary: Coil loads and caches them from URLs.
    implementation("io.coil-kt:coil-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
