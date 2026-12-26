plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.hanhanawa.walnxdo.baselineprofile"
    targetProjectPath = ":app"

    defaultConfig {
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

baselineProfile {
    useConnectedDevices = true
}

// The target APK already contains its runtime. Resolving its dependencies here selects JVM stubs.
configurations.matching { it.name.endsWith("TestedApks") }.configureEach {
    isTransitive = false
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.runner)
}
