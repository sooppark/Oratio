package io.github.sooppark.oratio.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.sooppark.oratio.core.designsystem.generated.resources.Res
import io.github.sooppark.oratio.core.designsystem.generated.resources.noto_serif_kr_regular
import io.github.sooppark.oratio.core.designsystem.generated.resources.noto_serif_kr_semibold
import io.github.sooppark.oratio.core.designsystem.generated.resources.pretendard_medium
import io.github.sooppark.oratio.core.designsystem.generated.resources.pretendard_regular
import io.github.sooppark.oratio.core.designsystem.generated.resources.pretendard_semibold
import org.jetbrains.compose.resources.Font

// 번들 글꼴(docs/03 §4-1, §4-5. 출처와 라이선스는 core/designsystem/FONTS.md).
// 굵기마다 Font 항목을 따로 둔다. iOS는 FontFamily.Default의 W500/W300을 무시한다(CMP-8542).

/** 기도문용 세리프: Noto Serif KR Regular + SemiBold (부분 집합, OFL 1.1). */
@Composable
internal fun oratioSerifFontFamily(): FontFamily = FontFamily(
    Font(Res.font.noto_serif_kr_regular, FontWeight.Normal),
    Font(Res.font.noto_serif_kr_semibold, FontWeight.SemiBold),
)

/** UI 글용 산세리프: Pretendard Regular + Medium + SemiBold (수정 없음, OFL 1.1). */
@Composable
internal fun oratioSansFontFamily(): FontFamily = FontFamily(
    Font(Res.font.pretendard_regular, FontWeight.Normal),
    Font(Res.font.pretendard_medium, FontWeight.Medium),
    Font(Res.font.pretendard_semibold, FontWeight.SemiBold),
)

/** 번들 글꼴의 라이선스 텍스트이며, OFL 1.1이 요구하는 대로 앱과 함께 배포한다. */
class FontLicense internal constructor(
    val fontName: String,
    val text: String,
)

/** 번들 글꼴 라이선스 텍스트를 읽는다(오픈소스 라이선스 화면용). */
suspend fun readFontLicenses(): List<FontLicense> = listOf(
    "Noto Serif KR" to "files/licenses/NotoSerifKR-OFL.txt",
    "Pretendard" to "files/licenses/Pretendard-OFL.txt",
).map { (fontName, path) -> FontLicense(fontName, Res.readBytes(path).decodeToString()) }
