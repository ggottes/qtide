import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.chaquopy)
}

android {
    namespace = "com.qtide.app"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.qtide.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 26
        versionName = "1.7.0"

        // Embedded Python (Chaquopy) for the Apple Music backend. Python 3.12+ ships
        // 64-bit native libraries only, so the app no longer builds for armeabi-v7a/x86.
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    // Release artifacts: one universal APK with every bundled ABI plus per-ABI splits
    // (the arm64-v8a split is published as qtide_arm64-v8a.apk next to qtide_universal.apk).
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    // Release signing material lives outside the repo: qtide-app/keystore.properties
    // (gitignored) points at the keystore in the user's safe folder.
    val keystoreProps = Properties().apply {
        val file = rootProject.file("keystore.properties")
        if (file.isFile) file.inputStream().use { load(it) }
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 code shrinking + resource shrinking keep the three release APKs under 50 MB.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystoreProps.getProperty("storeFile") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        // Compress bundled native libs (Python, crypto, okhttp) inside the APK; Android extracts
        // them on install. Cuts the download size by roughly a third.
        jniLibs {
            useLegacyPackaging = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = false
        checkDependencies = false
    }
}

// Local, gitignored settings: Android SDK path and the Python 3.13 interpreter used by Chaquopy.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

// Apple Music support embeds Hiro (AGPL-3.0) as unmodified Python source under
// app/src/main/python. The build machine needs the same Python minor version (3.13):
// point `python.buildPython` in local.properties (or QTIDE_BUILD_PYTHON) at it.
val buildPythonPath: String =
    localProps.getProperty("python.buildPython")?.takeIf { it.isNotBlank() }
        ?: System.getenv("QTIDE_BUILD_PYTHON")?.takeIf { it.isNotBlank() }
        ?: "python"

chaquopy {
    defaultConfig {
        version = "3.13"
        buildPython(buildPythonPath)
        // Ship .py source instead of bytecode for app Python: smaller APK and no src pyc duplication.
        pyc {
            src = false
        }
        pip {
            install("cryptography>=41.0")
            install("httpx[http2]>=0.27")
            install("loguru>=0.7")
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.documentfile)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.jaudiotagger)

    testImplementation(libs.junit)
}
