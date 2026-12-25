import java.util.Properties

plugins {
    // AGP 9 provides built-in Kotlin support (KGP 2.2.10+), so the
    // org.jetbrains.kotlin.android plugin is intentionally not applied.
    alias(libs.plugins.android.application)
}

// Release signing key, kept out of git: a `keystore.properties` at the repo root
// (see CONTRIBUTING.md, "Publishing a release"). Without it, release builds are
// left unsigned so CI and fresh checkouts still build.
val keystoreProps = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

// The Kyocera Cadence (S2720) refuses every package outside com.android.cts.*;
// build for it with -PlauncherPackage=com.android.cts.flipos.launcher
// (see CONTRIBUTING.md, "The Kyocera Cadence build").
val launcherPackage = (findProperty("launcherPackage") as String?) ?: "com.flipos.launcher"

// Version: the release workflow passes the tag (-PlauncherVersion=v1.2.0).
// versionCode = major * 10000 + minor * 100 + patch, so a higher tag always updates.
val launcherVersion = ((findProperty("launcherVersion") as String?) ?: "1.1.0").removePrefix("v")
val launcherVersionCode = launcherVersion.split('.').map { it.toInt() }
    .let { (major, minor, patch) -> major * 10000 + minor * 100 + patch }

android {
    namespace = "com.flipos.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = launcherPackage
        minSdk = 21
        targetSdk = 34
        versionCode = launcherVersionCode
        versionName = launcherVersion
    }

    signingConfigs {
        keystoreProps?.let { props ->
            create("release") {
                storeFile = rootProject.file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Every published release must be signed with this same key, and
            // carry a higher versionCode, or devices refuse the in-app update.
            if (keystoreProps != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        // With AGP 9's built-in Kotlin support, this alone also pins Kotlin's
        // own jvmTarget to 17 (no separate `kotlin { jvmToolchain(17) }` or
        // kotlinOptions.jvmTarget needed) - compilation still runs on
        // whichever JDK launched Gradle, it just emits 17-level bytecode.
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.google.material)
    implementation(libs.androidx.palette.ktx)

    testImplementation(libs.junit)
}
