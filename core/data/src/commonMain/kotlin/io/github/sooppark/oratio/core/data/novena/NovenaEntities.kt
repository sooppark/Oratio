package io.github.sooppark.oratio.core.data.novena

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/*
 * Room schema v2 (docs/04 §6-2): one row per novena, its 이어 가기 shifts and its prayed days.
 * Plain text and integer columns, no type converters (same style as `prayer_check`): dates are
 * ISO `yyyy-MM-dd`, kinds are storage ids, times are epoch milliseconds. Shifts and days are
 * deleted with their novena (ON DELETE CASCADE; Room turns foreign keys on when it opens the file).
 */

/**
 * @property id never reused (AUTOINCREMENT), so F5 can build stable notification ids from it.
 * @property startDate day 1 before any shift.
 * @property reminderMinutes F5 hook: local minute of the day, null = no reminder. F3 never writes it.
 * @property archivedAtMs null = not archived. Archiving is one-way in P0 (review N2).
 */
@Entity(tableName = "novena")
internal data class NovenaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "mystery_cycle") val mysteryCycle: String,
    @ColumnInfo(name = "imported_through") val importedThrough: Int,
    @ColumnInfo(name = "intention") val intention: String?,
    @ColumnInfo(name = "reminder_minutes") val reminderMinutes: Int?,
    @ColumnInfo(name = "missed_ack_through") val missedAckThrough: Int,
    @ColumnInfo(name = "archived_at_ms") val archivedAtMs: Long?,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

/** One 이어 가기: from [seq] on, day [fromDay] falls on [newDate]. */
@Entity(
    tableName = "novena_shift",
    primaryKeys = ["novena_id", "seq"],
    foreignKeys = [
        ForeignKey(entity = NovenaEntity::class, parentColumns = ["id"], childColumns = ["novena_id"], onDelete = ForeignKey.CASCADE),
    ],
)
internal data class NovenaShiftEntity(
    @ColumnInfo(name = "novena_id") val novenaId: Long,
    @ColumnInfo(name = "seq") val seq: Int,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    @ColumnInfo(name = "new_date") val newDate: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

/** One prayed day. [kind] is "on_day" or "makeup"; [prayedOn] the prayer day it was prayed. */
@Entity(
    tableName = "novena_day",
    primaryKeys = ["novena_id", "day"],
    foreignKeys = [
        ForeignKey(entity = NovenaEntity::class, parentColumns = ["id"], childColumns = ["novena_id"], onDelete = ForeignKey.CASCADE),
    ],
)
internal data class NovenaDayEntity(
    @ColumnInfo(name = "novena_id") val novenaId: Long,
    @ColumnInfo(name = "day") val day: Int,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "prayed_on") val prayedOn: String,
    @ColumnInfo(name = "checked_at_ms") val checkedAtMs: Long,
)

/** A novena row with its shifts and days, read in one transaction. */
internal data class NovenaWithDetails(
    @Embedded val novena: NovenaEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["novena_id"]) val shifts: List<NovenaShiftEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["novena_id"]) val days: List<NovenaDayEntity>,
)

@Dao
internal abstract class NovenaDao {
    @Transaction
    @Query("SELECT * FROM novena ORDER BY start_date, id")
    abstract fun observeAll(): Flow<List<NovenaWithDetails>>

    @Transaction
    @Query("SELECT * FROM novena WHERE id = :id")
    abstract fun observe(id: Long): Flow<NovenaWithDetails?>

    @Transaction
    @Query("SELECT * FROM novena WHERE id = :id")
    abstract suspend fun get(id: Long): NovenaWithDetails?

    @Insert
    abstract suspend fun insert(novena: NovenaEntity): Long

    @Upsert
    abstract suspend fun upsertDay(day: NovenaDayEntity)

    @Query("DELETE FROM novena_day WHERE novena_id = :id AND day = :day")
    abstract suspend fun deleteDay(id: Long, day: Int)

    @Query("SELECT * FROM novena_day WHERE novena_id = :id AND day = :day")
    abstract suspend fun day(id: Long, day: Int): NovenaDayEntity?

    @Insert
    abstract suspend fun insertShift(shift: NovenaShiftEntity)

    @Query("SELECT COALESCE(MAX(seq), 0) FROM novena_shift WHERE novena_id = :id")
    abstract suspend fun lastShiftSeq(id: Long): Int

    @Query("SELECT COUNT(*) FROM novena_shift WHERE novena_id = :id AND from_day = :fromDay AND new_date = :newDate")
    abstract suspend fun shiftsLike(id: Long, fromDay: Int, newDate: String): Int

    @Query("SELECT COUNT(*) FROM novena_day WHERE novena_id = :id AND day >= :fromDay AND day != :exceptDay")
    abstract suspend fun recordsFromExcept(id: Long, fromDay: Int, exceptDay: Int): Int

    /**
     * 이어 가기, atomically. Re-checks what the rules decided on a possibly older read — the same
     * shift is not there yet (a second tap), and no day from the shift's first day on has a record
     * except today's — then inserts [shift] with the next free `seq` (whatever [shift] says) and
     * moves today's record from [movedFrom] to the shift's first day. False, writing nothing, when
     * a check fails.
     */
    @Transaction
    open suspend fun applyContinue(shift: NovenaShiftEntity, movedFrom: Int?): Boolean {
        if (shiftsLike(shift.novenaId, shift.fromDay, shift.newDate) > 0) return false
        if (recordsFromExcept(shift.novenaId, shift.fromDay, movedFrom ?: NO_DAY) > 0) return false
        insertShift(shift.copy(seq = lastShiftSeq(shift.novenaId) + 1))
        if (movedFrom != null) {
            day(shift.novenaId, movedFrom)?.let { record ->
                deleteDay(shift.novenaId, movedFrom)
                upsertDay(record.copy(day = shift.fromDay))
            }
        }
        return true
    }

    @Query("UPDATE novena SET missed_ack_through = MAX(missed_ack_through, :day) WHERE id = :id")
    abstract suspend fun acknowledgeMissed(id: Long, day: Int)

    @Query("UPDATE novena SET intention = :text WHERE id = :id")
    abstract suspend fun setIntention(id: Long, text: String?)

    /** Archives [id] if it is not archived yet; returns the number of rows changed. */
    @Query("UPDATE novena SET archived_at_ms = :ms WHERE id = :id AND archived_at_ms IS NULL")
    abstract suspend fun archive(id: Long, ms: Long): Int

    @Query("DELETE FROM novena WHERE id = :id")
    abstract suspend fun delete(id: Long)
}

/** A day number no record has. */
private const val NO_DAY = -1
