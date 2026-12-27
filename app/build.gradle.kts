import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Values read from local.properties (not committed), then from gradle.properties or ~/.gradle/gradle.properties
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun bloomitProperty(name: String, default: String): String =
    localProperties.getProperty(name) ?: providers.gradleProperty(name).orNull ?: default

// Production API. Both builds use it unless bloomit.debugApiUrl points the debug build to a local server
val prodApiUrl = bloomitProperty("bloomit.releaseApiUrl", "https://api.bloomit.escapin.dev/api/v1")
val debugApiUrl = bloomitProperty("bloomit.debugApiUrl", prodApiUrl)
// Web OAuth client of the Google Cloud project, same value as GOOGLE_WEB_CLIENT_ID on the server
val googleWebClientId = bloomitProperty("bloomit.googleWebClientId", "")

android {
    namespace = "com.bloomit.android"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.bloomit.android"
        // Health Connect (connect-client 1.1.0) and java.time need Android 8
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiUrl\"")
        }
        release {
            buildConfigField("String", "API_BASE_URL", "\"$prodApiUrl\"")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Home screen widgets
    implementation(libs.androidx.glance.appwidget)
    // Steps, water and sleep from Health Connect (Premium)
    implementation(libs.androidx.health.connect.client)
    // Step reading every 15 minutes
    implementation(libs.androidx.work.runtime)
    // Google sign in through Credential Manager
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)
    // Premium subscription
    implementation(libs.google.play.billing)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
