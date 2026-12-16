plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
}

tasks.register("projectInfo") {
    group = "help"
    description = "Prints the AKI SMART NOTES project baseline."
    doLast {
        println("AKI SMART NOTES")
        println("A1 specification: v1.0 (frozen)")
        println("Android foundation: A2")
    }
}
