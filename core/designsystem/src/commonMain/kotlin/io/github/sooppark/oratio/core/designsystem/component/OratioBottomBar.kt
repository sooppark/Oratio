package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/** [OratioBottomBar]의 탭 하나: 항상 보이는 글 라벨과 아이콘. */
@Immutable
class OratioBottomBarItem(val label: String, val icon: OratioIcon)

/**
 * 하단 탭 바(docs/03 §6-12)이며 paperRaised 위에 그리고 위쪽에 선 구분선을 둔다.
 *
 * 선택된 탭은 아이콘 위의 강조색 표시줄, 강조색 아이콘, SemiBold 라벨을 보여 주고
 * 나머지는 inkMuted이다. 선택을 색만이 아니라 모양과 굵기로 나타낸다.
 * 라벨은 항상 보이며 배지는 없다.
 *
 * 접근성(CMP-9822 — TabRow 시맨틱스가 없어서 여기서 설정한다): 행은 선택 가능한 묶음이고
 * 컬렉션 정보(1 × [items].size)를 가진다. 각 탭은 Tab 역할과 컬렉션 위치("4개 중 1번째")로
 * 선택 가능하다. [onSelect]는 이미 선택된 탭에도 호출된다
 * (선택된 탭을 다시 고르면 루트로 돌아갈 수 있다).
 *
 * @param windowInsets 바 안쪽 여백이며 배경이 시스템 바 아래까지 닿게 한다.
 */
@Composable
fun OratioBottomBar(
    items: List<OratioBottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    val colors = OratioTheme.colors
    Column(modifier.fillMaxWidth().background(colors.paperRaised)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .selectableGroup()
                .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = items.size) },
        ) {
            items.forEachIndexed { index, item ->
                BottomBarTab(
                    item = item,
                    index = index,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private val IndicatorShape = RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)

@Composable
private fun BottomBarTab(
    item: OratioBottomBarItem,
    index: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val content = if (selected) colors.accent else colors.inkMuted
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics {
                collectionItemInfo = CollectionItemInfo(rowIndex = 0, rowSpan = 1, columnIndex = index, columnSpan = 1)
            }
            .padding(bottom = theme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs),
    ) {
        Box(
            Modifier
                .width(32.dp)
                .height(3.dp)
                .background(if (selected) colors.accent else Color.Transparent, IndicatorShape),
        )
        OratioIconImage(item.icon, contentDescription = null, tint = content, modifier = Modifier.padding(top = theme.spacing.xxs))
        OratioText(
            text = item.label,
            style = theme.typography.label.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            color = content,
            modifier = Modifier.padding(horizontal = theme.spacing.xxs),
        )
    }
}

private val PreviewTabs = listOf(
    OratioBottomBarItem("오늘", OratioIcon.Today),
    OratioBottomBarItem("기도", OratioIcon.Pray),
    OratioBottomBarItem("함께", OratioIcon.Together),
    OratioBottomBarItem("나", OratioIcon.Me),
)

@Preview
@Composable
private fun OratioBottomBarPreview() = OratioPreview {
    OratioBottomBar(PreviewTabs, selectedIndex = 1, onSelect = {}, windowInsets = WindowInsets(0.dp))
}

@Preview
@Composable
private fun OratioBottomBarDarkPreview() = OratioPreview(darkTheme = true) {
    OratioBottomBar(PreviewTabs, selectedIndex = 0, onSelect = {}, windowInsets = WindowInsets(0.dp))
}
