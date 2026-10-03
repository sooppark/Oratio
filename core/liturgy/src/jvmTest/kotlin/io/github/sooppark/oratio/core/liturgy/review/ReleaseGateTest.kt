package io.github.sooppark.oratio.core.liturgy.review

import io.github.sooppark.oratio.core.liturgy.ko.Review
import kotlin.test.Test
import kotlin.test.fail

/**
 * Release gate (design §8.9): `./gradlew :core:liturgy:jvmTest -Poratio.releaseGate=true` fails while any shipped
 * Korean name, title template or label is not compared with the 매일미사 by a person, or while a 2026/2027 CBCK fixture
 * still says "not yet compared". Without the flag the checks are skipped (development and beta builds show drafts).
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
                .filter { (_, line) -> "not yet compared" in line && Regex("DailyMissa/202[67]").containsMatchIn(line) }
                .map { (i, _) -> "${file.name}:${i + 1}" }
        }.toList()
        if (open.isNotEmpty()) fail("${open.size} CBCK fixtures for 2026/2027 are not compared: ${open.take(10)} …")
    }
}
