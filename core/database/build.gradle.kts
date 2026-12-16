plugins { alias(libs.plugins.android.library) }
android {
    namespace = "com.akitech.akismartnotes.core.database"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies { implementation(libs.androidx.room.runtime) }
