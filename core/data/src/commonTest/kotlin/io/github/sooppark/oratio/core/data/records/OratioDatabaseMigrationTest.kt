package io.github.sooppark.oratio.core.data.records

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.github.sooppark.oratio.core.data.novena.CreateResult
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.novena.RoomNovenaRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Upgrading an installed app: a version-1 `oratio.db` (built by hand with the v1 SQL, as the
 * previous release left it) opens with Room v2, keeps every 오늘 check and gains the 54일·9일기도
 * tables — through the automatic migration, never by wiping the file. Real files, jvm + iOS simulator.
 */
class OratioDatabaseMigrationTest {
    private val fileSystem = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "oratio-migration-${Random.nextLong().toULong()}"

    init {
        fileSystem.createDirectories(directory)
    }

    @AfterTest
    fun deleteDirectory() = fileSystem.deleteRecursively(directory)

    private fun path(name: String): String = (directory / name).toString()

    private fun <T> raw(path: String, block: (SQLiteConnection) -> T): T {
        val connection = BundledSQLiteDriver().open(path)
        try {
            return block(connection)
        } finally {
            connection.close()
        }
    }

    private fun SQLiteConnection.longs(sql: String): List<Long> = prepare(sql).use { statement ->
        buildList { while (statement.step()) add(statement.getLong(0)) }
    }

    private fun SQLiteConnection.rows(sql: String): List<List<String?>> = prepare(sql).use { statement ->
        buildList {
            while (statement.step()) {
                add((0 until statement.getColumnCount()).map { if (statement.isNull(it)) null else statement.getText(it) })
            }
        }
    }

    /** A file exactly as app version 1 wrote it, with three checks (one with an id this version ignores). */
    private fun writeVersion1(path: String) = raw(path) { connection ->
        connection.execSQL(SchemaV1.CREATE_PRAYER_CHECK)
        connection.execSQL(SchemaV1.CREATE_MASTER_TABLE)
        connection.execSQL(SchemaV1.INSERT_IDENTITY)
        connection.execSQL("INSERT INTO prayer_check VALUES ('2026-10-02', 'angelus', 1000)")
        connection.execSQL("INSERT INTO prayer_check VALUES ('2026-10-03', 'rosary', 2000)")
        connection.execSQL("INSERT INTO prayer_check VALUES ('2026-10-03', 'novena:legacy', 3000)")
        connection.execSQL("PRAGMA user_version = 1")
    }

    @Test
    fun version1FileOpensWithChecksIntact() = runTest {
        val path = path("oratio.db")
        writeVersion1(path)

        val database = fileOratioDatabase(path)
        val records = RoomPrayerRecordRepository(database.prayerCheckDao())
        assertEquals(setOf(ChecklistItem.ANGELUS), records.completedOn(LocalDate(2026, 10, 2)).first())
        assertEquals(setOf(ChecklistItem.ROSARY), records.completedOn(LocalDate(2026, 10, 3)).first())
        assertEquals(setOf("rosary", "novena:legacy"), database.prayerCheckDao().itemsOn("2026-10-03").first().toSet())
        database.close()

        raw(path) { connection ->
            assertEquals(listOf(2L), connection.longs("PRAGMA user_version"))
            assertEquals(listOf(3L), connection.longs("SELECT COUNT(*) FROM prayer_check"))
            assertEquals(listOf(0L), connection.longs("SELECT COUNT(*) FROM novena"))
        }
    }

    @Test
    fun migratedSchemaMatchesAFreshInstall() = runTest {
        val migrated = path("migrated.db")
        writeVersion1(migrated)
        fileOratioDatabase(migrated).apply { prayerCheckDao().itemsOn("2026-10-03").first() }.close()
        val fresh = path("fresh.db")
        fileOratioDatabase(fresh).apply { prayerCheckDao().itemsOn("2026-10-03").first() }.close()

        val schema = "SELECT type, name, tbl_name, sql FROM sqlite_master " +
            "WHERE name NOT IN ('room_master_table', 'sqlite_sequence') ORDER BY name"
        val migratedSchema = raw(migrated) { it.rows(schema) }
        assertEquals(raw(fresh) { it.rows(schema) }, migratedSchema)
        assertEquals(
            listOf("novena", "novena_day", "novena_shift", "prayer_check"),
            migratedSchema.filter { it[0] == "table" }.map { it[1] },
        )
    }

    @Test
    fun migratedDatabaseStoresNovenas() = runTest {
        val path = path("oratio.db")
        writeVersion1(path)
        val database = fileOratioDatabase(path)
        val novenas = RoomNovenaRepository(database.novenaDao())

        val id = assertIs<CreateResult.Created>(
            novenas.create(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY), LocalDate(2026, 7, 3)),
        ).id
        assertTrue(novenas.markPrayed(id, 1, LocalDate(2026, 7, 3), RecordKind.ON_DAY))
        assertTrue(novenas.continueMissed(id, LocalDate(2026, 7, 6)))
        assertEquals(LocalDate(2026, 8, 27), novenas.novena(id).first()?.endDate)

        novenas.delete(id)
        database.close()
        raw(path) { connection ->
            // Foreign keys cascade on the migrated file too; 오늘 checks are untouched.
            assertEquals(listOf(0L, 0L, 0L), listOf("novena", "novena_day", "novena_shift").map { connection.longs("SELECT COUNT(*) FROM $it").single() })
            assertEquals(listOf(3L), connection.longs("SELECT COUNT(*) FROM prayer_check"))
        }
    }
}
