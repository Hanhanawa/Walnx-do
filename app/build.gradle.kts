import cc.star0.wear.lib.cnwearoverlay.gradle.CnWearOverlayPlugin.ExtractRuntimeJars
import cc.star0.wear.lib.cnwearoverlay.gradle.asm.CnWearOverlayClassVisitorFactory
import com.android.build.api.instrumentation.InstrumentationScope
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.lsplugin.apksign)
    alias(libs.plugins.cnwearoverlay) apply false
}

baselineProfile {
    mergeIntoMain = true
    saveInSrc = true
    automaticGenerationDuringBuild = false
}

val walnxAbi = providers.gradleProperty("walnxAbi").orNull
require(walnxAbi == null || walnxAbi in setOf("armeabi-v7a", "arm64-v8a", "x86")) {
    "Unsupported -PwalnxAbi: $walnxAbi"
}

fun externalSigningFile(path: String): File {
    val file = rootProject.file(path).canonicalFile
    require(!file.toPath().startsWith(rootDir.canonicalFile.toPath())) {
        "Signing files must be outside the project directory."
    }
    return file
}

run {
    val local by lazy {
        val home = providers.environmentVariable("HOME").getOrElse(System.getProperty("user.home"))
        val path = providers.environmentVariable("WALNXDO_SIGN_PROPERTIES").orNull?.takeIf { it.isNotBlank() }
            ?: "$home/.config/walnxdo/sign.properties"
        val file = externalSigningFile(path)
        Properties().apply {
            if (file.isFile) file.reader(Charsets.UTF_8).use { load(it) }
        }
    }
    // Only accept explicit -P overrides, not signing values from the project's gradle.properties.
    val cli = gradle.startParameter.projectProperties
    val names = listOf("KEYSTORE_FILE", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
    val inputs = names.associateWith { name ->
        cli[name]?.takeIf { it.isNotBlank() }
            ?: providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
            ?: local.getProperty(name)?.takeIf { it.isNotBlank() }
            ?: return@run
    }
    // apksign 1.5 otherwise falls back to debug signing for release.
    val keystore = externalSigningFile(inputs.getValue("KEYSTORE_FILE"))
    require(keystore.isFile) { "KEYSTORE_FILE must point to an existing keystore." }

    // The setters read project.findProperty immediately. Keep file/env secrets out of :app:properties.
    inputs.forEach { (name, value) -> extra[name] = value }
    extra["KEYSTORE_FILE"] = keystore.absolutePath
    try {
        apksign {
            storeFileProperty = "KEYSTORE_FILE"
            storePasswordProperty = "KEYSTORE_PASSWORD"
            keyAliasProperty = "KEY_ALIAS"
            keyPasswordProperty = "KEY_PASSWORD"
        }
    } finally {
        names.forEach { extra[it] = cli[it] }
    }
}

android {
    namespace = "com.hanhanawa.walnxdo"

    defaultConfig {
        applicationId = "com.hanhanawa.walnxdo"
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        versionCode = providers.gradleProperty("walnxVersionCode").map(String::toInt).getOrElse(1)
        versionName = "0.1.0"
        walnxAbi?.let { ndk.abiFilters.add(it) }
    }

    buildTypes {
        // apksign configures every build type; never use the release key for debug.
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            vcsInfo.include = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("zh-rCN", "en", "zh-rTW")
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    packaging {
        jniLibs.useLegacyPackaging = true
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "DebugProbesKt.bin",
            "kotlin-tooling-metadata.json",
        )
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        baseline = file("lint-baseline.xml")
    }
}

val wearOverlayRuntime = tasks.register<ExtractRuntimeJars>("extractWearOverlayRuntime") {
    outputDir.set(layout.buildDirectory.dir("cnwearoverlay/wear"))
    resources.set(listOf("/cnwearoverlay-runtime.jar", "/cnwearoverlay-stub.jar"))
}

androidComponents {
    // Connected tests install and remove the target. Keep them off the user's application ID.
    finalizeDsl { app ->
        listOf("nonMinifiedRelease", "benchmarkRelease").forEach { name ->
            app.buildTypes.named(name) {
                applicationIdSuffix = ".profile"
                signingConfig = app.signingConfigs.getByName("debug")
            }
        }
    }

    onVariants { variant ->
        variant.instrumentation.transformClassesWith(
            CnWearOverlayClassVisitorFactory::class.java,
            InstrumentationScope.ALL,
        ) { parameters ->
            parameters.enabled.set(true)
            parameters.patchHapticsKt.set(true)
            parameters.injectHasWearSdk.set(true)
            parameters.remapXiaomiConstants.set(true)
            parameters.patchDynamicColor.set(false)
            parameters.patchAmbientMode.set(false)
        }

        val buildType = variant.buildType
        if (buildType == "release") {
            variant.packaging.resources.excludes.add("META-INF/*.version")
        }
        // Keep app-debug.apk for the existing local install command.
        if (buildType == "release" || (buildType == "debug" && walnxAbi != null)) {
            val abi = walnxAbi ?: "universal"
            val unsigned = buildType == "release" && android.buildTypes.getByName("release").signingConfig == null
            val suffix = if (unsigned) "-unsigned" else ""
            variant.outputs.forEach { output ->
                output.outputFileName.set(
                    output.versionName.zip(output.versionCode) { name, code ->
                        "WalnxDo_${name}_$code-$abi-$buildType$suffix.apk"
                    },
                )
            }
        }
    }
}

dependencies {
    baselineProfile(project(":baselineprofile"))
    implementation(libs.androidx.profileinstaller)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.material3)

    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.navigation3)
    implementation(libs.androidx.wear.compose.ui.tooling)
    implementation(libs.androidx.wear.input)
    implementation(files(wearOverlayRuntime.map { it.outputDir.file("cnwearoverlay-runtime.jar") }).builtBy(wearOverlayRuntime))
    implementation(files(wearOverlayRuntime.map { it.outputDir.file("cnwearoverlay-stub.jar") }).builtBy(wearOverlayRuntime))

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.okhttp)
    implementation(libs.coil.base)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.serialization)
    implementation(libs.kotlinx.serialization.json)

    // Markdown
    implementation(libs.commonmark)
    implementation(libs.commonmark.ext.gfm.tables)
    implementation(libs.commonmark.ext.gfm.strikethrough)
    implementation(libs.commonmark.ext.autolink)
    implementation(libs.commonmark.ext.task.list.items)
    implementation(libs.syntaxmp.tokenizer)
    implementation(libs.jsoup)
    implementation(libs.androidsvg)
    implementation(libs.accompanist.drawablepainter)
    implementation(libs.material.color.utilities)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
