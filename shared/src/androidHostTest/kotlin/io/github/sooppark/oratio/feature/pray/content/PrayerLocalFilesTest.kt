package io.github.sooppark.oratio.feature.pray.content

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 저장소 파일(템플릿, `.gitignore`)이 로컬 기도문 규칙과 맞는지 JVM에서 확인한다. 테스트 작업 디렉터리는
 * 이 모듈(`shared/`)이다. 공식 기도문이 저장소에 들어가지 않게 막는 마지막 안전장치이기도 하다.
 */
class PrayerLocalFilesTest {

    private val template = File("../content/prayers.local.template.json")

    /** 템플릿에는 번들 목록의 모든 id가 있고, 본문 칸은 모두 비어 있다. */
    @Test
    fun templateListsEveryCatalogIdWithEmptyText() {
        // given
        val text = template.readText()

        // when
        val parsed = parseLocalPrayerBlocks(text)
        val ids = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toList()

        // then
        assertEquals(parsePrayerCatalog(PRAYER_CATALOG_JSON).prayers.map { it.id }, ids)
        assertTrue(parsed.isEmpty(), "템플릿을 그대로 복사해도 합쳐지는 본문이 없어야 한다")
        assertTrue(Regex("\"text\"\\s*:\\s*\"[^\"]").findAll(text).none(), "템플릿의 text는 모두 비어 있다")
    }

    /** 로컬 파일 경로는 `.gitignore`에 올라 있다. */
    @Test
    fun localFileIsGitIgnored() {
        // given
        val ignore = File("../.gitignore").readLines().map { it.trim() }

        // when & then
        assertTrue("shared/src/commonMain/composeResources/files/prayers.local.json" in ignore)
        assertEquals("files/prayers.local.json", LOCAL_PRAYERS_RESOURCE_PATH)
    }
}
