// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

plugins {
    alias(libs.plugins.pvot.android.application)
    alias(libs.plugins.pvot.android.compose)
    alias(libs.plugins.pvot.hilt)
    alias(libs.plugins.dependency.guard)
}

dependencyGuard { configuration("releaseRuntimeClasspath") { tree = true } }

// The baselines record PvotLib from Maven; a source build through pvotLibDir resolves differently.
val pvotLibFromSource = providers.gradleProperty("pvotLibDir").isPresent

tasks
    .matching { it.name.startsWith("dependencyGuard") || it.name.startsWith("dependencyTreeDiff") }
    .configureEach { enabled = !pvotLibFromSource }

android {
    namespace = "org.prauga.files"

    defaultConfig {
        applicationId = "org.prauga.files"
        versionCode = rootProject.extra["versionCode"] as Int
        versionName = rootProject.extra["versionName"] as String
    }

    buildTypes {
        debug { applicationIdSuffix = ".dev" }
        release { optimization { enable = true } }
    }
}

dependencies {
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.ui.compose)
    implementation(project(":core:data"))
    implementation(libs.pvot.design.system)
    implementation(libs.pvot.core.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.kotlinx.coroutines.test)
}
