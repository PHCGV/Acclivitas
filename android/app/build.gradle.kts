plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// The upstream Android AAR sets minCompileSdk=37 although its code targets API 21.
// Package the official unchanged classes/JNI on SDK 36 (API 37 is not in sdkmanager yet).
// Keep the corrected runtime instead of downgrading to an affected Zstandard release.
val zstdAndroid by configurations.creating { isTransitive=false }
val unpackZstd by tasks.registering(Sync::class) {
    from({ zipTree(zstdAndroid.singleFile) }) { include("classes.jar", "jni/**") }
    into(layout.buildDirectory.dir("generated/zstd"))
}
tasks.named("preBuild").configure { dependsOn(unpackZstd) }

val verifyOfflineTts by tasks.registering {
    doLast {
        check(rootProject.file("../.tooling/tts/runtime/android/sherpa-onnx-1.12.32.aar").isFile &&
            rootProject.file("../.tooling/tts/android-assets/tts/catalog.json").isFile) {
            "Prepare o TTS offline na raiz: python3 tools/prepare-tts.py --platform android"
        }
    }
}
tasks.named("preBuild").configure { dependsOn(verifyOfflineTts) }

android {
    namespace = "br.com.pausa"
    sourceSets.getByName("main").assets.srcDir(rootProject.file("../.tooling/tts/android-assets"))
    androidResources { noCompress += "onnx" }
    sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/zstd/jni"))
    compileSdk = 36
    defaultConfig {
        applicationId = "br.com.pausa"
        minSdk = 29
        targetSdk = 36
        versionCode = 8
        versionName = "0.8.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        getByName("release") {
            isDebuggable = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(files(rootProject.file("../.tooling/tts/runtime/android/sherpa-onnx-1.12.32.aar")))
    implementation(project(":core"))
    zstdAndroid("com.github.luben:zstd-jni:1.5.7-25@aar")
    implementation(files(unpackZstd.map { it.destinationDir.resolve("classes.jar") }))
    testImplementation("com.github.luben:zstd-jni:1.5.7-25")
    implementation(platform("androidx.compose:compose-bom:2025.11.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:rules:1.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.11.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
