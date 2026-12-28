plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.foxtune"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.example.foxtune"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Ship just the engine matching the device CPU.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }
    packaging.jniLibs.useLegacyPackaging = true

    // The optional test observer never ships in release builds or normal debug APKs.
    if (providers.gradleProperty("siteProbe").orNull == "true") {
        sourceSets.getByName("debug").assets.directories.add("src/siteProbe/assets")
    }

    testOptions {
        managedDevices.localDevices.create("pixel2Api35") {
            device = "Pixel 2"
            apiLevel = 35
            systemImageSource = "aosp"
            testedAbi = "x86_64"
        }
    }

    buildFeatures { compose = true }
}

dependencies {
    implementation(libs.mozilla.geckoview)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.compose.material.icons.core)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.uiautomator)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

tasks.register("checkArm64Size") {
    group = "verification"
    description = "Verify the compressed ARM64 release APK against the 120 MB budget."
    dependsOn("assembleRelease")
    val artifacts = layout.buildDirectory.dir("outputs/apk/release")
    doLast {
        val apk = artifacts.get().asFile.listFiles().orEmpty()
            .single { it.name.endsWith(".apk") && "arm64-v8a" in it.name }
        val bytes = apk.length()
        logger.lifecycle("${apk.name}: $bytes bytes (budget 120,000,000 bytes)")
        check(bytes in 1L..120_000_000L) { "ARM64 release exceeds the 120 MB APK budget" }
    }
}
