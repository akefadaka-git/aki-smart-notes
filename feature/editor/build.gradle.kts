plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}
android {
    namespace = "com.akitech.akismartnotes.feature.editor"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    defaultConfig { minSdk = 26 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
    implementation(platform(libs.androidx.compose.bom))
    // TextKit 1.0.0-rc01 brings Ktor 3.2.0 transitively; 3.2.1 fixes Android D8/Dex compatibility.
    implementation(platform("io.ktor:ktor-bom:3.2.1"))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.textkit)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20250517")
}
