plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.solid.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.solid.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":common"))
    // SIMPLE module: one sub-module per principle
    implementation(project(":simple:srp"))
    implementation(project(":simple:ocp"))
    implementation(project(":simple:lsp"))
    implementation(project(":simple:isp"))
    implementation(project(":simple:dip"))
    // ADVANCED module: one sub-module per principle
    implementation(project(":advanced:srp"))
    implementation(project(":advanced:ocp"))
    implementation(project(":advanced:lsp"))
    implementation(project(":advanced:isp"))
    implementation(project(":advanced:dip"))

    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.2")
}
