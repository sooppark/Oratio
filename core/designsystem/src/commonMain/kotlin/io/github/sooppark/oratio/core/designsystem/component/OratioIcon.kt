package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.generated.resources.Res
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_arrow_back
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_check
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_folded_hands
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_groups
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_open_in_new
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_person
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_today
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Icons bundled with the design system: Material Symbols Outlined 24 (Apache-2.0), converted to
 * Compose XML vectors. Sources, licence and conversion are in `core/designsystem/ICONS.md`.
 */
enum class OratioIcon {
    /** Tab 오늘 (Material Symbols `today`). */
    Today,

    /** Tab 기도 (`folded_hands`). */
    Pray,

    /** Tab 함께 (`groups`). */
    Together,

    /** Tab 나 (`person`). */
    Me,

    /** Check mark of checklist items and selected chips (`check`). */
    Check,

    /** Opens an external app or web page (`open_in_new`, mirrored in RTL). */
    OpenExternal,

    /** Back navigation (`arrow_back`, mirrored in RTL). */
    Back,
}

internal val OratioIcon.drawable: DrawableResource
    get() = when (this) {
        OratioIcon.Today -> Res.drawable.icon_today
        OratioIcon.Pray -> Res.drawable.icon_folded_hands
        OratioIcon.Together -> Res.drawable.icon_groups
        OratioIcon.Me -> Res.drawable.icon_person
        OratioIcon.Check -> Res.drawable.icon_check
        OratioIcon.OpenExternal -> Res.drawable.icon_open_in_new
        OratioIcon.Back -> Res.drawable.icon_arrow_back
    }

/**
 * Reads the Apache License 2.0 text of the bundled Material Symbols icons (shipped with the app,
 * see `ICONS.md`), for an open-source licences screen.
 */
suspend fun readIconLicense(): String = Res.readBytes(ICON_LICENSE_PATH).decodeToString()

private const val ICON_LICENSE_PATH = "files/licenses/MaterialSymbols-Apache-2.0.txt"

/**
 * Draws [icon] as a [size] square tinted with [tint] (ink when unspecified).
 *
 * @param contentDescription what a screen reader says; pass `null` when the icon is decorative or
 *   sits next to a text label that already says the same — then it gets no semantics node at all.
 */
@Composable
fun OratioIconImage(
    icon: OratioIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = 24.dp,
) {
    val color = if (tint.isSpecified) tint else OratioTheme.colors.ink
    Image(
        painter = painterResource(icon.drawable),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color),
    )
}

@Preview
@Composable
private fun OratioIconPreview() = OratioPreview {
    FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioIcon.entries.forEach { OratioIconImage(it, contentDescription = null) }
    }
}

@Preview
@Composable
private fun OratioIconDarkPreview() = OratioPreview(darkTheme = true) {
    OratioIconImage(OratioIcon.Check, contentDescription = null, Modifier.padding(16.dp), tint = OratioTheme.colors.accent, size = 48.dp)
}
