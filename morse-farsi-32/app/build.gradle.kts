plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.morsefarsi"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.morsefarsi32"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-32"
        ndk { abiFilters += "armeabi-v7a" }
    }

    sourceSets.getByName("main") {
        manifest.srcFile("src/main/AndroidManifest.xml")
        // Shared app sources are staged below with the 64-bit translation
        // engine excluded. Android's Java exclude rules do not reliably
        // exclude Kotlin files from the Kotlin compiler source roots.
        java.srcDirs(layout.buildDirectory.dir("generated/shared32/java"), "src/main/java")
        res.srcDirs("../../app/src/main/res")
        assets.srcDirs("../../app/src/main/assets", "src/main/assets")
        jniLibs.srcDir("src/main/jniLibs")
    }

    // Run the same pure Kotlin unit-test suite against the ARMv7 app sources.
    sourceSets.getByName("test") {
        java.srcDir("../../app/src/test/java")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += "-Xskip-metadata-version-check"
    }
}

val stageSharedSources32 by tasks.registering(Sync::class) {
    from("../../app/src/main/java")
    exclude("**/OfflineTranslationEngine.kt")
    into(layout.buildDirectory.dir("generated/shared32/java"))
}

tasks.named("preBuild").configure {
    dependsOn(stageSharedSources32)
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
}
