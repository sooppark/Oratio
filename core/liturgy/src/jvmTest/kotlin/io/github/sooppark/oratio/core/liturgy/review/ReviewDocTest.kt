package io.github.sooppark.oratio.core.liturgy.review

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Keeps the generated tables of docs/07 in sync with the catalog and the Korean names (design §8.8).
 * Update: `./gradlew :core:liturgy:jvmTest -Poratio.updateReviewDoc=true`.
 */
class ReviewDocTest {

    @Test
    fun generatedSectionOfDocs07IsUpToDate() {
        val doc = repoFile("docs/07-liturgical-calendar-review.md")
        val content = doc.readText()
        val begin = content.indexOf(ReviewDocGenerator.BEGIN)
        val end = content.indexOf(ReviewDocGenerator.END)
        if (begin < 0 || end < begin) fail("docs/07 lacks the ${ReviewDocGenerator.BEGIN} / ${ReviewDocGenerator.END} markers")
        val current = content.substring(begin, end + ReviewDocGenerator.END.length) + "\n"
        val generated = ReviewDocGenerator.generate()
        if (current == generated) return
        if (System.getProperty("oratio.updateReviewDoc") == "true") {
            doc.writeText(content.substring(0, begin) + generated + content.substring(end + ReviewDocGenerator.END.length + 1))
            println("docs/07 updated")
            return
        }
        assertEquals(generated, current, "docs/07 is stale: run ./gradlew :core:liturgy:jvmTest -Poratio.updateReviewDoc=true")
    }

    @Test
    fun everyShippedRowIsMarkedForReviewUntilCompared() {
        val generated = ReviewDocGenerator.generate()
        val unreviewed = ReviewDocGenerator.shippedStrings().count { it.second !is io.github.sooppark.oratio.core.liturgy.ko.Review.Compared }
        assertTrue(unreviewed == 0 || generated.contains("감수 필요"), "rows not compared must say 감수 필요")
    }

    @Test
    fun engineFilesNeverImportTheKoreanPackage() {
        // design §0: the engine does not depend on ko (split to a module when a second locale arrives).
        val main = repoFile("core/liturgy/src/commonMain/kotlin/io/github/sooppark/oratio/core/liturgy")
        val offenders = main.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && "/ko/" !in it.invariantSeparatorsPath }
            .filter { file -> file.readLines().any { it.startsWith("import io.github.sooppark.oratio.core.liturgy.ko") } }
            .map { it.name }.toList()
        assertEquals(emptyList(), offenders)
    }

    companion object {
        fun repoFile(path: String): File {
            val root = System.getProperty("oratio.repoRoot") ?: fail("oratio.repoRoot is not set (see core/liturgy/build.gradle.kts)")
            return File(root, path)
        }
    }
}
