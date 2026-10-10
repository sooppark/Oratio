import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 전례력 엔진 — 순수 Kotlin이며 UI/Compose에 의존하지 않는다.
// jvm() 타깃은 빠른 단위 테스트(./gradlew :core:liturgy:jvmTest)를 위해서만 둔다.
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
            // api: 엔진의 공개 API가 LocalDate를 받고 돌려주므로, 쓰는 쪽(:shared)도 클래스패스에 필요하다.
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// jvmTest 전용 스위치(docs/07, design §8.8–8.9). 새 의존성은 없다.
// - oratio.repoRoot: ReviewDocTest가 docs/07과 테스트 소스를 읽게 한다.
// - -Poratio.updateReviewDoc=true: docs/07의 생성 구간이 낡았을 때 실패하는 대신 다시 쓴다.
// - -Poratio.releaseGate=true: 싣는 한국어 문자열이나 2026/2027 CBCK 기준 자료 중 대조하지 않은 것이 있으면 실패한다.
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
