package com.soo.oratio.feature.pray

import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.designsystem.component.PrayerTextBlock
import com.soo.oratio.core.designsystem.component.PrayerTextBlockType
import com.soo.oratio.feature.pray.content.PrayerBlockType
import com.soo.oratio.feature.pray.content.PrayerCatalog

/** 기도 상세 화면이 그리는 것. */
internal sealed interface PrayerDetailUiState {
    /** 목록을 불러오는 중. */
    data object Loading : PrayerDetailUiState

    /**
     * 본문을 보여 준다(허락 상태가 approved·translated·local이고 블록이 있다).
     *
     * @property sourceNote 직접 옮긴 본문의 출처와 "공식 기도문이 아니다"라는 안내. 다른 본문에는 없다.
     * @property scalePercent 지금 기도문 배율(%). 작게·크게 버튼은 범위 끝에서 비활성이다.
     */
    data class Text(
        val title: String,
        val categoryLabel: String,
        val blocks: List<PrayerTextBlock>,
        val sourceNote: String? = null,
        val scalePercent: Int = AppSettings.DEFAULT_PRAYER_SCALE_PERCENT,
    ) : PrayerDetailUiState {
        val canShrink: Boolean get() = scalePercent > AppSettings.PRAYER_SCALE_RANGE.first
        val canGrow: Boolean get() = scalePercent < AppSettings.PRAYER_SCALE_RANGE.last
    }

    /** 본문이 아직 앱에 없다: 이름과 분류, 부드러운 안내만 보여 준다. */
    data class Unavailable(val title: String, val categoryLabel: String) : PrayerDetailUiState

    /** 목록에 없는 id. */
    data object NotFound : PrayerDetailUiState
}

/** [catalog]에서 [prayerId]의 상세 상태를 만든다(docs/04 §6-1 표시 규칙). */
internal fun buildPrayerDetailUiState(
    catalog: PrayerCatalog,
    prayerId: String,
    scalePercent: Int = AppSettings.DEFAULT_PRAYER_SCALE_PERCENT,
): PrayerDetailUiState {
    val prayer = catalog.find(prayerId) ?: return PrayerDetailUiState.NotFound
    return if (prayer.showsText) {
        PrayerDetailUiState.Text(
            title = prayer.title,
            categoryLabel = prayer.category.label,
            blocks = prayer.blocks.map { PrayerTextBlock(it.type.toTextBlockType(), it.text) },
            sourceNote = prayer.source?.let(PrayCopy::translatedNote),
            scalePercent = scalePercent,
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
    PrayerBlockType.LEADER -> PrayerTextBlockType.Leader
    PrayerBlockType.BODY -> PrayerTextBlockType.Body
}
