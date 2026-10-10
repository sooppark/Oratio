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
 * 설치된 앱을 올리는 경우를 검증한다. 이전 릴리스가 남긴 것처럼 v1 SQL로 직접 만든 버전 1 `oratio.db`가
 * Room v2에서 열리고, 오늘 체크를 모두 유지하며, 54일·9일기도 테이블이 생긴다.
 * 파일을 지우지 않고 자동 마이그레이션으로만 이뤄져야 한다. 실제 파일, jvm + iOS 시뮬레이터.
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

    /** 앱 버전 1이 쓴 그대로의 파일이다. 체크 세 개가 있고, 그중 하나는 이 버전이 무시하는 ID다. */
    private fun writeVersion1(path: String) = raw(path) { connection ->
        connection.execSQL(SchemaV1.CREATE_PRAYER_CHECK)
        connection.execSQL(SchemaV1.CREATE_MASTER_TABLE)
        connection.execSQL(SchemaV1.INSERT_IDENTITY)
        connection.execSQL("INSERT INTO prayer_check VALUES ('2026-10-02', 'angelus', 1000)")
        connection.execSQL("INSERT INTO prayer_check VALUES ('2026-10-03', 'rosary', 2000)")
        connection.execSQL("INSERT INTO prayer_check VALUES ('2026-10-03', 'novena:legacy', 3000)")
        connection.execSQL("PRAGMA user_version = 1")
    }

    /** 버전 1 파일이 열려도 체크가 그대로 남는다. */
    @Test
    fun version1FileOpensWithChecksIntact() = runTest {
        // given
        val path = path("oratio.db")
        writeVersion1(path)

        // when
        val database = fileOratioDatabase(path)
        val records = RoomPrayerRecordRepository(database.prayerCheckDao())

        // then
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

    /** 마이그레이션한 스키마는 새로 설치한 것과 같다. */
    @Test
    fun migratedSchemaMatchesAFreshInstall() = runTest {
        // given
        val migrated = path("migrated.db")
        writeVersion1(migrated)

        // when
        fileOratioDatabase(migrated).apply { prayerCheckDao().itemsOn("2026-10-03").first() }.close()
        val fresh = path("fresh.db")
        fileOratioDatabase(fresh).apply { prayerCheckDao().itemsOn("2026-10-03").first() }.close()

        // then
        val schema = "SELECT type, name, tbl_name, sql FROM sqlite_master " +
            "WHERE name NOT IN ('room_master_table', 'sqlite_sequence') ORDER BY name"
        val migratedSchema = raw(migrated) { it.rows(schema) }
        assertEquals(raw(fresh) { it.rows(schema) }, migratedSchema)
        assertEquals(
            listOf("novena", "novena_day", "novena_shift", "prayer_check"),
            migratedSchema.filter { it[0] == "table" }.map { it[1] },
        )
    }

    /** 마이그레이션한 데이터베이스에 기도를 저장할 수 있다. */
    @Test
    fun migratedDatabaseStoresNovenas() = runTest {
        // given
        val path = path("oratio.db")
        writeVersion1(path)
        val database = fileOratioDatabase(path)
        val novenas = RoomNovenaRepository(database.novenaDao())

        // when
        val id = assertIs<CreateResult.Created>(
            novenas.create(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY), LocalDate(2026, 7, 3)),
        ).id
        assertTrue(novenas.markPrayed(id, 1, LocalDate(2026, 7, 3), RecordKind.ON_DAY))
        assertTrue(novenas.continueMissed(id, LocalDate(2026, 7, 6)))

        // then
        assertEquals(LocalDate(2026, 8, 27), novenas.novena(id).first()?.endDate)

        // when
        novenas.delete(id)
        database.close()

        // then
        raw(path) { connection ->
            // 마이그레이션한 파일에서도 외래 키가 연쇄 삭제되고, 오늘 체크는 건드리지 않는다.
            assertEquals(listOf(0L, 0L, 0L), listOf("novena", "novena_day", "novena_shift").map { connection.longs("SELECT COUNT(*) FROM $it").single() })
            assertEquals(listOf(3L), connection.longs("SELECT COUNT(*) FROM prayer_check"))
        }
    }
}
