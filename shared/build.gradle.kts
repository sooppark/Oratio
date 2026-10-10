import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 앱 루트: 두 플랫폼 공용 App(graph) 컴포저블과 iosApp이 쓰는 iOS 프레임워크("Shared").
// app/: 직접 짠 AppGraph, 테마 결정, 시스템 바, 4개 탭 셸과 내비게이션;
// feature/: 화면; platform/: 공식 앱·웹 링크; ThemeAccent.kt: LiturgicalColor -> OratioAccent.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    // @Serializable 내비게이션 키(Navigation 3은 kotlinx-serialization으로 백 스택을 저장한다).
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
        // 이 모듈과 의존 모듈의 Compose 리소스(예: designsystem 글꼴)를 패키징할 수 있게 한다.
        androidResources {
            enable = true
        }
        // JVM에서 commonTest를 실행한다: ./gradlew :shared:testAndroidHostTest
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
            // 4개 탭 셸: Navigation 3 백 스택, 백 스택 엔트리에 범위가 묶인 ViewModel.
            implementation(libs.navigation3.ui)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.viewmodel.navigation3)
            implementation(libs.kotlinx.serialization.core)
            // 묵주기도 순서 내용 JSON(docs/04 §6-1): 이름, id, 반복 횟수. 처음 쓸 때 파싱한다.
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            // SystemBarsEffect용 LocalActivity + enableEdgeToEdge.
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

dependencies {
    // 화면의 @Preview를 Android Studio에서 그린다(Android 타깃). 앱에는 패키징되지 않는다.
    androidRuntimeClasspath(libs.compose.ui.tooling)
}

compose.resources {
    // Res 클래스는 이 모듈 안에서만 쓴다. 지금은 로컬 기도문 파일(`files/prayers.local.json`, git 무시)을
    // 읽는 데만 쓰며, 파일이 없어도 앱은 동작한다(docs/04 §6-1).
    packageOfResClass = "io.github.sooppark.oratio.shared.generated.resources"
}
