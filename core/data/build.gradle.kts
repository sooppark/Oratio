import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Local data — settings (DataStore Preferences), prayer records (Room 3 + bundled SQLite) and the
// clock/prayer-day logic (PrayerDay, TodayProvider). No Compose, no designsystem, no liturgy.
// Room/DataStore types stay internal behind interfaces (docs/04 §2, §6).
// The jvm() target exists for fast tests: the bundled SQLite native library loads on the JVM but
// not in an Android host test, so this module tests on jvmTest + iosSimulatorArm64Test.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
}

kotlin {
    compilerOptions {
        // Room generates `actual object OratioDatabaseConstructor` for each target.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.fromTarget(libs.versions.java.get())
        }
    }

    android {
        namespace = "io.github.sooppark.oratio.core.data"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.fromTarget(libs.versions.java.get())
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // api: the public API takes/returns LocalDate, LocalTime, TimeZone and Flow.
            api(libs.kotlinx.datetime)
            api(libs.kotlinx.coroutines.core)

            implementation(libs.room3.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.datastore.preferences.core)
            implementation(libs.datastore.core)
            // DataStore 1.2.1 pulls protobuf 1.7.3 (and json 1.7.3 on iOS): pinned to the serialization-core
            // version, and the BOM aligns every kotlinx-serialization module on every target (docs/04 §4).
            implementation(libs.kotlinx.serialization.protobuf)
            implementation(
                project.dependencies.platform(
                    "org.jetbrains.kotlinx:kotlinx-serialization-bom:${libs.versions.kotlinx.serialization.get()}",
                ),
            )
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

dependencies {
    // KSP per target (the catch-all `ksp(...)` configuration is deprecated in KMP).
    add("kspAndroid", libs.room3.compiler)
    add("kspJvm", libs.room3.compiler)
    add("kspIosArm64", libs.room3.compiler)
    add("kspIosSimulatorArm64", libs.room3.compiler)
}

room3 {
    // Exported schemas are committed: they are the migration baseline.
    schemaDirectory("$projectDir/schemas")
}
