package com.soo.oratio.feature.pray

import com.soo.oratio.feature.pray.content.PrayerCatalog
import com.soo.oratio.feature.pray.content.PrayerCategory

/** 기도 목록 한 줄. [subtitle]은 본문을 보여 줄 수 없을 때만 있다(상태를 글로 알린다). */
internal data class PrayerListRow(val id: String, val title: String, val subtitle: String?)

/**
 * 분류 구역 하나: 구역 제목과 그 안의 줄들(순서대로).
 *
 * @property numbered 줄 앞에 순서 번호를 붙인다. 기본 기도는 처음 배우는 순서가 있어 번호를 붙인다.
 */
internal data class PrayerListGroup(val title: String, val rows: List<PrayerListRow>, val numbered: Boolean = false)

/** 기도 탭 홈이 그리는 기도 목록. 아직 불러오기 전이면 [groups]가 비어 있다. */
internal data class PrayHomeUiState(val groups: List<PrayerListGroup> = emptyList())

/** 번들 목록에서 화면 상태를 만든다: 분류 순서, 분류 안에서는 목록 순서. 본문이 없는 기도에는 안내 부제가 붙는다. */
internal fun buildPrayHomeUiState(catalog: PrayerCatalog): PrayHomeUiState = PrayHomeUiState(
    groups = catalog.groups().map { (category, prayers) ->
        PrayerListGroup(
            title = category.label,
            numbered = category == PrayerCategory.BASIC,
            rows = prayers.map { prayer ->
                PrayerListRow(prayer.id, prayer.title, subtitle = if (prayer.showsText) null else PrayCopy.TEXT_PENDING_SUBTITLE)
            },
        )
    },
)
