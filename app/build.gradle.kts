import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val peekKeystorePath = System.getenv("PEEK_KEYSTORE")
val peekKeystoreFile = peekKeystorePath?.let { file(it) }
val peekKeystorePassword = System.getenv("PEEK_KEYSTORE_PASSWORD")
val peekKeyAlias = System.getenv("PEEK_KEY_ALIAS") ?: "peek-release"
val peekKeyPassword = System.getenv("PEEK_KEY_PASSWORD") ?: peekKeystorePassword

// Golden-image tests render Compose on the JVM (Roborazzi over Robolectric).
// Recording is opt-in; a plain `testDebugUnitTest` verifies the committed PNGs.
val recordScreenshotBaselines =
    providers.gradleProperty("roborazzi.test.record").orNull?.toBoolean() ?: false

android {
    namespace = "com.avi.peek"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.avi.peek"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "1.7.0"
        vectorDrawables.useSupportLibrary = true
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (peekKeystoreFile?.exists() == true && !peekKeystorePassword.isNullOrBlank()) {
            create("release") {
                storeFile = peekKeystoreFile
                storePassword = peekKeystorePassword
                keyAlias = peekKeyAlias
                keyPassword = peekKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/DEPENDENCIES",
        )
    }

    lint {
        // Lint runs as its own CI gate; release assembly stays reproducible.
        checkReleaseBuilds = false
        abortOnError = true
        warningsAsErrors = false
    }

    testOptions {
        unitTests {
            // Robolectric needs the merged manifest and real resources on the
            // JVM test classpath.
            isIncludeAndroidResources = true
            // Robolectric loads the Android framework in-process; the default
            // 512 MB unit-test heap is not enough for it.
            all {
                it.maxHeapSize = "1g"
                // Roborazzi decides what to do from system properties and does
                // nothing at all when they are absent, so verification is the
                // default: a stray run can never quietly rewrite a baseline.
                it.systemProperty("roborazzi.test.record", recordScreenshotBaselines.toString())
                it.systemProperty("roborazzi.test.verify", (!recordScreenshotBaselines).toString())
                it.systemProperty("roborazzi.compare.output.dir", "build/outputs/roborazzi")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.add("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
        freeCompilerArgs.add("-opt-in=androidx.compose.foundation.ExperimentalFoundationApi")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-process:2.9.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.9.1")

    implementation("androidx.room:room-runtime:2.7.1")
    implementation("androidx.room:room-ktx:2.7.1")
    ksp("androidx.room:room-compiler:2.7.1")

    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.2")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("io.coil-kt:coil-compose:2.7.0")

    implementation("androidx.media3:media3-exoplayer:1.6.1")
    implementation("androidx.media3:media3-ui:1.6.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.6.1")

    testImplementation("junit:junit:4.13.2")
    // Runs the real Android framework on the JVM (SQLite, ConnectivityManager,
    // Resources), so framework coverage no longer needs a device.
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("com.squareup.okhttp3:okhttp-tls:4.12.0")
    // Renders Compose to a PNG on the JVM and compares it with the goldens
    // committed under app/src/test/screenshots. 1.60.0 is the last release
    // compiled with Kotlin 2.0 metadata, which the 2.1 toolchain here can read;
    // 1.61+ ships 2.3 metadata and fails to compile against Kotlin 2.1.20.
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.60.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.60.0")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    // Compose UI testing still declares espresso-core 3.5.x transitively, whose
    // InputManagerEventInjectionStrategy reflects on InputManager.getInstance() --
    // a hidden API removed in Android 16/17. 3.7.0 uses getSystemService instead.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
}
