import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// App root: App(graph) composable for both platforms + the iOS framework ("Shared") consumed by iosApp.
// app/: hand-written AppGraph, theme resolution, system bars, 4-tab shell and navigation;
// feature/: screens; platform/: official app/web links; ThemeAccent.kt: LiturgicalColor -> OratioAccent.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    // @Serializable navigation keys (Navigation 3 saves back stacks through kotlinx-serialization).
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "io.github.sooppark.oratio.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.fromTarget(libs.versions.java.get())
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
            // 4-tab shell: Navigation 3 back stacks, ViewModels scoped to back-stack entries.
            implementation(libs.navigation3.ui)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.viewmodel.navigation3)
            implementation(libs.kotlinx.serialization.core)
            // Rosary order content JSON (docs/04 §6-1): names, ids and repeat counts, parsed at first use.
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            // LocalActivity + enableEdgeToEdge for SystemBarsEffect.
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

dependencies {
    // Renders the screens' @Preview in Android Studio (Android target). Not packaged into the app.
    androidRuntimeClasspath(libs.compose.ui.tooling)
}
