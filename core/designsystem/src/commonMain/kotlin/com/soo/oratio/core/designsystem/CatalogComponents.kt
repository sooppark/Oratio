package com.soo.oratio.core.designsystem

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.component.EmptyState
import com.soo.oratio.core.designsystem.component.LiturgicalDayEmphasis
import com.soo.oratio.core.designsystem.component.LiturgicalDayHeader
import com.soo.oratio.core.designsystem.component.OratioBadge
import com.soo.oratio.core.designsystem.component.OratioBadgeTone
import com.soo.oratio.core.designsystem.component.OratioBottomBar
import com.soo.oratio.core.designsystem.component.OratioBottomBarItem
import com.soo.oratio.core.designsystem.component.OratioButton
import com.soo.oratio.core.designsystem.component.OratioButtonVariant
import com.soo.oratio.core.designsystem.component.OratioCard
import com.soo.oratio.core.designsystem.component.OratioChip
import com.soo.oratio.core.designsystem.component.OratioDock
import com.soo.oratio.core.designsystem.component.OratioIcon
import com.soo.oratio.core.designsystem.component.OratioIconImage
import com.soo.oratio.core.designsystem.component.OratioQuoteCard
import com.soo.oratio.core.designsystem.component.OratioSectionHeader
import com.soo.oratio.core.designsystem.component.OratioTimeStepper
import com.soo.oratio.core.designsystem.component.OratioToggle
import com.soo.oratio.core.designsystem.component.OratioTopBar
import com.soo.oratio.core.designsystem.component.OratioTopBarAction
import com.soo.oratio.core.designsystem.component.PrayerListItem
import com.soo.oratio.core.designsystem.component.PrayerText
import com.soo.oratio.core.designsystem.component.PrayerTextBlock
import com.soo.oratio.core.designsystem.component.PrayerTextBlockType
import com.soo.oratio.core.designsystem.component.TodayChecklistItem
import com.soo.oratio.core.designsystem.component.liturgicalDayHeaderSpokenLabel

// DesignCatalog의 컴포넌트 섹션: 제품 컴포넌트 전부(docs/03 §6)를 현재 테마로 보여 주며
// 상태도 실제로 바뀐다. 요일 이름은 샘플 데이터이고, 나머지 문자열은 모두 직접 쓴 자리표시자다.

private class HeaderSample(
    val name: String,
    val seasonLabel: String,
    val colorLabel: String,
    val colorAccent: OratioAccent,
    val dayLabel: String?,
    val celebration: String? = null,
    val rankLabel: String? = null,
    val devotionNote: String? = null,
    val emphasis: LiturgicalDayEmphasis = LiturgicalDayEmphasis.Ordinary,
)

private val HeaderSamples = listOf(
    HeaderSample(
        name = "평일 (Ordinary)",
        seasonLabel = "연중 시기",
        colorLabel = "녹색",
        colorAccent = OratioAccent.Green,
        dayLabel = "연중 제26주간 토요일",
        devotionNote = "10월은 묵주 기도 성월입니다.",
    ),
    HeaderSample(
        name = "기념일 (Celebration) — 견본은 그날의 색, 테마는 시기 색",
        seasonLabel = "연중 시기",
        colorLabel = "백색",
        colorAccent = OratioAccent.Gold,
        dayLabel = "연중 제27주간 수요일",
        celebration = "로사리오의 성모",
        rankLabel = "기념일",
        emphasis = LiturgicalDayEmphasis.Celebration,
    ),
    HeaderSample(
        name = "대축일 (Solemnity)",
        seasonLabel = "연중 시기",
        colorLabel = "홍색",
        colorAccent = OratioAccent.Red,
        dayLabel = "연중 제25주일",
        celebration = "성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들",
        rankLabel = "대축일",
        emphasis = LiturgicalDayEmphasis.Solemnity,
    ),
)

private val TabSamples = listOf(
    OratioBottomBarItem("오늘", OratioIcon.Today),
    OratioBottomBarItem("기도", OratioIcon.Pray),
    OratioBottomBarItem("함께", OratioIcon.Together),
    OratioBottomBarItem("나", OratioIcon.Me),
)

private val NoInsets = WindowInsets(0.dp)

@Composable
internal fun ComponentShowcase() {
    SectionTitle("컴포넌트")
    Caption("제품 화면이 쓰는 컴포넌트를 현재 테마로 보여 준다. 체크·토글·칩·탭·버튼은 실제로 동작한다.")
    NovenaShowcase()
    TopBarSample()
    PrayerSample()
    HeaderSamples.forEach { HeaderSampleView(it) }
    ChecklistSample()
    ButtonSample()
    ToggleSample()
    TimeStepperSample()
    ChipSample()
    CardSample()
    QuoteCardSample()
    BadgeSample()
    DockSample()
    EmptyStateSample()
    BottomBarSample()
    IconSample()
    BeadCounterSample()
    ScreenPartsShowcase()
}

/** [content] 위에 붙는 컴포넌트 이름 캡션이며, 필요하면 선 테두리로 감싼다. */
@Composable
internal fun Specimen(name: String, framed: Boolean = false, content: @Composable () -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth().padding(top = theme.spacing.xs), verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
        Caption(name)
        if (framed) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(OratioElevation.CardBorder, theme.colors.line, theme.shapes.medium)
                    .clip(theme.shapes.medium),
            ) { content() }
        } else {
            content()
        }
    }
}

@Composable
private fun TopBarSample() {
    var backCount by rememberSaveable { mutableStateOf(0) }
    Specimen("OratioTopBar · OratioTopBarAction — 누른 횟수 $backCount", framed = true) {
        OratioTopBar(title = "기도 기록", onBack = { backCount++ }, showDivider = true, windowInsets = NoInsets) {
            OratioTopBarAction(OratioIcon.Settings, "설정", onClick = { backCount++ })
        }
    }
}

@Composable
private fun HeaderSampleView(sample: HeaderSample) {
    val spoken = liturgicalDayHeaderSpokenLabel(sample.seasonLabel, sample.colorLabel, sample.dayLabel, sample.celebration, sample.rankLabel)
    Specimen("LiturgicalDayHeader · ${sample.name}") {
        LiturgicalDayHeader(
            seasonLabel = sample.seasonLabel,
            colorLabel = sample.colorLabel,
            colorAccent = sample.colorAccent,
            dayLabel = sample.dayLabel,
            celebration = sample.celebration,
            rankLabel = sample.rankLabel,
            devotionNote = sample.devotionNote,
            emphasis = sample.emphasis,
        )
        Caption("낭독: $spoken")
    }
}

@Composable
private fun PrayerSample() {
    var opened by rememberSaveable { mutableStateOf(0) }
    Specimen("PrayerListItem — 누른 횟수 $opened") {
        PrayerListItem("자리표시 기도", onClick = { opened++ })
        PrayerListItem("부제가 있는 자리표시 기도", onClick = { opened++ }, subtitle = "본문은 준비 중이에요")
    }
    Specimen("PrayerText — 기도문 배율을 따른다") {
        PrayerText(
            listOf(
                PrayerTextBlock(PrayerTextBlockType.Title, "자리표시 기도"),
                PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문입니다."),
                PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창 문장입니다."),
                PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답 문장입니다."),
                PrayerTextBlock(PrayerTextBlockType.Leader, "자리표시 주송 문장입니다."),
                PrayerTextBlock(PrayerTextBlockType.Together, "아멘."),
                PrayerTextBlock(PrayerTextBlockType.Body, "이 문장은 레이아웃을 확인하려고 직접 쓴 자리표시 본문입니다."),
            ),
        )
    }
}

@Composable
private fun ChecklistSample() {
    var angelus by rememberSaveable { mutableStateOf(false) }
    var rosary by rememberSaveable { mutableStateOf(true) }
    Specimen("TodayChecklistItem — 미완료 / 완료 / 비활성") {
        OratioCard(Modifier.fillMaxWidth()) {
            TodayChecklistItem("삼종기도", angelus, { angelus = it }, timeLabel = "정오")
            TodayChecklistItem("묵주기도", rosary, { rosary = it }, detail = "오늘은 환희의 신비")
            TodayChecklistItem("저녁 성찰", checked = false, onCheckedChange = {}, detail = "비활성 예시", enabled = false)
        }
    }
}

@Composable
private fun ButtonSample() {
    val theme = OratioTheme
    var lastPressed by rememberSaveable { mutableStateOf("없음") }
    Specimen("OratioButton — 마지막으로 누른 버튼: $lastPressed") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            OratioButton("기도 시작하기", { lastPressed = "Primary" })
            OratioButton(
                text = "매일미사",
                onClick = { lastPressed = "Secondary" },
                variant = OratioButtonVariant.Secondary,
                trailingIcon = OratioIcon.OpenExternal,
                onClickLabel = "공식 앱이나 웹에서 열기",
            )
            OratioButton("나중에 할게요", { lastPressed = "Text" }, variant = OratioButtonVariant.Text)
            OratioButton("비활성", {}, enabled = false)
            OratioButton("비활성", {}, variant = OratioButtonVariant.Secondary, enabled = false)
        }
    }
}

@Composable
private fun ToggleSample() {
    var reminders by rememberSaveable { mutableStateOf(true) }
    Specimen("OratioToggle — 켜짐·꺼짐을 글자로도 표시") {
        OratioToggle("기도 알림", reminders, { reminders = it }, description = "정한 시간에 조용히 알려 드립니다.")
        OratioToggle("비활성 예시", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Composable
private fun TimeStepperSample() {
    var minutes by rememberSaveable { mutableStateOf(20 * 60 + 30) }
    Specimen("OratioTimeStepper — 시 ±1·분 ±5, 자판 없음") {
        OratioTimeStepper("묵주기도 알림 시각", minutes, { minutes = it })
        OratioTimeStepper("비활성 예시", 6 * 60, {}, enabled = false)
    }
}

@Composable
private fun ChipSample() {
    val theme = OratioTheme
    var mode by rememberSaveable { mutableStateOf("시스템 설정") }
    var picked by remember { mutableStateOf(setOf("삼종기도")) }
    Specimen("OratioChip — 하나 고르기(RadioButton) / 여러 개 고르기(Checkbox)") {
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            listOf("시스템 설정", "라이트", "다크").forEach { option ->
                OratioChip(option, selected = option == mode, onClick = { mode = option })
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            listOf("삼종기도", "묵주기도", "저녁 성찰").forEach { option ->
                OratioChip(
                    label = option,
                    selected = option in picked,
                    onClick = { picked = if (option in picked) picked - option else picked + option },
                    role = Role.Checkbox,
                )
            }
            OratioChip("비활성", selected = false, onClick = {}, enabled = false, role = Role.Checkbox)
        }
    }
}

@Composable
private fun CardSample() {
    val theme = OratioTheme
    Specimen("OratioSectionHeader · OratioCard") {
        OratioSectionHeader("오늘의 기도", supporting = "새벽 3시까지는 어제 기도로 기록돼요")
        OratioCard(Modifier.fillMaxWidth()) {
            OratioText("이달의 기도", theme.typography.titleMedium)
            OratioText("한 달 동안 마음에 품을 기도를 이름으로만 안내하는 카드 예시입니다.", theme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BadgeSample() {
    Specimen("OratioBadge — Accent / Neutral") {
        Row(horizontalArrangement = Arrangement.spacedBy(OratioTheme.spacing.xs)) {
            OratioBadge("1/3 완료")
            OratioBadge("기본 기도", tone = OratioBadgeTone.Neutral)
        }
    }
}

@Composable
private fun DockSample() {
    Specimen("OratioDock — 화면 아래에 떠 있는 막대") {
        OratioDock {
            OratioButton("글자 작게", onClick = {}, modifier = Modifier.weight(1f), variant = OratioButtonVariant.Secondary)
            OratioText("글자 100%", OratioTheme.typography.label, color = OratioTheme.colors.inkMuted)
            OratioButton("글자 크게", onClick = {}, modifier = Modifier.weight(1f), variant = OratioButtonVariant.Secondary)
        }
    }
}

@Composable
private fun QuoteCardSample() {
    Specimen("OratioQuoteCard") {
        OratioQuoteCard(
            text = "직접 쓴 자리표시 인용문이에요. 오늘 탭에서는 날마다 다른 성인의 말이 들어가요.",
            source = "지은이, 『책 이름』",
            label = "오늘의 한 말씀",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EmptyStateSample() {
    Specimen("EmptyState", framed = true) {
        EmptyState(
            title = "아직 고른 기도가 없어요",
            message = "나 탭에서 매일 바칠 기도를 골라 볼까요?",
            action = { OratioButton("기도 고르기", {}, variant = OratioButtonVariant.Secondary) },
        )
    }
}

@Composable
private fun BottomBarSample() {
    var selected by rememberSaveable { mutableStateOf(0) }
    Specimen("OratioBottomBar — 선택: ${TabSamples[selected].label}", framed = true) {
        OratioBottomBar(TabSamples, selectedIndex = selected, onSelect = { selected = it }, windowInsets = NoInsets)
    }
}

@Composable
private fun IconSample() {
    val theme = OratioTheme
    Specimen("OratioIcon — Material Symbols (Apache-2.0)") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            OratioIcon.entries.forEach { icon ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OratioIconImage(icon, contentDescription = null)
                    Caption(icon.name)
                }
            }
        }
    }
}
