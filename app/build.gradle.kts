import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.weave.app) // Weave's app checks: no Weave lint rule switched off, anywhere
}

// --- Version Management (auto-bumped on APK builds, used by APK Release Manager) ---
val versionPropertiesFile = rootProject.file("version.properties")

fun loadVersionProperties(): Properties {
    val props = Properties()
    if (versionPropertiesFile.exists()) versionPropertiesFile.inputStream().use { props.load(it) }
    return props
}

val taskNames = gradle.startParameter.taskNames
val isApkBuildTask = taskNames.any { task ->
    val lower = task.lowercase()
    lower.contains("assemble") || lower.contains("bundle") || lower.contains("package")
}
val skipBump = project.hasProperty("noBump") || project.hasProperty("skipBump")

val versionProps = loadVersionProperties()
val currentVersionCode = versionProps.getProperty("versionCode", "1").trim().toIntOrNull() ?: 1
val currentMajor = versionProps.getProperty("versionMajor", "1").trim().toIntOrNull() ?: 1
val currentMinor = versionProps.getProperty("versionMinor", "0").trim().toIntOrNull() ?: 0
val currentPatch = versionProps.getProperty("versionPatch", "0").trim().toIntOrNull() ?: 0

var resolvedVersionCode = currentVersionCode
var resolvedVersionName = "$currentMajor.$currentMinor.$currentPatch"

if (isApkBuildTask && !skipBump) {
    resolvedVersionCode = currentVersionCode + 1
    val newPatch = currentPatch + 1
    resolvedVersionName = "$currentMajor.$currentMinor.$newPatch"
    versionProps.setProperty("versionCode", resolvedVersionCode.toString())
    versionProps.setProperty("versionPatch", newPatch.toString())
    versionPropertiesFile.outputStream().use {
        versionProps.store(it, "APK Version Configuration - Auto-incremented on APK builds")
    }
    println(">> [APK Release Manager] Auto-incremented version to $resolvedVersionName (versionCode $resolvedVersionCode)")
}

// CI (release-apk.yml) passes VERSION_CODE / VERSION_NAME; local builds bump version.properties.
System.getenv("VERSION_CODE")?.toIntOrNull()?.let { resolvedVersionCode = it }
System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() }?.let { resolvedVersionName = it }

android {
    namespace = "com.braine.app"
    compileSdk { version = release(37) { minorApiLevel = 1 } } // what Weave compiles against

    defaultConfig {
        applicationId = "com.braine.app"
        minSdk = 26
        targetSdk = 37
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
    }

    signingConfigs {
        create("release") {
            val keystoreProperties = Properties()
            val keystorePropertiesFile = rootProject.file("keystore.properties")
            if (keystorePropertiesFile.exists()) keystoreProperties.load(FileInputStream(keystorePropertiesFile))

            val storeF = rootProject.file(keystoreProperties.getProperty("storeFile") ?: "braine-release.keystore")
            if (storeF.exists()) {
                storeFile = storeF
                storePassword = keystoreProperties.getProperty("storePassword") ?: System.getenv("KEYSTORE_PASSWORD") ?: ""
                keyAlias = keystoreProperties.getProperty("keyAlias") ?: "braine"
                keyPassword = keystoreProperties.getProperty("keyPassword") ?: System.getenv("KEY_PASSWORD") ?: ""
            } else {
                val debugSigning = getByName("debug")
                storeFile = debugSigning.storeFile
                storePassword = debugSigning.storePassword
                keyAlias = debugSigning.keyAlias
                keyPassword = debugSigning.keyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":themes:braine")) // Braine's own Weave theme
    implementation(libs.weave.components) // Tier 1 Core
    implementation(libs.weave.components.extended) // Tier 2: sliders, stat rows, icon tiles…
    implementation(libs.weave.components.data) // Tier 3: charts and heatmap
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    testImplementation(libs.junit)
}
