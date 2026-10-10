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
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_settings
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_today
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 디자인 시스템에 번들된 아이콘: Material Symbols Outlined 24(Apache-2.0)를
 * Compose XML 벡터로 바꾼 것이다. 출처, 라이선스, 변환 방법은 `core/designsystem/ICONS.md`에 있다.
 */
enum class OratioIcon {
    /** 오늘 탭(Material Symbols `today`). */
    Today,

    /** Tab 기도 (`folded_hands`). */
    Pray,

    /** Tab 함께 (`groups`). */
    Together,

    /** Tab 나 (`person`). */
    Me,

    /** 체크리스트 항목과 선택된 칩의 체크 표시(`check`). */
    Check,

    /** 외부 앱이나 웹 페이지를 연다(`open_in_new`, RTL에서는 좌우 반전). */
    OpenExternal,

    /** 뒤로 가기(`arrow_back`, RTL에서는 좌우 반전). */
    Back,

    /** 설정 화면 열기(`settings`). */
    Settings,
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
        OratioIcon.Settings -> Res.drawable.icon_settings
    }

/**
 * 번들된 Material Symbols 아이콘의 Apache License 2.0 텍스트를 읽는다(앱과 함께 배포되며
 * `ICONS.md` 참고). 오픈소스 라이선스 화면용이다.
 */
suspend fun readIconLicense(): String = Res.readBytes(ICON_LICENSE_PATH).decodeToString()

private const val ICON_LICENSE_PATH = "files/licenses/MaterialSymbols-Apache-2.0.txt"

/**
 * [icon]을 한 변이 [size]인 정사각형으로 [tint] 색(지정하지 않으면 ink)으로 칠해 그린다.
 *
 * @param contentDescription 스크린 리더가 읽는 말. 아이콘이 장식이거나 같은 말을 하는 글 라벨 옆에
 *   있으면 `null`을 넘긴다. 그러면 시맨틱스 노드가 전혀 생기지 않는다.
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
