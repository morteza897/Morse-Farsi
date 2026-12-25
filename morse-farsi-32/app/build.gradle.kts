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
        java.srcDirs("../../app/src/main/java")
        res.srcDirs("../../app/src/main/res")
        assets.srcDirs("../../app/src/main/assets")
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

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation(files("../../app/libs/foxlet-v0.5.0.aar"))
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
}
