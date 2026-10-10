import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 디자인 시스템 — 토큰, OratioTheme, 번들 글꼴(composeResources). foundation 위에 만들며 Material/Material3는 쓰지 않는다.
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
        // Android에서 Compose 리소스(글꼴, 문자열)를 쓰려면 AGP KMP 라이브러리 플러그인이 필요하다.
        androidResources {
            enable = true
        }
        // commonTest를 JVM에서 실행한다: ./gradlew :core:designsystem:testAndroidHostTest
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // api: 공개 API가 Compose 타입(Color, TextStyle, Shape, Dp, @Composable)을 드러낸다.
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            // implementation: 생성된 Res 클래스는 이 모듈 안에서만 쓴다.
            implementation(libs.compose.components.resources)
            // api: OratioPreview가 공개이고, shared의 화면도 미리보기에 @Preview를 붙인다.
            api(libs.compose.ui.tooling.preview)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        // 컴포넌트 시맨틱스 테스트(runComposeUiTest)는 iOS 시뮬레이터에서 돈다:
        // ./gradlew :core:designsystem:iosSimulatorArm64Test. commonTest에 두지 않는다. Android 호스트
        // 테스트(withHostTest)는 Compose UI 테스트를 돌릴 수 없고, Android에서는 기기 테스트가 필요하다.
        iosTest.dependencies {
            implementation(libs.compose.ui.test)
        }
    }
}

dependencies {
    // Android Studio에서 @Preview를 그린다(Android 대상). 소비자의 classpath에는 없으므로 앱에 들어가지 않는다.
    androidRuntimeClasspath(libs.compose.ui.tooling)
}

compose.resources {
    // Res 클래스는 io.github.sooppark.oratio.core.designsystem.generated.resources.Res에 있다(이 모듈 안에서만 쓴다).
    packageOfResClass = "io.github.sooppark.oratio.core.designsystem.generated.resources"
}
