import com.android.build.api.dsl.CommonExtension
import com.diffplug.spotless.LineEnding

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.spotless)
}

spotless {
    lineEndings = LineEnding.UNIX
    kotlinGradle {
        target("*.gradle.kts", "app/build.gradle.kts", "baselineprofile/build.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
    kotlin {
        target("baselineprofile/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
}

val javaVersion = JavaVersion.toVersion(libs.versions.jvm.get())
val sdk = libs.versions.androidCompileSdk.get().toInt()
val sdkMinor = libs.versions.androidCompileSdkMinor.get().toInt()
val minimumSdk = libs.versions.androidMinSdk.get().toInt()

subprojects {
    listOf("com.android.application", "com.android.test").forEach { pluginId ->
        pluginManager.withPlugin(pluginId) {
            extensions.configure<CommonExtension> {
                compileSdk {
                    version = release(sdk) { minorApiLevel = sdkMinor }
                }
                defaultConfig.minSdk = minimumSdk
                compileOptions.sourceCompatibility = javaVersion
                compileOptions.targetCompatibility = javaVersion
            }
        }
    }
}
