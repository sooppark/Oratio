package io.github.sooppark.oratio.feature.pray.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 번들 기도 목록 JSON이 앱이 싣는 그대로 읽히는지, 본문이 한 글자도 없는지 확인한다(docs/04 §6-1). */
class PrayerCatalogTest {

    private val catalog = parsePrayerCatalog(PRAYER_CATALOG_JSON)

    /** 제안한 15개 기도가 모두 있고 id가 겹치지 않는다. */
    @Test
    fun bundledCatalogListsEveryPrayerOnce() {
        // when
        val ids = catalog.prayers.map { it.id }

        // then
        assertEquals(15, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        listOf("sign-of-the-cross", "lords-prayer", "hail-mary", "glory-be", "apostles-creed", "fatima-prayer", "hail-holy-queen")
            .forEach { assertNotNull(catalog.find(it), "묵주기도 순서에서 쓰는 id $it") }
    }

    /** 구역은 기본 기도 → 때에 맞는 기도 → 고백·청원 순서이고, 구역 안에서는 JSON 순서대로다. */
    @Test
    fun groupsFollowCategoryOrderThenListOrder() {
        // when
        val groups = catalog.groups()

        // then
        assertEquals(listOf("기본 기도", "때에 맞는 기도", "고백·청원"), groups.map { it.first.label })
        assertEquals(
            listOf("성호경", "주님의 기도", "성모송", "영광송", "사도신경", "구원을 비는 기도", "성모 찬송"),
            groups[0].second.map { it.title },
        )
        assertEquals(
            listOf("아침 기도", "저녁 기도", "삼종기도", "부활 삼종기도", "식사 전 기도", "식사 후 기도"),
            groups[1].second.map { it.title },
        )
        assertEquals(listOf("고백 기도", "통회 기도"), groups[2].second.map { it.title })
    }

    /** 번들 목록은 이름·분류·순서뿐이다: 모든 기도가 placeholder이고 본문 블록이 없다. */
    @Test
    fun bundledCatalogHasNoPrayerText() {
        // when & then
        assertTrue(catalog.prayers.all { it.licenseStatus == PrayerLicenseStatus.PLACEHOLDER })
        assertTrue(catalog.prayers.all { it.blocks.isEmpty() && !it.showsText })
        assertFalse("\"text\"" in PRAYER_CATALOG_JSON, "번들 JSON에는 본문 키가 없다")
        assertTrue(catalog.prayers.all { it.title.length <= 20 })
    }

    /** 깨진 입력은 예외 없이 빈 목록이 된다. */
    @Test
    fun malformedCatalogJsonGivesAnEmptyCatalog() {
        // given
        val broken = listOf(null, "", "   ", "not json", "[1, 2]", "{", """{"prayers": "x"}""", """{"prayers": 3}""")

        // when & then
        broken.forEach { assertTrue(parsePrayerCatalog(it).prayers.isEmpty(), "입력: $it") }
    }

    /** 깨진 항목만 건너뛴다: id·제목이 없거나 분류를 모르거나 id가 겹치는 항목. 모르는 허락 상태는 placeholder로 본다. */
    @Test
    fun malformedCatalogEntriesAreSkippedAndTheRestKept() {
        // given
        val json = """
            { "prayers": [
              { "id": "good", "title": "첫째", "category": "basic", "order": 1 },
              { "title": "id 없음", "category": "basic" },
              { "id": "no-title", "category": "basic" },
              { "id": "bad-category", "title": "분류 모름", "category": "unknown" },
              "문자열 항목",
              { "id": "good", "title": "겹침", "category": "basic" },
              { "id": "odd-status", "title": "상태 모름", "category": "occasion", "licenseStatus": "whatever" }
            ] }
        """

        // when
        val parsed = parsePrayerCatalog(json)

        // then
        assertEquals(listOf("good", "odd-status"), parsed.prayers.map { it.id })
        assertEquals("첫째", parsed.find("good")?.title)
        assertEquals(PrayerLicenseStatus.PLACEHOLDER, parsed.find("odd-status")?.licenseStatus)
    }

    /** 블록 파서는 종류를 모르는 블록과 본문이 빈 블록을 버리고 앞뒤 공백을 지운다. */
    @Test
    fun blocksDropUnknownTypesAndBlankText() {
        // given
        val json = """
            { "prayers": [ { "id": "x", "title": "자리표시", "category": "basic", "licenseStatus": "approved", "blocks": [
              { "type": "rubric", "text": "  지시문  " },
              { "type": "chant", "text": "모르는 종류" },
              { "type": "body", "text": "   " },
              { "type": "body" },
              { "type": "response", "text": "응답 자리표시" },
              7
            ] } ] }
        """

        // when
        val prayer = assertNotNull(parsePrayerCatalog(json).find("x"))

        // then
        assertEquals(
            listOf(PrayerBlock(PrayerBlockType.RUBRIC, "지시문"), PrayerBlock(PrayerBlockType.RESPONSE, "응답 자리표시")),
            prayer.blocks,
        )
        assertNull(parsePrayerCatalog(json).find("y"))
    }
}
