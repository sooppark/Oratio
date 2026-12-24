package com.soo.oratio.feature.pray.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 번들 기도 목록 JSON이 앱이 싣는 그대로 읽히는지, 모든 기도에 직접 옮긴 본문이 있는지 확인한다(docs/04 §6-1). */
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

    /** 모든 기도에 직접 옮긴 본문과 원문 출처가 있고, 아멘으로 끝난다(파티마 기도는 원문에 아멘이 없다). */
    @Test
    fun everyBundledPrayerHasItsOwnTranslationAndSource() {
        // when & then
        catalog.prayers.forEach { prayer ->
            assertEquals(PrayerLicenseStatus.TRANSLATED, prayer.licenseStatus, prayer.id)
            assertTrue(prayer.showsText, prayer.id)
            assertNotNull(prayer.source, prayer.id)
            assertEquals(prayer.id != "fatima-prayer", prayer.blocks.last().text.endsWith("아멘."), prayer.id)
            assertTrue(prayer.title.length <= 20, prayer.id)
        }
    }

    /** JSON에 적은 블록이 파서에서 하나도 버려지지 않는다(종류 오타·빈 본문 검출). */
    @Test
    fun parserKeepsEveryBundledBlock() {
        // given
        val written = Regex("\"type\":").findAll(PRAYER_CATALOG_JSON).count()

        // when
        val parsed = catalog.prayers.sumOf { it.blocks.size }

        // then
        assertEquals(written, parsed)
    }

    /** 주고받는 기도에서 선창 다음에는 늘 응답이 온다. 삼종기도에는 성모송 안내가 세 번 있다. */
    @Test
    fun everyVersicleIsFollowedByAResponse() {
        // when & then
        catalog.prayers.forEach { prayer ->
            val types = prayer.blocks.map { it.type }
            types.forEachIndexed { index, type ->
                if (type == PrayerBlockType.VERSICLE) assertEquals(PrayerBlockType.RESPONSE, types.getOrNull(index + 1), prayer.id)
            }
        }
        assertEquals(3, assertNotNull(catalog.find("angelus")).blocks.count { it.type == PrayerBlockType.RUBRIC && "성모송" in it.text })
    }

    /** 폭 360dp 화면의 기본 글자 크기에서 낱말 하나만 다음 줄로 밀리지 않게, 본문은 21자·라벨이 붙는 줄은 17자까지만 쓴다. */
    @Test
    fun bundledLinesAreShortEnoughForNarrowScreens() {
        // when & then
        catalog.prayers.forEach { prayer ->
            prayer.blocks.filter { it.type != PrayerBlockType.RUBRIC }.forEach { block ->
                val limit = if (block.type == PrayerBlockType.BODY) 21 else 17
                block.text.lines().forEach { assertTrue(it.length <= limit, "${prayer.id}: $it") }
            }
        }
    }

    /** 공식 기도서 본문을 실수로 붙여 넣지 않았는지 문체로 거른다: 직접 옮긴 본문은 "-나이다"를 쓰지 않는다. */
    @Test
    fun bundledTextDoesNotUseTheOfficialPrayerBookStyle() {
        // when & then
        catalog.prayers.forEach { prayer ->
            assertFalse(prayer.blocks.any { "나이다" in it.text }, prayer.id)
        }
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
