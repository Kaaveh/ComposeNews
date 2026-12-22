plugins {
    alias(libs.plugins.composenews.android.library.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "ir.composenews.marketlist.ui"
}

configurations.all {
    resolutionStrategy {
        force("androidx.test:runner:1.4.0")
    }
}

dependencies {
    // Koin
    implementation(libs.koin.core)
    implementation(libs.koin.compose)
    implementation(libs.compose.activity)
    implementation(libs.koin.compose.viewmodel)

    // Feature dependencies
    androidTestImplementation(libs.runner)
    testImplementation(projects.core.testing)
    api(projects.feature.marketlist.presentation)
    api(projects.library.designsystem)

    projects.apply {
        implementation(core.ui)
        implementation(core.uimarket)
        implementation(core.extensions)
    }
    libs.apply {
        testImplementation(robolectric)
        testImplementation(compose.ui.test.junit4)
        testImplementation(roborazzi)
        testImplementation(roborazzi.compose)
        testImplementation(roborazzi.junit.rule)
    }
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(platform(libs.compose.bom))
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

// CI runs `./gradlew test`; verify committed goldens unless a record run overrides this.
tasks.withType<Test>().configureEach {
    systemProperty(
        "roborazzi.test.verify",
        providers.gradleProperty("roborazzi.test.verify").orElse("true").get(),
    )
}
