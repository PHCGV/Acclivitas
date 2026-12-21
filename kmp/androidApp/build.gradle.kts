plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Preserve official classes/JNI unchanged while retaining SDK 36. The source
// application pins the same corrected runtime; the AAR metadata asks for API 37.
abstract class UnpackZstdTask : DefaultTask() {
    @get:InputFile abstract val archiveFile: RegularFileProperty
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty
    @get:OutputDirectory abstract val jniDirectory: DirectoryProperty
    @get:javax.inject.Inject abstract val fileSystemOperations: org.gradle.api.file.FileSystemOperations
    @get:javax.inject.Inject abstract val archiveOperations: org.gradle.api.file.ArchiveOperations

    @TaskAction fun unpack() {
        fileSystemOperations.sync {
            from(archiveOperations.zipTree(archiveFile))
            include("classes.jar", "jni/**")
            into(outputDirectory)
        }
    }
}
val zstdAndroid by configurations.creating { isTransitive = false }
val unpackZstd by tasks.registering(UnpackZstdTask::class) {
    archiveFile.set(layout.file(provider { zstdAndroid.singleFile }))
    outputDirectory.set(layout.buildDirectory.dir("generated/zstd"))
    jniDirectory.set(outputDirectory.dir("jni"))
}
androidComponents.onVariants { variant ->
    variant.sources.jniLibs?.addGeneratedSourceDirectory(unpackZstd) { it.jniDirectory }
}

android {
    namespace = "br.com.acclivitas.prototype"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.acclivitas.prototype"
        minSdk = 29
        targetSdk = 36
        versionCode = 9
        versionName = "0.0.8-piloto"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("Boolean", "DEFAULT_NATIVE_MONITOR", "false")
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isDebuggable = false
        }
        create("nativeDebug") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".native"
            versionNameSuffix = "-native"
            buildConfigField("Boolean", "DEFAULT_NATIVE_MONITOR", "true")
            matchingFallbacks += listOf("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    zstdAndroid("com.github.luben:zstd-jni:1.5.7-25@aar")
    implementation(files(unpackZstd.flatMap { it.outputDirectory.file("classes.jar") }))
    testImplementation("com.github.luben:zstd-jni:1.5.7-25")
    implementation(project(":core"))
    implementation(project(":shared"))
    implementation(libs.compose.runtime)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.room.runtime)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.sqlite.framework)
    testImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
