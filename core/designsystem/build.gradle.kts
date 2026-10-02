import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Design system — tokens, OratioTheme, bundled fonts (composeResources). Built on foundation; no Material/Material3.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        namespace = "io.github.sooppark.oratio.core.designsystem"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        // Required by the AGP KMP library plugin for Compose resources (fonts, strings) on Android.
        androidResources {
            enable = true
        }
        // Runs commonTest on the JVM: ./gradlew :core:designsystem:testAndroidHostTest
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

compose.resources {
    // Res class lives at io.github.sooppark.oratio.core.designsystem.generated.resources.Res (internal to this module).
    packageOfResClass = "io.github.sooppark.oratio.core.designsystem.generated.resources"
}
