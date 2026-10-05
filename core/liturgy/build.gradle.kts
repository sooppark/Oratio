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
            jvmTarget = JvmTarget.fromTarget(libs.versions.java.get())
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

// jvmTest-only switches (docs/07, design §8.8–8.9). No new dependencies.
// - oratio.repoRoot: lets ReviewDocTest read docs/07 and the test sources.
// - -Poratio.updateReviewDoc=true: rewrite the generated section of docs/07 instead of failing when it is stale.
// - -Poratio.releaseGate=true: fail while any shipped Korean string or 2026/2027 CBCK fixture is not compared.
tasks.named<Test>("jvmTest") {
    val repoRoot = rootProject.layout.projectDirectory
    val updateReviewDoc = providers.gradleProperty("oratio.updateReviewDoc").orElse("false").get()
    systemProperty("oratio.repoRoot", repoRoot.asFile.absolutePath)
    systemProperty("oratio.releaseGate", providers.gradleProperty("oratio.releaseGate").orElse("false").get())
    systemProperty("oratio.updateReviewDoc", updateReviewDoc)
    inputs.file(repoRoot.file("docs/07-liturgical-calendar-review.md")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(layout.projectDirectory.dir("src/commonTest/kotlin")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(layout.projectDirectory.dir("src/commonMain/kotlin")).withPathSensitivity(PathSensitivity.RELATIVE)
    if (updateReviewDoc == "true") {
        outputs.upToDateWhen { false }
        outputs.cacheIf { false }
    }
}
