package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/** [PrayerText] 블록의 종류(docs/03 §6-2). 종류마다 기도문 스타일이 정해져 있다(§4-2). */
enum class PrayerTextBlockType {
    /** 기도 제목 — prayerDisplay, 제목 의미. */
    Title,

    /** 지시문("다 함께" 등) — rubric. */
    Rubric,

    /** 선창 — prayerBody. */
    Versicle,

    /** 응답(계응) — prayerResponse. 굵기로 구별하고 스크린 리더에는 "응답"을 알린다. */
    Response,

    /** 본문 — prayerBody. */
    Body,
}

/** [PrayerText]가 그리는 한 덩어리. 도메인 타입을 모르는 표시용 값이다. */
@Immutable
data class PrayerTextBlock(val type: PrayerTextBlockType, val text: String)

/**
 * 기도문을 블록 종류별 스타일로 보여 준다(docs/03 §6-2).
 *
 * - 글자 크기와 줄 높이는 테마의 기도문 배율(`prayerScale`)을 따른다. 스타일이 이미 배율을 품고 있어
 *   모든 기도문 화면에 같은 규칙이 적용된다(§4-3). 고정 높이가 없어 최대 배율에서도 내용에 맞춰 늘어난다.
 * - 응답 블록은 prayerResponse(굵게)로 그리고, 스크린 리더가 [responseLabel]을 상태로 함께 읽는다.
 *   색에만 의존하지 않는다.
 * - 복사·공유·텍스트 선택은 없다. 허락 범위가 정해지기 전이라 이 컴포넌트는 그 기능을 갖지 않는다.
 * - 스크린 리더가 한꺼번에 많이 읽지 않도록 `LazyColumn`이 아니라 `Column`이다(CMP-10735).
 * - 한국어는 [OratioText]로 그려서 어절 단위로 줄이 바뀐다.
 *
 * @param responseLabel 응답 블록에 붙는 스크린 리더용 상태 글.
 */
@Composable
fun PrayerText(
    blocks: List<PrayerTextBlock>,
    modifier: Modifier = Modifier,
    responseLabel: String = "응답",
) {
    val theme = OratioTheme
    val typography = theme.typography
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.md)) {
        blocks.forEach { block ->
            when (block.type) {
                PrayerTextBlockType.Title ->
                    OratioText(block.text, typography.prayerDisplay, Modifier.semantics { heading() })
                PrayerTextBlockType.Rubric -> OratioText(block.text, typography.rubric)
                PrayerTextBlockType.Versicle -> OratioText(block.text, typography.prayerBody)
                PrayerTextBlockType.Response ->
                    OratioText(block.text, typography.prayerResponse, Modifier.semantics { stateDescription = responseLabel })
                PrayerTextBlockType.Body -> OratioText(block.text, typography.prayerBody)
            }
        }
    }
}

private val PreviewBlocks = listOf(
    PrayerTextBlock(PrayerTextBlockType.Title, "자리표시 기도"),
    PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문입니다."),
    PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창 문장입니다."),
    PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답 문장입니다."),
    PrayerTextBlock(PrayerTextBlockType.Body, "이 문장은 레이아웃을 확인하려고 직접 쓴 자리표시 본문입니다. 줄이 바뀌는 모습을 보려고 조금 길게 이어 놓았어요."),
)

@Preview
@Composable
private fun PrayerTextPreview() = OratioPreview {
    PrayerText(PreviewBlocks, Modifier.padding(20.dp))
}

@Preview
@Composable
private fun PrayerTextDarkPreview() = OratioPreview(darkTheme = true) {
    PrayerText(PreviewBlocks, Modifier.padding(20.dp))
}

@Preview(fontScale = 2f)
@Composable
private fun PrayerTextLargePreview() = OratioPreview {
    PrayerText(PreviewBlocks, Modifier.padding(20.dp))
}
