package io.github.sooppark.oratio.feature.me

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.tooling.preview.Preview
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import io.github.sooppark.oratio.core.designsystem.component.readIconLicense
import io.github.sooppark.oratio.core.designsystem.readFontLicenses
import kotlin.coroutines.cancellation.CancellationException

/** Reads the licence texts bundled with the app and shows them in [LicensesScreen]. */
@Composable
internal fun LicensesRoute(onBack: () -> Unit) {
    val licenses by produceState<LicensesLoad>(LicensesLoad.Loading) { value = loadLicenses() }
    LicensesScreen(licenses, onBack)
}

/** Licence texts of the fonts and icons bundled with the app (OFL 1.1 and Apache-2.0 ask for them). */
@Composable
internal fun LicensesScreen(licenses: LicensesLoad, onBack: () -> Unit) {
    val theme = OratioTheme
    OratioScrollingScreen(title = "오픈소스 라이선스", onBack = onBack, verticalSpacing = theme.spacing.lg) {
        OratioText("앱에 함께 담긴 글꼴과 아이콘의 라이선스 원문입니다.", theme.typography.bodyMedium, color = theme.colors.inkMuted)
        when (val load = licenses) {
            LicensesLoad.Loading -> Unit
            LicensesLoad.Failed -> OratioText("라이선스 원문을 불러오지 못했어요.", theme.typography.bodyMedium)
            is LicensesLoad.Loaded -> load.licenses.forEach { license ->
                OratioSectionHeader(license.name, supporting = license.kind)
                OratioText(license.text, theme.typography.caption)
            }
        }
    }
}

internal class LicenseText(val name: String, val kind: String, val text: String)

internal sealed interface LicensesLoad {
    data object Loading : LicensesLoad
    data object Failed : LicensesLoad
    class Loaded(val licenses: List<LicenseText>) : LicensesLoad
}

private suspend fun loadLicenses(): LicensesLoad = try {
    val fonts = readFontLicenses().map { LicenseText(it.fontName, "SIL Open Font License 1.1", it.text) }
    LicensesLoad.Loaded(fonts + LicenseText("Material Symbols", "Apache License 2.0", readIconLicense()))
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    LicensesLoad.Failed
}

private val PreviewLicenses = LicensesLoad.Loaded(
    listOf(
        LicenseText("예시 글꼴", "SIL Open Font License 1.1", "직접 쓴 자리표시 라이선스 문장이에요. 실제 원문이 아니에요."),
        LicenseText("예시 아이콘", "Apache License 2.0", "직접 쓴 자리표시 라이선스 문장이에요. 실제 원문이 아니에요."),
    ),
)

@Preview
@Composable
private fun LicensesScreenPreview() = OratioPreview { LicensesScreen(PreviewLicenses, onBack = {}) }

@Preview
@Composable
private fun LicensesScreenFailedPreview() = OratioPreview { LicensesScreen(LicensesLoad.Failed, onBack = {}) }

@Preview
@Composable
private fun LicensesScreenDarkPreview() = OratioPreview(darkTheme = true) { LicensesScreen(PreviewLicenses, onBack = {}) }
