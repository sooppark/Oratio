package io.github.sooppark.oratio.feature.pray

import io.github.sooppark.oratio.core.designsystem.component.PrayerTextBlock
import io.github.sooppark.oratio.core.designsystem.component.PrayerTextBlockType
import io.github.sooppark.oratio.feature.pray.content.PRAYER_CATALOG_JSON
import io.github.sooppark.oratio.feature.pray.content.PrayerCatalog
import io.github.sooppark.oratio.feature.pray.content.mergedWith
import io.github.sooppark.oratio.feature.pray.content.parseLocalPrayerBlocks
import io.github.sooppark.oratio.feature.pray.content.parsePrayerCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 기도 탭 홈·상세의 화면 상태를 만드는 순수 함수와 문구를 확인한다. */
class PrayerScreensStateTest {

    private val catalog = parsePrayerCatalog(PRAYER_CATALOG_JSON)
    private val withLocal: PrayerCatalog = catalog.mergedWith(
        parseLocalPrayerBlocks(
            """{ "prayers": [ { "id": "hail-mary", "blocks": [
                 { "type": "rubric", "text": "자리표시 지시문" },
                 { "type": "versicle", "text": "자리표시 선창" },
                 { "type": "response", "text": "자리표시 응답" },
                 { "type": "body", "text": "자리표시 본문" } ] } ] }""",
        ),
    )

    /** 홈 목록은 분류별 구역 세 개이고, 본문이 없는 줄에만 안내 부제가 붙는다. */
    @Test
    fun homeGroupsFollowTheCatalogAndMarkPrayersWithoutText() {
        // when
        val state = buildPrayHomeUiState(catalog)

        // then
        assertEquals(listOf("기본 기도", "때에 맞는 기도", "고백·청원"), state.groups.map { it.title })
        assertEquals(listOf(7, 6, 2), state.groups.map { it.rows.size })
        assertEquals("sign-of-the-cross", state.groups[0].rows.first().id)
        assertTrue(state.groups.flatMap { it.rows }.all { it.subtitle == PrayCopy.TEXT_PENDING_SUBTITLE })
    }

    /** 로컬 본문이 합쳐진 기도는 부제가 없고, 순서는 그대로다. */
    @Test
    fun homeRowWithLocalTextHasNoPendingSubtitle() {
        // when
        val rows = buildPrayHomeUiState(withLocal).groups[0].rows

        // then
        assertEquals(listOf("성호경", "주님의 기도", "성모송", "영광송", "사도신경", "구원을 비는 기도", "성모 찬송"), rows.map { it.title })
        assertNull(rows.single { it.id == "hail-mary" }.subtitle)
        assertEquals(6, rows.count { it.subtitle != null })
    }

    /** 목록이 비면 구역도 없다. */
    @Test
    fun emptyCatalogHasNoGroups() {
        // when & then
        assertTrue(buildPrayHomeUiState(PrayerCatalog.Empty).groups.isEmpty())
    }

    /** 본문이 없는 기도의 상세는 이름·분류만 담은 안내 상태다. */
    @Test
    fun detailWithoutTextIsUnavailable() {
        // when
        val state = buildPrayerDetailUiState(catalog, "angelus")

        // then
        assertEquals(PrayerDetailUiState.Unavailable("삼종기도", "때에 맞는 기도"), state)
    }

    /** 본문이 있는 기도의 상세는 블록을 종류 그대로 옮긴다. */
    @Test
    fun detailWithLocalTextMapsEveryBlockType() {
        // when
        val state = buildPrayerDetailUiState(withLocal, "hail-mary")

        // then
        assertEquals(
            PrayerDetailUiState.Text(
                title = "성모송",
                categoryLabel = "기본 기도",
                blocks = listOf(
                    PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문"),
                    PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창"),
                    PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답"),
                    PrayerTextBlock(PrayerTextBlockType.Body, "자리표시 본문"),
                ),
            ),
            state,
        )
    }

    /** 모르는 id는 찾을 수 없음 상태다. */
    @Test
    fun detailForAnUnknownIdIsNotFound() {
        // when & then
        assertEquals(PrayerDetailUiState.NotFound, buildPrayerDetailUiState(catalog, "no-such-prayer"))
    }

    /** 화면 문구는 해요체이고 사용자를 탓하는 말이 없다. */
    @Test
    fun copyIsGentleAndHasNoGuiltWords() {
        // given
        val copy = listOf(
            PrayCopy.GUIDED_SECTION_SUPPORTING, PrayCopy.TEXT_PENDING_SUBTITLE, PrayCopy.DETAIL_UNAVAILABLE_TITLE,
            PrayCopy.DETAIL_UNAVAILABLE_MESSAGE, PrayCopy.DETAIL_NOT_FOUND_TITLE, PrayCopy.DETAIL_NOT_FOUND_MESSAGE,
        )

        // when & then
        assertNoGuiltWords(copy)
        assertTrue(copy.all { it.endsWith("요.") || it.endsWith("요") || it.endsWith("요?") })
    }
}
