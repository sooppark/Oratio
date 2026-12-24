package com.soo.oratio.feature.pray

import com.soo.oratio.core.designsystem.component.PrayerTextBlock
import com.soo.oratio.core.designsystem.component.PrayerTextBlockType
import com.soo.oratio.feature.pray.content.PRAYER_CATALOG_JSON
import com.soo.oratio.feature.pray.content.PrayerCatalog
import com.soo.oratio.feature.pray.content.mergedWith
import com.soo.oratio.feature.pray.content.parseLocalPrayerBlocks
import com.soo.oratio.feature.pray.content.parsePrayerCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 기도 탭 홈·상세의 화면 상태를 만드는 순수 함수와 문구를 확인한다. */
class PrayerScreensStateTest {

    private val catalog = parsePrayerCatalog(PRAYER_CATALOG_JSON)
    private val withoutText = parsePrayerCatalog(
        """{ "prayers": [
             { "id": "a", "title": "자리표시 기도", "category": "basic", "licenseStatus": "translated", "blocks": [ { "type": "body", "text": "자리표시 본문" } ] },
             { "id": "b", "title": "본문 없는 기도", "category": "occasion", "licenseStatus": "placeholder", "blocks": [] } ] }""",
    )
    private val withLocal: PrayerCatalog = catalog.mergedWith(
        parseLocalPrayerBlocks(
            """{ "prayers": [ { "id": "hail-mary", "blocks": [
                 { "type": "rubric", "text": "자리표시 지시문" },
                 { "type": "versicle", "text": "자리표시 선창" },
                 { "type": "response", "text": "자리표시 응답" },
                 { "type": "body", "text": "자리표시 본문" } ] } ] }""",
        ),
    )

    /** 홈 목록은 분류별 구역 세 개이고, 번들 기도에는 모두 본문이 있어 안내 부제가 없다. */
    @Test
    fun homeGroupsFollowTheCatalogWithNoPendingSubtitle() {
        // when
        val state = buildPrayHomeUiState(catalog)

        // then
        assertEquals(listOf("기본 기도", "때에 맞는 기도", "고백·청원"), state.groups.map { it.title })
        assertEquals(listOf(7, 6, 2), state.groups.map { it.rows.size })
        assertEquals("sign-of-the-cross", state.groups[0].rows.first().id)
        assertTrue(state.groups.flatMap { it.rows }.all { it.subtitle == null })
        assertEquals(listOf(true, false, false), state.groups.map { it.numbered })
    }

    /** 본문이 없는 줄에만 안내 부제가 붙는다. */
    @Test
    fun homeMarksOnlyPrayersWithoutText() {
        // when
        val rows = buildPrayHomeUiState(withoutText).groups.flatMap { it.rows }

        // then
        assertEquals(listOf(null, PrayCopy.TEXT_PENDING_SUBTITLE), rows.map { it.subtitle })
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
        val state = buildPrayerDetailUiState(withoutText, "b")

        // then
        assertEquals(PrayerDetailUiState.Unavailable("본문 없는 기도", "때에 맞는 기도"), state)
    }

    /** 직접 옮긴 본문의 상세에는 원문 출처와 공식 기도문이 아니라는 안내가 붙고, 로컬 본문에는 붙지 않는다. */
    @Test
    fun detailTellsWhereTheTranslationComesFrom() {
        // when
        val translated = buildPrayerDetailUiState(catalog, "hail-mary") as PrayerDetailUiState.Text
        val local = buildPrayerDetailUiState(withLocal, "hail-mary") as PrayerDetailUiState.Text

        // then
        val note = assertNotNull(translated.sourceNote)
        assertTrue("Ave Maria" in note && "공식 기도문과 표현이 다를 수 있어요" in note, note)
        assertNull(local.sourceNote)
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
            PrayCopy.translatedNote("자리표시 원문"),
        )

        // when & then
        assertNoGuiltWords(copy)
        assertTrue(copy.all { it.endsWith("요.") || it.endsWith("요") || it.endsWith("요?") })
    }
}
