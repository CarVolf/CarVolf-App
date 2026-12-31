import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

/*
 * Which data the app uses.
 * Debug: local.properties at the project root (never committed). Without the line, sample data.
 *   carvolf.customerApiBaseUrl=http://10.0.2.2:6003     # the emulator's name for this computer
 *   carvolf.customerApiBaseUrl=http://localhost:6003    # a phone, after: adb reverse tcp:6003 tcp:6003
 * Release: liveCustomerApi below and nothing else, so a developer's address can't end up in one.
 */
// Empty until the owner confirms the live address (docs/decisions.md). It must start with https://.
val liveCustomerApi = ""

val localPropertiesFile = rootProject.file("local.properties")
val debugCustomerApi: String = Properties().apply {
    localPropertiesFile.takeIf { it.exists() }?.inputStream()?.use { load(it) }
}.getProperty("carvolf.customerApiBaseUrl", "").trim()
require(debugCustomerApi.isEmpty() || Regex("https://.+|http://(10\\.0\\.2\\.2|localhost)(:\\d+)?/?").matches(debugCustomerApi)) {
    "carvolf.customerApiBaseUrl in local.properties must start with https://, or be http://10.0.2.2 or http://localhost with a port."
}
fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Checked when a release is built, not when the project is opened: debug builds must work without the address.
val checkReleaseCustomerApi = tasks.register("checkReleaseCustomerApi") {
    val address = liveCustomerApi
    doLast {
        if (!address.startsWith("https://")) throw GradleException(
            "No release can be built yet: the live address of the customer API is not set. Once the owner has confirmed it, " +
                "set liveCustomerApi in androidApp/build.gradle.kts. A release never uses sample data.",
        )
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseCustomerApi) }

android {
    namespace = "com.carvolf.carvolfapp.android"
    compileSdk {
        // Compose 1.13 needs API 37.1 to compile against; targetSdk stays separate.
        version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 }
    }

    defaultConfig {
        // Chosen by the owner (docs/decisions.md). Permanent once published; this is the only place it is set.
        applicationId = "com.carvolf.carvolfapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "CUSTOMER_API_BASE_URL", quoted(debugCustomerApi))
        }
        release {
            buildConfigField("String", "CUSTOMER_API_BASE_URL", quoted(liveCustomerApi))
            // Unsigned: no release key exists yet.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
}
