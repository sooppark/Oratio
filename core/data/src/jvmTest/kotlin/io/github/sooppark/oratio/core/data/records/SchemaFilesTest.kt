package io.github.sooppark.oratio.core.data.records

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The committed Room schemas (the migration baseline) against the test's v1 SQL. Reads the files
 * from the module directory (the jvm test task's working directory).
 */
class SchemaFilesTest {
    private val directory = File("schemas/io.github.sooppark.oratio.core.data.records.OratioDatabase")

    private fun schema(version: Int): String = File(directory, "$version.json").readText()

    /** The `createSql` of [table] in a schema file, with Room's table-name placeholder filled in. */
    private fun createSql(json: String, table: String): String {
        val entity = json.substringAfter("\"tableName\": \"$table\"")
        return entity.substringAfter("\"createSql\": \"").substringBefore("\",")
            .replace("\${TABLE_NAME}", table)
    }

    @Test
    fun migrationTestV1SqlMatchesSchema1() {
        val v1 = schema(1)
        assertTrue("\"version\": 1," in v1)
        assertTrue(SchemaV1.IDENTITY_HASH in v1)
        assertEquals(SchemaV1.CREATE_PRAYER_CHECK, createSql(v1, "prayer_check"))
        assertTrue(SchemaV1.CREATE_MASTER_TABLE in v1)
        assertTrue(SchemaV1.INSERT_IDENTITY in v1)
    }

    @Test
    fun schema2KeepsPrayerCheckAsInSchema1() {
        val v1 = schema(1)
        val v2 = schema(2)
        assertTrue("\"version\": 2," in v2)
        assertEquals(createSql(v1, "prayer_check"), createSql(v2, "prayer_check"))
        listOf("novena", "novena_shift", "novena_day").forEach { table ->
            assertTrue("\"tableName\": \"$table\"" in v2, table)
        }
        assertTrue("ON DELETE CASCADE" in createSql(v2, "novena_day"))
        assertTrue("ON DELETE CASCADE" in createSql(v2, "novena_shift"))
    }
}
