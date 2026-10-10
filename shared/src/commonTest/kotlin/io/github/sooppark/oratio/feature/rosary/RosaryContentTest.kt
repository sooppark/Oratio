package io.github.sooppark.oratio.feature.rosary

import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 내장된 순서(docs/02 §8-3, 영적 지도자 검토용 초안, docs/02 §8-3 임시 규칙 P1–P5)와
 * 콘텐츠 형식의 규칙. 기댓값은 JSON이 아니라 실제 묵주에서 가져왔다. 십자가, 큰 알, 작은 알 3개,
 * 그다음 5 × (큰 알 + 작은 알 10개), 마지막으로 마침 단계이다.
 */
class RosaryContentTest {
    private val order = RosaryContent.order

    @Test
    fun bundledOrderHas61StepsInSevenSections() {
        // when & then
        assertEquals(61, order.steps.size)
        assertEquals(listOf(5, 11, 11, 11, 11, 11, 1), (0 until RosarySection.COUNT).map { order.sectionSize(it) })
        assertEquals(listOf(0, 5, 16, 27, 38, 49, 60), (0 until RosarySection.COUNT).map { order.sectionStart(it) })
        order.steps.forEachIndexed { index, step ->
            assertEquals(index, step.index)
            assertTrue(step.prayerTitles.isNotEmpty(), "step $index has no prayer")
            assertEquals(step.prayerIds.size, step.prayerTitles.size)
        }
    }

    @Test
    fun everyDecadeIsLordsPrayerTenHailMarysThenGloryBeAndFatimaPrayer() {
        // when & then
        RosarySection.DECADES.forEach { decade ->
            val steps = order.steps.filter { it.section == decade }
            assertEquals(BeadKind.LARGE, steps[0].kind)
            assertEquals(listOf("주님의 기도"), steps[0].prayerTitles)
            assertEquals((1..10).toList(), steps.drop(1).map { it.smallNumber })
            assertTrue(steps.drop(1).all { it.kind == BeadKind.SMALL })
            steps.subList(1, 10).forEach { assertEquals(listOf("hail-mary"), it.prayerIds) }
            assertEquals(listOf("hail-mary", "glory-be", "fatima-prayer"), steps[10].prayerIds)
            assertEquals(listOf("성모송", "영광송", "구원을 비는 기도"), steps[10].prayerTitles)
        }
        // 도입에 3개 + 단에 50개.
        assertEquals(53, order.steps.count { "hail-mary" in it.prayerIds })
    }

    @Test
    fun openingAndClosingFollowTheDraftOrder() {
        // when
        val opening = order.steps.filter { it.section == RosarySection.OPENING }
        val closing = order.steps.last()

        // then
        assertEquals(listOf(BeadKind.CROSS, BeadKind.LARGE, BeadKind.SMALL, BeadKind.SMALL, BeadKind.SMALL), opening.map { it.kind })
        assertEquals(listOf("성호경", "사도신경"), opening[0].prayerTitles)
        assertEquals(listOf("주님의 기도"), opening[1].prayerTitles)
        assertEquals(listOf(null, null, 1, 2, 3), opening.map { it.smallNumber })
        assertEquals(listOf("성모송", "영광송"), opening[4].prayerTitles)
        // 구원을 비는 기도는 단에만 속한다(P1).
        assertFalse(opening.any { "fatima-prayer" in it.prayerIds })
        assertEquals(BeadKind.END, closing.kind)
        assertEquals(RosarySection.CLOSING, closing.section)
        assertEquals(listOf("성모 찬송", "묵주기도를 마치는 기도", "성호경"), closing.prayerTitles)

        assertEquals(
            listOf(OrderItem("성호경", 1), OrderItem("사도신경", 1), OrderItem("주님의 기도", 1), OrderItem("성모송", 3), OrderItem("영광송", 1)),
            order.summary.opening,
        )
        assertEquals(
            listOf(OrderItem("주님의 기도", 1), OrderItem("성모송", 10), OrderItem("영광송", 1), OrderItem("구원을 비는 기도", 1)),
            order.summary.decade,
        )
    }

    @Test
    fun bundledContentHasNoPrayerText() {
        // when & then
        assertFalse("\"text\"" in ROSARY_ORDER_JSON)
        val document = decodeRosaryOrderDocument(ROSARY_ORDER_JSON)
        assertTrue(document.prayers.all { it.blocks.isEmpty() })
        assertEquals(
            listOf("성호경", "사도신경", "주님의 기도", "성모송", "영광송", "구원을 비는 기도", "성모 찬송", "묵주기도를 마치는 기도"),
            document.prayers.map { it.title },
        )
        // 이름만 둔다. 이보다 긴 제목은 기도문 인용처럼 보이기 시작한다.
        document.prayers.forEach { assertTrue(it.title.length <= 20, it.title) }
    }

    @Test
    fun bundledContentIsADraftWithPlaceholderLicence() {
        // when
        val document = decodeRosaryOrderDocument(ROSARY_ORDER_JSON)

        // then
        assertEquals(1, document.schemaVersion)
        assertEquals("rosary-order", document.category)
        assertEquals("ko-KR", document.locale)
        assertEquals(LicenseStatus.PLACEHOLDER, document.licenseStatus)
        assertFalse(document.copyAllowed)
        assertEquals(ReviewStatus.DRAFT, document.reviewStatus)
        assertTrue(document.prayers.all { it.licenseStatus == LicenseStatus.PENDING })
        assertNull(document.source)
        assertNull(document.copyright)
    }

    @Test
    fun beadlessPrayersJoinThePreviousBead() {
        // when
        val parsed = parseRosaryOrder(
            fixture(
                opening = """{ "bead": "cross", "prayers": ["a"] }, { "bead": "none", "prayers": ["b", "c"] }""",
                decade = """{ "bead": "small", "prayers": ["a"], "repeat": 2 }, { "bead": "none", "prayers": ["b"] }""",
                closing = """{ "bead": "end", "prayers": ["c"] }""",
            ),
        )

        // then
        assertEquals(1 + 5 * 2 + 1, parsed.steps.size)
        assertEquals(listOf("a", "b", "c"), parsed.steps[0].prayerIds)
        assertEquals(listOf("가", "나", "다"), parsed.steps[0].prayerTitles)
        assertEquals(listOf("a"), parsed.steps[1].prayerIds)
        assertEquals(listOf("a", "b"), parsed.steps[2].prayerIds)
        assertEquals(listOf(1, 2), parsed.steps.filter { it.section == 1 }.map { it.smallNumber })
        assertEquals(listOf(OrderItem("가", 1), OrderItem("나", 1), OrderItem("다", 1)), parsed.summary.opening)
    }

    @Test
    fun malformedContentIsRejected() {
        // when & then
        // fixture 자체는 올바르므로 아래 경우는 각자의 이유로만 실패한다.
        parseRosaryOrder(fixture())

        // given
        val unknownId = fixture(decade = """{ "bead": "small", "prayers": ["hail-mary"], "repeat": 10 }""")

        // when & then
        assertEquals("unknown prayer id 'hail-mary'", assertFailsWith<IllegalArgumentException> { parseRosaryOrder(unknownId) }.message)

        // given
        val textWithoutApproval = fixture(blocksOfA = """[{ "type": "body", "text": "자리표시" }]""")

        // when & then
        assertFailsWith<IllegalArgumentException> { parseRosaryOrder(textWithoutApproval) }
        // 같은 블록도 기도문이 승인되면 받아들여진다.
        parseRosaryOrder(fixture(licenceOfA = "approved", blocksOfA = """[{ "type": "body", "text": "자리표시" }]"""))

        assertFailsWith<IllegalArgumentException> { parseRosaryOrder(fixture(decades = 4)) }
        assertFailsWith<IllegalArgumentException> {
            parseRosaryOrder(fixture(decade = """{ "bead": "small", "prayers": ["a"], "repeat": 0 }"""))
        }
        assertFailsWith<IllegalArgumentException> {
            parseRosaryOrder(fixture(closing = """{ "bead": "none", "prayers": ["c"] }"""))
        }
        // 키는 엄격하게 본다. 철자가 틀린 필드는 조용히 버려지지 않고 오류가 된다.
        assertFailsWith<SerializationException> {
            parseRosaryOrder(fixture(closing = """{ "bead": "end", "prayers": ["c"], "repaet": 2 }"""))
        }
    }

    /** 기도문 a/b/c(가/나/다)가 있는 작고 올바른 순서. 인자마다 한 부분씩 바꾼다. */
    private fun fixture(
        opening: String = """{ "bead": "cross", "prayers": ["a"] }""",
        decade: String = """{ "bead": "large", "prayers": ["b"] }""",
        decades: Int = 5,
        closing: String = """{ "bead": "end", "prayers": ["c"] }""",
        licenceOfA: String = "pending",
        blocksOfA: String = "[]",
    ): String = """
        {
          "schemaVersion": 1, "id": "fixture", "title": "시험", "category": "rosary-order", "locale": "ko-KR",
          "licenseStatus": "placeholder", "copyAllowed": false, "reviewStatus": "draft",
          "prayers": [
            { "id": "a", "title": "가", "licenseStatus": "$licenceOfA", "blocks": $blocksOfA },
            { "id": "b", "title": "나", "licenseStatus": "pending", "blocks": [] },
            { "id": "c", "title": "다", "licenseStatus": "pending", "blocks": [] }
          ],
          "order": { "opening": [$opening], "decade": [$decade], "decades": $decades, "closing": [$closing] },
          "source": null, "copyright": null
        }
    """.trimIndent()
}
