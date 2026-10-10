package io.github.sooppark.oratio.core.liturgy.review

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * docs/07의 생성 표가 카탈로그·한국어 이름과 어긋나지 않게 맞춘다(설계 §8.8).
 * 갱신: `./gradlew :core:liturgy:jvmTest -Poratio.updateReviewDoc=true`.
 */
class ReviewDocTest {

    /** docs/07의 생성 구간이 현재 생성기 출력과 같다. 갱신 속성이 켜져 있으면 문서를 다시 쓴다. */
    @Test
    fun generatedSectionOfDocs07IsUpToDate() {
        // given
        val doc = repoFile("docs/07-liturgical-calendar-review.md")
        val content = doc.readText()
        val begin = content.indexOf(ReviewDocGenerator.BEGIN)
        val end = content.indexOf(ReviewDocGenerator.END)
        if (begin < 0 || end < begin) fail("docs/07 lacks the ${ReviewDocGenerator.BEGIN} / ${ReviewDocGenerator.END} markers")
        val current = content.substring(begin, end + ReviewDocGenerator.END.length) + "\n"

        // when
        val generated = ReviewDocGenerator.generate()

        // then
        if (current == generated) return
        if (System.getProperty("oratio.updateReviewDoc") == "true") {
            doc.writeText(content.substring(0, begin) + generated + content.substring(end + ReviewDocGenerator.END.length + 1))
            println("docs/07 updated")
            return
        }
        assertEquals(generated, current, "docs/07 is stale: run ./gradlew :core:liturgy:jvmTest -Poratio.updateReviewDoc=true")
    }

    /** 대조하지 않은 행은 모두 "감수 필요"로 표시된다. */
    @Test
    fun everyShippedRowIsMarkedForReviewUntilCompared() {
        // when
        val generated = ReviewDocGenerator.generate()
        val unreviewed = ReviewDocGenerator.shippedStrings().count { it.second !is io.github.sooppark.oratio.core.liturgy.ko.Review.Compared }

        // then
        assertTrue(unreviewed == 0 || generated.contains("감수 필요"), "rows not compared must say 감수 필요")
    }

    /** 엔진 파일은 한국어(ko) 패키지를 가져오지 않는다. */
    @Test
    fun engineFilesNeverImportTheKoreanPackage() {
        // 설계 §0: 엔진은 ko에 의존하지 않는다(두 번째 로캘이 생기면 모듈로 나눈다).
        // given
        val main = repoFile("core/liturgy/src/commonMain/kotlin/io/github/sooppark/oratio/core/liturgy")

        // when
        val offenders = main.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && "/ko/" !in it.invariantSeparatorsPath }
            .filter { file -> file.readLines().any { it.startsWith("import io.github.sooppark.oratio.core.liturgy.ko") } }
            .map { it.name }.toList()

        // then
        assertEquals(emptyList(), offenders)
    }

    companion object {
        fun repoFile(path: String): File {
            val root = System.getProperty("oratio.repoRoot") ?: fail("oratio.repoRoot is not set (see core/liturgy/build.gradle.kts)")
            return File(root, path)
        }
    }
}
