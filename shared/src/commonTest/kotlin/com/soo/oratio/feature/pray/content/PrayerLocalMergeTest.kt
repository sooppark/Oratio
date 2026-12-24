package com.soo.oratio.feature.pray.content

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 로컬 본문 파일(`prayers.local.json`)을 번들 목록에 id로 합치는 규칙(docs/04 §6-1). 본문은 모두 직접 쓴 자리표시다. */
class PrayerLocalMergeTest {

    private val catalog = parsePrayerCatalog(PRAYER_CATALOG_JSON)

    private val localJson = """
        { "schemaVersion": 1, "prayers": [
          { "id": "hail-mary", "title": "덮어쓰지 않는 제목", "category": "confession", "blocks": [
            { "type": "rubric", "text": "자리표시 지시문" },
            { "type": "body", "text": "자리표시 본문 첫째 줄입니다." }
          ] },
          { "id": "not-in-catalog", "blocks": [ { "type": "body", "text": "목록에 없는 기도" } ] },
          { "id": "angelus", "blocks": [] },
          { "id": "evening-prayer", "blocks": [ { "type": "body", "text": "" } ] }
        ] }
    """

    private fun merged() = catalog.mergedWith(parseLocalPrayerBlocks(localJson))

    /** 로컬 본문은 직접 옮긴 번들 본문을 덮어쓰고 상태가 local이 된다. 번역 출처는 사라지고 제목·분류·순서는 번들 목록 그대로다. */
    @Test
    fun localBlocksOverrideTheTextAndMarkTheEntryLocal() {
        // when
        val prayer = assertNotNullPrayer(merged(), "hail-mary")

        // then
        assertEquals(PrayerLicenseStatus.LOCAL, prayer.licenseStatus)
        assertNull(prayer.source)
        assertEquals(
            listOf(PrayerBlock(PrayerBlockType.RUBRIC, "자리표시 지시문"), PrayerBlock(PrayerBlockType.BODY, "자리표시 본문 첫째 줄입니다.")),
            prayer.blocks,
        )
        assertTrue(prayer.showsText)
        assertEquals("성모송", prayer.title)
        assertEquals(PrayerCategory.BASIC, prayer.category)
        assertEquals(catalog.find("hail-mary")?.order, prayer.order)
    }

    /** 번들에 없는 id는 무시한다. 목록 크기와 순서는 그대로다. */
    @Test
    fun unknownIdsAreIgnored() {
        // when
        val result = merged()

        // then
        assertNull(result.find("not-in-catalog"))
        assertEquals(catalog.prayers.map { it.id }, result.prayers.map { it.id })
    }

    /** 블록이 비었거나 본문이 빈 항목은 합치지 않아, 템플릿을 채우지 않은 칸은 번들 본문 그대로다. */
    @Test
    fun entriesWithoutRealTextKeepTheBundledText() {
        // when
        val result = merged()

        // then
        listOf("angelus", "evening-prayer").forEach {
            assertEquals(catalog.find(it), assertNotNullPrayer(result, it))
        }
        assertEquals(1, result.prayers.count { it.licenseStatus == PrayerLicenseStatus.LOCAL })
    }

    /** 로컬 파일이 깨졌거나 비었으면 번들 목록만 남는다(같은 객체를 돌려준다). */
    @Test
    fun malformedLocalFileLeavesTheCatalogUntouched() {
        // given
        val broken = listOf(null, "", "garbage", "{", "[]", """{"prayers": 5}""", """{"prayers": ["x", 1, null]}""")

        // when & then
        broken.forEach { json ->
            val result = catalog.mergedWith(parseLocalPrayerBlocks(json))
            assertSame(catalog, result, "입력: $json")
        }
    }

    /** 깨진 항목 하나가 다른 항목을 막지 않는다: id 없는 항목·문자열 항목을 건너뛰고 나머지를 합친다. */
    @Test
    fun aBrokenEntryDoesNotBlockTheGoodOnes() {
        // given
        val json = """
            { "prayers": [
              { "blocks": [ { "type": "body", "text": "id 없음" } ] },
              "깨진 항목",
              { "id": "glory-be", "blocks": [ { "type": "mystery", "text": "모르는 종류" }, { "type": "body", "text": "자리표시 영광송 본문" } ] }
            ] }
        """

        // when
        val result = catalog.mergedWith(parseLocalPrayerBlocks(json))

        // then
        assertEquals(listOf(PrayerBlock(PrayerBlockType.BODY, "자리표시 영광송 본문")), assertNotNullPrayer(result, "glory-be").blocks)
        assertEquals(1, result.prayers.count { it.licenseStatus == PrayerLicenseStatus.LOCAL })
    }

    /** 이미 승인된 본문이 있는 기도는 로컬 파일이 덮어쓰지 않는다. */
    @Test
    fun approvedTextIsNotReplacedByTheLocalFile() {
        // given
        val approved = parsePrayerCatalog(
            """{ "prayers": [ { "id": "a", "title": "승인", "category": "basic", "licenseStatus": "approved",
                 "blocks": [ { "type": "body", "text": "승인 자리표시" } ] } ] }""",
        )

        // when
        val result = approved.mergedWith(parseLocalPrayerBlocks("""{ "prayers": [ { "id": "a", "blocks": [ { "type": "body", "text": "로컬" } ] } ] }"""))

        // then
        assertEquals(PrayerLicenseStatus.APPROVED, assertNotNullPrayer(result, "a").licenseStatus)
        assertEquals("승인 자리표시", assertNotNullPrayer(result, "a").blocks.single().text)
    }

    /** 표시 규칙: approved·translated·local이고 블록이 있을 때만 본문을 보인다. pending·placeholder는 블록이 있어도 숨긴다. */
    @Test
    fun displayRuleShowsTextOnlyForAllowedStatusesWithBlocks() {
        // given
        val block = listOf(PrayerBlock(PrayerBlockType.BODY, "자리표시"))
        fun prayer(status: PrayerLicenseStatus, blocks: List<PrayerBlock>) =
            Prayer("p", "기도", PrayerCategory.BASIC, 1, status, blocks)

        // when & then
        assertTrue(prayer(PrayerLicenseStatus.APPROVED, block).showsText)
        assertTrue(prayer(PrayerLicenseStatus.TRANSLATED, block).showsText)
        assertTrue(prayer(PrayerLicenseStatus.LOCAL, block).showsText)
        assertEquals(false, prayer(PrayerLicenseStatus.PENDING, block).showsText)
        assertEquals(false, prayer(PrayerLicenseStatus.PLACEHOLDER, block).showsText)
        assertEquals(false, prayer(PrayerLicenseStatus.APPROVED, emptyList()).showsText)
        assertEquals(false, prayer(PrayerLicenseStatus.TRANSLATED, emptyList()).showsText)
        assertEquals(false, prayer(PrayerLicenseStatus.LOCAL, emptyList()).showsText)
    }

    /** 저장소는 로컬 파일을 합쳐 주고, 한 번만 읽어 보관한다. */
    @Test
    fun repositoryMergesTheLocalFileAndReadsItOnce() = runTest {
        // given
        var reads = 0
        val repository = PrayerRepository(readLocal = { reads++; localJson })

        // when
        val first = repository.load()
        val second = repository.load()

        // then
        assertSame(first, second)
        assertEquals(1, reads)
        assertEquals(PrayerLicenseStatus.LOCAL, assertNotNullPrayer(first, "hail-mary").licenseStatus)
    }

    /** 로컬 파일이 없거나(null) 읽다가 실패해도 번들 목록만으로 동작한다. */
    @Test
    fun repositoryFallsBackToTheCatalogWhenTheLocalFileIsMissingOrUnreadable() = runTest {
        // when
        val missing = PrayerRepository(readLocal = { null }).load()
        val failing = PrayerRepository(readLocal = { error("읽을 수 없어요") }).load()

        // then
        listOf(missing, failing).forEach { result ->
            assertEquals(catalog.prayers, result.prayers)
        }
    }

    /** 취소 신호는 삼키지 않고 그대로 전달한다. */
    @Test
    fun repositoryDoesNotSwallowCancellation() = runTest {
        // given
        val repository = PrayerRepository(readLocal = { throw kotlinx.coroutines.CancellationException("취소") })

        // when & then
        assertFailsWith<kotlinx.coroutines.CancellationException> { repository.load() }
    }

    /** 본문은 줄 배열 `lines`로 받아 줄바꿈으로 잇는다. 빈 줄은 버리고, `text`와 함께 있으면 `lines`를 쓴다. */
    @Test
    fun linesArrayIsJoinedAndWinsOverText() {
        // given
        val json = """{ "prayers": [ { "id": "angelus", "blocks": [
            { "type": "versicle", "lines": [" 자리표시 첫 줄 ", "", "자리표시 둘째 줄"], "text": "쓰이지 않는 글" },
            { "type": "response", "lines": [] }
        ] } ] }"""

        // when
        val blocks = parseLocalPrayerBlocks(json).getValue("angelus")

        // then
        assertEquals(listOf(PrayerBlock(PrayerBlockType.VERSICLE, "자리표시 첫 줄\n자리표시 둘째 줄")), blocks)
    }

    /** 사제·주송자 부분은 `leader`이고, 옛 형식의 `sign`도 같은 종류로 읽는다. */
    @Test
    fun leaderAndLegacySignAreTheSameType() {
        // given
        val json = """{ "prayers": [ { "id": "angelus", "blocks": [
            { "type": "leader", "lines": ["자리표시 주송"] },
            { "type": "sign", "text": "자리표시 옛 형식" }
        ] } ] }"""

        // when
        val blocks = parseLocalPrayerBlocks(json).getValue("angelus")

        // then
        assertEquals(listOf(PrayerBlockType.LEADER, PrayerBlockType.LEADER), blocks.map { it.type })
    }

    private fun assertNotNullPrayer(catalog: PrayerCatalog, id: String): Prayer =
        catalog.find(id) ?: error("기도 $id 가 없어요")
}
