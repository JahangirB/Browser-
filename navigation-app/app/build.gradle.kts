import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

fun secret(name: String): String = (System.getenv(name) ?: providers.gradleProperty(name).orNull ?: "")

android {
    namespace = "com.waypoint.nav"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.waypoint.nav"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.1." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
        buildConfigField("String", "SUPABASE_URL", "\"${secret("WAYPOINT_SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${secret("WAYPOINT_SUPABASE_ANON_KEY")}\"")
        buildConfigField("String", "TOMTOM_KEY", "\"${secret("WAYPOINT_TOMTOM_KEY")}\"")
        // Phones only: leave out the x86 map engine builds that exist for emulators.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("WAYPOINT_KEYSTORE_FILE")
            if (!ks.isNullOrBlank()) {
                storeFile = file(ks)
                storePassword = System.getenv("WAYPOINT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("WAYPOINT_KEY_ALIAS")
                keyPassword = System.getenv("WAYPOINT_KEY_PASSWORD")
            } else {
                storeFile = file("waypoint-debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Car template tests run on Robolectric so the library's span and list checks are real.
    testOptions { unitTests.isIncludeAndroidResources = true }
    // Reuse core's recorded service responses (e.g. a real London route) in app tests.
    sourceSets["test"].resources.srcDir("../core/src/test/resources")

    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.maplibre)
    implementation(libs.car.app)
    implementation(libs.play.location)
    implementation(libs.okhttp)
    implementation(libs.coroutines.android)
    implementation(libs.coroutines.play)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
