plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlinx.serialization) apply false
}

allprojects {
    configurations.all {
        resolutionStrategy {
            force(
                "io.ktor:ktor-client-core:3.4.3",
                "io.ktor:ktor-client-cio:3.4.3",
                "io.ktor:ktor-client-content-negotiation:3.4.3",
                "io.ktor:ktor-serialization-kotlinx-json:3.4.3"
            )
        }
    }
}
