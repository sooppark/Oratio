package io.github.sooppark.oratio.feature.pray

import io.github.sooppark.oratio.core.designsystem.component.PrayerTextBlock
import io.github.sooppark.oratio.core.designsystem.component.PrayerTextBlockType
import io.github.sooppark.oratio.feature.pray.content.PrayerBlockType
import io.github.sooppark.oratio.feature.pray.content.PrayerCatalog

/** 기도 상세 화면이 그리는 것. */
internal sealed interface PrayerDetailUiState {
    /** 목록을 불러오는 중. */
    data object Loading : PrayerDetailUiState

    /** 본문을 보여 준다(허락 상태가 approved·local이고 블록이 있다). */
    data class Text(val title: String, val categoryLabel: String, val blocks: List<PrayerTextBlock>) : PrayerDetailUiState

    /** 본문이 아직 앱에 없다: 이름과 분류, 부드러운 안내만 보여 준다. */
    data class Unavailable(val title: String, val categoryLabel: String) : PrayerDetailUiState

    /** 목록에 없는 id. */
    data object NotFound : PrayerDetailUiState
}

/** [catalog]에서 [prayerId]의 상세 상태를 만든다(docs/04 §6-1 표시 규칙). */
internal fun buildPrayerDetailUiState(catalog: PrayerCatalog, prayerId: String): PrayerDetailUiState {
    val prayer = catalog.find(prayerId) ?: return PrayerDetailUiState.NotFound
    return if (prayer.showsText) {
        PrayerDetailUiState.Text(
            title = prayer.title,
            categoryLabel = prayer.category.label,
            blocks = prayer.blocks.map { PrayerTextBlock(it.type.toTextBlockType(), it.text) },
        )
    } else {
        PrayerDetailUiState.Unavailable(prayer.title, prayer.category.label)
    }
}

private fun PrayerBlockType.toTextBlockType(): PrayerTextBlockType = when (this) {
    PrayerBlockType.RUBRIC -> PrayerTextBlockType.Rubric
    PrayerBlockType.VERSICLE -> PrayerTextBlockType.Versicle
    PrayerBlockType.RESPONSE -> PrayerTextBlockType.Response
    PrayerBlockType.TOGETHER -> PrayerTextBlockType.Together
    PrayerBlockType.SIGN -> PrayerTextBlockType.Sign
    PrayerBlockType.BODY -> PrayerTextBlockType.Body
}
