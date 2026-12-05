plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.talkingleo.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.talkingleo.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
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
    implementation("androidx.media3:media3-ui:1.4.1")
    // YouTube fallback (Videos tab): IFrame Player API via the
    // android-youtube-player library. Google's official YouTube Android
    // Player API is discontinued — this wrapper plays through YouTube's
    // own web player, so it is ToS-compliant. Only used when Cloudinary
    // fails AND the video has a youtubeId (see CloudinaryConfig.kt).
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:12.1.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
