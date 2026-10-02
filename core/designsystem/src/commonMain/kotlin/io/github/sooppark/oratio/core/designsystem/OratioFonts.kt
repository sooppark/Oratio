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

// Bundled fonts (docs/03 §4-1, §4-5; sources and licences in core/designsystem/FONTS.md).
// One Font entry per weight — iOS ignores W500/W300 of FontFamily.Default (CMP-8542).

/** Serif for prayer text: Noto Serif KR Regular + SemiBold (subset, OFL 1.1). */
@Composable
internal fun oratioSerifFontFamily(): FontFamily = FontFamily(
    Font(Res.font.noto_serif_kr_regular, FontWeight.Normal),
    Font(Res.font.noto_serif_kr_semibold, FontWeight.SemiBold),
)

/** Sans for UI text: Pretendard Regular + Medium + SemiBold (unmodified, OFL 1.1). */
@Composable
internal fun oratioSansFontFamily(): FontFamily = FontFamily(
    Font(Res.font.pretendard_regular, FontWeight.Normal),
    Font(Res.font.pretendard_medium, FontWeight.Medium),
    Font(Res.font.pretendard_semibold, FontWeight.SemiBold),
)

/** Licence text of a bundled font, shipped with the app as OFL 1.1 requires. */
class FontLicense internal constructor(
    val fontName: String,
    val text: String,
)

/** Reads the bundled font licence texts (for an open-source licences screen). */
suspend fun readFontLicenses(): List<FontLicense> = listOf(
    "Noto Serif KR" to "files/licenses/NotoSerifKR-OFL.txt",
    "Pretendard" to "files/licenses/Pretendard-OFL.txt",
).map { (fontName, path) -> FontLicense(fontName, Res.readBytes(path).decodeToString()) }
