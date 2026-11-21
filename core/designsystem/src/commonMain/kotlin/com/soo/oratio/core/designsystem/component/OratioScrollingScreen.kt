package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 셸의 화면 하나(docs/03 §6-17): [OratioTopBar](상태 바 여백을 포함, 오른쪽 [actions]) 아래에 화면 여백이 있는 세로
 * 스크롤 열을 종이 위에 둔다. 내용이 그 아래로 스크롤되면 바의 구분선이 나타나고,
 * 자식은 [verticalSpacing]만큼 떨어진다. 아래쪽 인셋은 탭 바 몫이므로 여기서는 여백을 주지 않는다.
 *
 * 지연 목록이 아니라 평범한 스크롤 Column이다. 화면이 짧고, 지연 목록은 iOS
 * VoiceOver가 너무 많이 읽게 한다(CMP-10735).
 *
 * 키보드(F3의 폼): 스크롤되는 부분은 `imePadding`으로 키보드가 시작되는 곳에서 끝나므로 폼의 끝,
 * 곧 버튼을 언제나 스크롤해 볼 수 있고, 키보드가 가릴 초점 입력란은 위로 스크롤되어 보인다.
 * 화면 아래의 탭 바 높이는 앱 쉘이 이미 소비한 인셋으로 넘겨서 두 번 빼지 않는다.
 * (전에는 `fitInside(WindowInsetsRulers.Ime)`였는데, 위쪽 카드 높이가 나중에 바뀌면 아래 내용이
 * 다시 배치되지 않아 겹쳤다 — 기도 탭 첫 진입, 2026-10-10 실기기 확인.)
 * 화면에서 아무것도 받지 않는 탭(제목, 빈 틈)은 초점을 지워 키보드를 닫는다. iOS 숫자 패드에는
 * 그럴 키가 없다. 두 플랫폼 모두 키보드를 이 화면에 맡긴다. Android는 `adjustResize`, iOS는 `OnFocusBehavior.DoNothing`이다.
 *
 * @param bottomBar 스크롤 아래에 고정되는 막대(예: 기도 상세의 글자 크기 막대, [OratioDock]). 없으면 비운다.
 */
@Composable
fun OratioScrollingScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    verticalSpacing: Dp = OratioTheme.spacing.xl,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = OratioTheme
    val scroll = rememberScrollState()
    // 파생값이므로 구분선이 나타나거나 사라질 때만 스크롤이 리컴포즈한다.
    val scrolled by remember(scroll) { derivedStateOf { scroll.value > 0 } }
    val focusManager = LocalFocusManager.current
    Column(modifier.fillMaxSize().background(theme.colors.paper)) {
        OratioTopBar(title = title, onBack = onBack, showDivider = scrolled, actions = actions)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
                .clearFocusOnTap(focusManager)
                .verticalScroll(scroll)
                .padding(horizontal = theme.spacing.screenHorizontal)
                .padding(top = theme.spacing.xs, bottom = theme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content,
        )
        bottomBar()
    }
}

/** 자식이 처리하지 않은 탭에서 초점을 지운다(자식의 clickable과 입력란은 자기 탭을 가져간다). */
private fun Modifier.clearFocusOnTap(focusManager: FocusManager): Modifier =
    pointerInput(focusManager) { detectTapGestures(onTap = { focusManager.clearFocus() }) }

@Preview
@Composable
private fun OratioScrollingScreenPreview() = OratioPreview {
    OratioScrollingScreen(title = "화면 제목", onBack = {}) {
        repeat(3) { OratioText("${it + 1}번째 줄 — 직접 쓴 자리표시 내용이에요.", OratioTheme.typography.bodyLarge) }
    }
}

@Preview
@Composable
private fun OratioScrollingScreenDarkPreview() = OratioPreview(darkTheme = true) {
    OratioScrollingScreen(title = "다크 화면") {
        OratioText("뒤로 가기 없이 제목만 있는 화면이에요.", OratioTheme.typography.bodyLarge)
    }
}
