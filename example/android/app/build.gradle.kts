plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.shipnative.inventory.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.shipnative.inventory"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        // Empty: debug builds serve the bundled fixture until there is a backend.
        val apiBaseUrl = providers.gradleProperty("inventoryApiBaseUrl").getOrElse("")
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    sourceSets.getByName("debug").assets.directories.add("../../fixtures")

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
}
