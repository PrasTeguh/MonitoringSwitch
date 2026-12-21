plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.netswitch.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.netswitch.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    // Keep Java and Kotlin bytecode targets aligned for Android builds.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}

// Package the existing PWA into the Android app at build time.
// No Node.js or React build step is involved.
val copyPwaAssets by tasks.registering(Sync::class) {
    from("../../frontend")
    into(layout.projectDirectory.dir("src/main/assets/web"))
}
tasks.named("preBuild").configure {
    dependsOn(copyPwaAssets)
}
