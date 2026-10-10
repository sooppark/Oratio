package io.github.sooppark.oratio.core.liturgy.review

import io.github.sooppark.oratio.core.liturgy.ko.Review
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * 릴리스 관문(설계 §8.9): `./gradlew :core:liturgy:jvmTest -Poratio.releaseGate=true`는 출시하는 한국어 이름·제목 형식·
 * 어휘 중 사람이 매일미사와 대조하지 않은 것이 있거나, 테스트에 2026/2027 CBCK 링크(날짜 쪽 `DailyMissa/yyyymmdd`
 * 또는 연도 쪽 `Liturgy/yyyy`)와 함께 "not yet compared"가 남아 있으면 실패한다.
 * 플래그가 없으면 검사를 건너뛴다(개발·베타 빌드는 초안을 보여 준다).
 */
class ReleaseGateTest {

    private val enabled = System.getProperty("oratio.releaseGate") == "true"

    /** 출시하는 한국어 문자열이 모두 대조를 마쳤다(관문이 켜졌을 때만 검사한다). */
    @Test
    fun everyShippedKoreanStringIsCompared() {
        if (!enabled) return

        // when
        val open = ReviewDocGenerator.shippedStrings().filter { it.second !is Review.Compared }

        // then
        if (open.isNotEmpty()) {
            fail("${open.size} Korean strings are not compared (docs/07): ${open.take(10).joinToString { it.first }} …")
        }
    }

    /** 2026/2027 CBCK 사례에 "not yet compared"가 남아 있지 않다(관문이 켜졌을 때만 검사한다). */
    @Test
    fun no2026Or2027CbckFixtureIsLeftUncompared() {
        if (!enabled) return

        // given
        val tests = ReviewDocTest.repoFile("core/liturgy/src/commonTest/kotlin")

        // when
        val open = tests.walkTopDown().filter { it.isFile && it.extension == "kt" }.flatMap { file ->
            file.readLines().withIndex()
                .filter { (_, line) -> isUncompared2026Or2027CbckReference(line) }
                .map { (i, _) -> "${file.name}:${i + 1}" }
        }.toList()

        // then
        if (open.isNotEmpty()) fail("${open.size} CBCK fixtures for 2026/2027 are not compared: ${open.take(10)} …")
    }

    /** 관문이 2026/2027의 두 CBCK 링크 형식을 모두 잡는다. */
    @Test
    fun gateMatchesBothCbckLinkFormsOf2026And2027() {
        // 플래그 없이도 돌아서 관문의 범위가 계속 검증된다(DailyMissa만 보는 패턴이 Liturgy/2026을 놓친 적이 있다).
        // when & then
        assertTrue(isUncompared2026Or2027CbckReference("// https://missa.cbck.or.kr/DailyMissa/20260104, not yet compared"))
        assertTrue(isUncompared2026Or2027CbckReference("// https://missa.cbck.or.kr/DailyMissa/20271213, not yet compared"))
        assertTrue(isUncompared2026Or2027CbckReference("// research ③, https://missa.cbck.or.kr/Liturgy/2026, not yet compared"))
        assertTrue(isUncompared2026Or2027CbckReference("// https://missa.cbck.or.kr/Liturgy/2027, not yet compared"))
        assertFalse(isUncompared2026Or2027CbckReference("// https://missa.cbck.or.kr/DailyMissa/20260104, compared 2026-11-02"))
        assertFalse(isUncompared2026Or2027CbckReference("// https://missa.cbck.or.kr/DailyMissa/20241209, not yet compared"))
        assertFalse(isUncompared2026Or2027CbckReference("// https://missa.cbck.or.kr/Liturgy/2025, not yet compared"))
        assertFalse(isUncompared2026Or2027CbckReference("// replace \"not yet compared\" with \"compared YYYY-MM-DD\" when done."))
    }

    private companion object {
        val CBCK_2026_OR_2027 = Regex("""missa\.cbck\.or\.kr/(DailyMissa/202[67]\d{4}|Liturgy/202[67])\b""")

        fun isUncompared2026Or2027CbckReference(line: String): Boolean =
            "not yet compared" in line && CBCK_2026_OR_2027.containsMatchIn(line)
    }
}
