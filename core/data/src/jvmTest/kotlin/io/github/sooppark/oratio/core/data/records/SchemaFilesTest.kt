package io.github.sooppark.oratio.core.data.records

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 커밋된 Room 스키마(마이그레이션 기준선)를 테스트의 v1 SQL과 견준다. 파일은 모듈 디렉터리(jvm 테스트
 * 태스크의 작업 디렉터리)에서 읽는다.
 */
class SchemaFilesTest {
    private val directory = File("schemas/io.github.sooppark.oratio.core.data.records.OratioDatabase")

    private fun schema(version: Int): String = File(directory, "$version.json").readText()

    /** 스키마 파일에 있는 [table]의 `createSql`이다. Room의 테이블 이름 자리표시자를 채운다. */
    private fun createSql(json: String, table: String): String {
        val entity = json.substringAfter("\"tableName\": \"$table\"")
        return entity.substringAfter("\"createSql\": \"").substringBefore("\",")
            .replace("\${TABLE_NAME}", table)
    }

    /** 마이그레이션 테스트의 v1 SQL이 스키마 1과 같다. */
    @Test
    fun migrationTestV1SqlMatchesSchema1() {
        // given
        val v1 = schema(1)

        // when & then
        assertTrue("\"version\": 1," in v1)
        assertTrue(SchemaV1.IDENTITY_HASH in v1)
        assertEquals(SchemaV1.CREATE_PRAYER_CHECK, createSql(v1, "prayer_check"))
        assertTrue(SchemaV1.CREATE_MASTER_TABLE in v1)
        assertTrue(SchemaV1.INSERT_IDENTITY in v1)
    }

    /** 스키마 2는 prayer_check를 스키마 1과 같게 유지한다. */
    @Test
    fun schema2KeepsPrayerCheckAsInSchema1() {
        // given
        val v1 = schema(1)
        val v2 = schema(2)

        // when & then
        assertTrue("\"version\": 2," in v2)
        assertEquals(createSql(v1, "prayer_check"), createSql(v2, "prayer_check"))
        listOf("novena", "novena_shift", "novena_day").forEach { table ->
            assertTrue("\"tableName\": \"$table\"" in v2, table)
        }
        assertTrue("ON DELETE CASCADE" in createSql(v2, "novena_day"))
        assertTrue("ON DELETE CASCADE" in createSql(v2, "novena_shift"))
    }
}
