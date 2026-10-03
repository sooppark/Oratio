package io.github.sooppark.oratio.core.liturgy.review

import io.github.sooppark.oratio.core.liturgy.ko.Review
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Release gate (design §8.9): `./gradlew :core:liturgy:jvmTest -Poratio.releaseGate=true` fails while any shipped
 * Korean name, title template or label is not compared with the 매일미사 by a person, or while a test still says
 * "not yet compared" next to a 2026/2027 CBCK link (a day page `DailyMissa/yyyymmdd` or the year page `Liturgy/yyyy`).
 * Without the flag the checks are skipped (development and beta builds show drafts).
 */
class ReleaseGateTest {

    private val enabled = System.getProperty("oratio.releaseGate") == "true"

    @Test
    fun everyShippedKoreanStringIsCompared() {
        if (!enabled) return
        val open = ReviewDocGenerator.shippedStrings().filter { it.second !is Review.Compared }
        if (open.isNotEmpty()) {
            fail("${open.size} Korean strings are not compared (docs/07): ${open.take(10).joinToString { it.first }} …")
        }
    }

    @Test
    fun no2026Or2027CbckFixtureIsLeftUncompared() {
        if (!enabled) return
        val tests = ReviewDocTest.repoFile("core/liturgy/src/commonTest/kotlin")
        val open = tests.walkTopDown().filter { it.isFile && it.extension == "kt" }.flatMap { file ->
            file.readLines().withIndex()
                .filter { (_, line) -> isUncompared2026Or2027CbckReference(line) }
                .map { (i, _) -> "${file.name}:${i + 1}" }
        }.toList()
        if (open.isNotEmpty()) fail("${open.size} CBCK fixtures for 2026/2027 are not compared: ${open.take(10)} …")
    }

    @Test
    fun gateMatchesBothCbckLinkFormsOf2026And2027() {
        // Runs without the flag, so the gate's scope stays tested (a DailyMissa-only pattern once missed Liturgy/2026).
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
