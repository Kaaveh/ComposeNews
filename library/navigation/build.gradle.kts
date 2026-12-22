plugins {
    alias(libs.plugins.composenews.android.library.compose)
    alias(libs.plugins.kotlinx.serialization)
}

android {
    namespace = "ir.composenews.navigation"
}

dependencies {
    libs.apply {
        api(navigation3.runtime)
        api(navigation3.ui)
        implementation(kotlinx.serialization.json)
    }
}
