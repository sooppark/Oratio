import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// App root: App(graph) composable for both platforms + the iOS framework ("Shared") consumed by iosApp.
// app/: hand-written AppGraph, theme resolution, system bars; platform/: official app/web links;
// ThemeAccent.kt: LiturgicalColor -> OratioAccent. Later: shell, navigation, feature screens.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        namespace = "io.github.sooppark.oratio.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        // Lets Compose resources of this module and its dependencies (e.g. designsystem fonts) be packaged.
        androidResources {
            enable = true
        }
        // Runs commonTest on the JVM: ./gradlew :shared:testAndroidHostTest
        withHostTest {}
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "io.github.sooppark.oratio.shared")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:designsystem"))
            implementation(project(":core:liturgy"))
            implementation(project(":core:data"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            // collectAsStateWithLifecycle, LifecycleResumeEffect (iOS: didBecomeActive -> ON_RESUME).
            implementation(libs.lifecycle.runtime.compose)
        }
        androidMain.dependencies {
            // LocalActivity + enableEdgeToEdge for SystemBarsEffect.
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
