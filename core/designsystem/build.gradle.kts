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
            jvmTarget = JvmTarget.fromTarget(libs.versions.java.get())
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
            // api: the public API exposes Compose types (Color, TextStyle, Shape, Dp, @Composable).
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            // implementation: the generated Res class stays internal to this module.
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        // Component semantics tests (runComposeUiTest) run on the iOS simulator:
        // ./gradlew :core:designsystem:iosSimulatorArm64Test. Not in commonTest — the Android host
        // test (withHostTest) cannot run Compose UI tests; Android would need a device test.
        iosTest.dependencies {
            implementation(libs.compose.ui.test)
        }
    }
}

compose.resources {
    // Res class lives at io.github.sooppark.oratio.core.designsystem.generated.resources.Res (internal to this module).
    packageOfResClass = "io.github.sooppark.oratio.core.designsystem.generated.resources"
}
