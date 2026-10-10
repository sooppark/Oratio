package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.component.OratioChip
import io.github.sooppark.oratio.core.designsystem.component.OratioChipGroup
import io.github.sooppark.oratio.core.designsystem.component.OratioFeatureCard
import io.github.sooppark.oratio.core.designsystem.component.OratioNumberField
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSection
import io.github.sooppark.oratio.core.designsystem.component.OratioTextArea

// Screen-level parts in the catalog (docs/03 §6-17): the screen frame.
// Placeholder text only (no prayer text).

@Composable
internal fun ScreenPartsShowcase() {
    ScrollingScreenSample()
    FeatureCardSample()
    SectionSample()
    TextFieldSample()
}

@Composable
private fun ScrollingScreenSample() {
    val theme = OratioTheme
    var backCount by rememberSaveable { mutableStateOf(0) }
    Specimen("OratioScrollingScreen — 뒤로 누른 횟수 $backCount. 안쪽을 스크롤하면 막대 밑에 구분선이 생긴다") {
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .border(OratioElevation.CardBorder, theme.colors.line, theme.shapes.medium)
                .clip(theme.shapes.medium),
        ) {
            OratioScrollingScreen(title = "화면 틀", onBack = { backCount++ }) {
                repeat(6) { index ->
                    OratioText("${index + 1}번째 줄 — 화면 틀 안에서 스크롤되는 내용이에요.", theme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun FeatureCardSample() {
    var opened by rememberSaveable { mutableStateOf(0) }
    Specimen("OratioFeatureCard — 연 횟수 $opened") {
        Column(Modifier.fillMaxWidth()) {
            OratioFeatureCard(
                title = "예시 기도",
                description = "기능을 소개하는 한 줄이에요.",
                actionLabel = "열기",
                onAction = { opened++ },
                status = { OratioText("진행 상태가 있으면 이 자리에 보여요.", OratioTheme.typography.bodyMedium) },
            )
        }
    }
}

@Composable
private fun SectionSample() {
    var mode by rememberSaveable { mutableStateOf("시스템 설정") }
    Specimen("OratioSection · OratioChipGroup — 선택: $mode") {
        OratioSection("화면 모드", supporting = "직접 쓴 자리표시 설명이에요.") {
            OratioChipGroup {
                listOf("시스템 설정", "라이트", "다크").forEach { option ->
                    OratioChip(option, selected = option == mode, onClick = { mode = option })
                }
            }
        }
    }
}

@Composable
private fun TextFieldSample() {
    val theme = OratioTheme
    Specimen("OratioNumberField(숫자 2자리) · OratioTextArea(여러 줄, 글자 수 제한)") {
        Row(horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            OratioText("월", theme.typography.bodyLarge)
            OratioNumberField(rememberTextFieldState("7"), label = "월")
            OratioText("일", theme.typography.bodyLarge)
            OratioNumberField(rememberTextFieldState(), label = "일")
        }
        OratioTextArea(
            state = rememberTextFieldState(),
            label = "메모",
            placeholder = "적고 싶은 말을 적어 보세요",
            maxChars = 200,
            minLines = 3,
        )
    }
}
