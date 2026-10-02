import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Liturgical calendar engine — pure Kotlin, no UI/Compose dependency.
// The jvm() target exists only for fast unit tests (./gradlew :core:liturgy:jvmTest).
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

kotlin {
    jvm()

    android {
        namespace = "io.github.sooppark.oratio.core.liturgy"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // api: the engine's public API takes/returns LocalDate, so consumers (:shared) need it on their classpath.
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
