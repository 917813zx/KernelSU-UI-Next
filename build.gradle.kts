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

// Keep Android's install/update versionCode above both the old 33674 release and the previous test build 33675.
// The user-facing versionName is the requested simple label: 32675.
extra["managerVersionCode"] = 33676
extra["managerVersionName"] = "v3.3.2-8-gaa2bf79f"
