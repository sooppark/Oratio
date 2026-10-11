package com.soo.oratio.feature.me

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.soo.oratio.core.designsystem.DesignCatalog
import com.soo.oratio.core.designsystem.OratioAccent
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioTheme
import com.soo.oratio.core.designsystem.component.OratioTopBar

/**
 * 뒤로 가기 바 아래의 디자인 시스템 카탈로그(검증 하네스, docs/03 §8). iOS에는 시스템 뒤로 가기 버튼이 없다.
 * 앱의 강조색(Blue)으로 시작하며, 자체 토글(다크, 고대비, 기도문 크기)은 카탈로그 안에 머물고 앱이나 시스템 바를
 * 바꾸지 않는다.
 */
@Composable
internal fun DesignCatalogScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(OratioTheme.colors.paper)) {
        OratioTopBar(title = "디자인 카탈로그", onBack = onBack)
        // 위의 바가 상태 표시줄을 패딩하고, 카탈로그는 나머지 안전한 그리기 영역을 스스로 패딩한다.
        DesignCatalog(
            initialAccent = OratioAccent.Blue,
            modifier = Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars),
        )
    }
}

@Preview
@Composable
private fun DesignCatalogScreenPreview() = OratioPreview { DesignCatalogScreen(onBack = {}) }
