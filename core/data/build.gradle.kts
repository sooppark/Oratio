import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 로컬 데이터: 설정(DataStore Preferences), 기도 기록(Room 3 + 번들 SQLite), 시계·기도일 규칙(PrayerDay, TodayProvider).
// Compose, designsystem, liturgy에 의존하지 않는다.
// Room·DataStore 타입은 인터페이스 뒤에 internal로 둔다(docs/04 §2, §6).
// jvm() 대상은 빠른 테스트를 위해 둔다. 번들 SQLite 네이티브 라이브러리는 JVM에서는 로드되지만
// Android 호스트 테스트에서는 로드되지 않으므로, 이 모듈은 jvmTest와 iosSimulatorArm64Test로 테스트한다.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
}

kotlin {
    compilerOptions {
        // Room이 대상마다 `actual object OratioDatabaseConstructor`를 생성한다.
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
            // api: 공개 API가 LocalDate, LocalTime, TimeZone, Flow를 받고 돌려준다.
            api(libs.kotlinx.datetime)
            api(libs.kotlinx.coroutines.core)

            implementation(libs.room3.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.datastore.preferences.core)
            implementation(libs.datastore.core)
            // DataStore 1.2.1은 protobuf 1.7.3(iOS에서는 json 1.7.3도)을 끌어온다. serialization-core 버전에 고정하고,
            // BOM이 모든 대상에서 kotlinx-serialization 모듈을 같은 버전으로 맞춘다(docs/04 §4).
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
    // KSP는 대상별로 건다(KMP에서는 포괄 `ksp(...)` 구성이 deprecated다).
    add("kspAndroid", libs.room3.compiler)
    add("kspJvm", libs.room3.compiler)
    add("kspIosArm64", libs.room3.compiler)
    add("kspIosSimulatorArm64", libs.room3.compiler)
}

room3 {
    // 내보낸 스키마는 커밋한다. 마이그레이션의 기준선이다.
    schemaDirectory("$projectDir/schemas")
}
