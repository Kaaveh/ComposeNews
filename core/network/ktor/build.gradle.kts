plugins {
    alias(libs.plugins.composenews.kmp.library)
}

kotlin {
    android {
        namespace = "ir.composenews.network"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.client.core)
        }
    }
}
