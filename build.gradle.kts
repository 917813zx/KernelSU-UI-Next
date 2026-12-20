plugins {
    alias(libs.plugins.agp.app) apply false
    alias(libs.plugins.kotlin) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

extra["androidMinSdkVersion"] = 26 // Android 8.0 Oreo
extra["androidTargetSdkVersion"] = 37
extra["androidCompileSdkVersion"] = 37
extra["androidCompileSdkVersionMinor"] = 2
extra["androidBuildToolsVersion"] = "37.0.0"
extra["androidSourceCompatibility"] = JavaVersion.VERSION_21
extra["androidTargetCompatibility"] = JavaVersion.VERSION_21

// Keep the package's versionCode monotonic so this build can update the
// supplied KernelSU-UI v3.3.0-74-g6e386044 / 33674 build in place.
extra["managerVersionCode"] = 32775-7
extra["managerVersionName"] = "v3.3.2-8-gaa2bf79f"
