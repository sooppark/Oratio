package com.soo.oratio.core.data.novena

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
 * Room 스키마 v2(docs/04 §6-2): 9일·54일기도마다 한 행, 그 이어 가기 이동, 기도한 날.
 * 일반 텍스트·정수 열만 쓰고 타입 변환기는 없다(`prayer_check`와 같은 방식). 날짜는 ISO `yyyy-MM-dd`,
 * 종류는 저장 id, 시각은 epoch 밀리초다. 이동과 날은 기도와 함께 지워진다(ON DELETE CASCADE.
 * Room이 파일을 열 때 외래 키를 켠다).
 */

/**
 * @property id 재사용하지 않는다(AUTOINCREMENT). F5가 이것으로 안정적인 알림 id를 만들 수 있다.
 * @property startDate 이동 전의 1일째 날짜.
 * @property reminderMinutes F5 훅: 하루 중 현지 분. null이면 알림 없음. F3은 쓰지 않는다.
 * @property archivedAtMs null이면 보관하지 않음. 보관은 P0에서 되돌릴 수 없다(review N2).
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

/** 이어 가기 한 번: [seq]부터 [fromDay]일째가 [newDate]에 놓인다. */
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

/** 기도한 하루. [kind]는 "on_day" 또는 "makeup", [prayedOn]은 기도한 기도일이다. */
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

/** 이동과 날이 딸린 9일·54일기도 행. 한 트랜잭션으로 읽는다. */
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
     * 이어 가기를 원자적으로 한다. 규칙이 더 오래된 읽기를 바탕으로 정한 것을 다시 확인한 뒤 — 같은 이동이
     * 아직 없고(두 번 탭), 이동 첫날부터 오늘 외에는 기록이 없다 — [shift]를 다음 빈 `seq`로 넣고([shift]가
     * 말하는 값과 상관없이) 오늘의 기록을 [movedFrom]에서 이동 첫날로 옮긴다. 확인에 실패하면 아무것도
     * 쓰지 않고 false를 돌려준다.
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

    /** 알림 시각(하루 안의 분)을 바꾼다. null이면 알림을 끈 것이다. 열은 F3에서 이미 있어 스키마는 그대로다. */
    @Query("UPDATE novena SET reminder_minutes = :minutes WHERE id = :id")
    abstract suspend fun setReminderMinutes(id: Long, minutes: Int?)

    /** [id]가 아직 보관되지 않았으면 보관하고, 바뀐 행 수를 돌려준다. */
    @Query("UPDATE novena SET archived_at_ms = :ms WHERE id = :id AND archived_at_ms IS NULL")
    abstract suspend fun archive(id: Long, ms: Long): Int

    @Query("DELETE FROM novena WHERE id = :id")
    abstract suspend fun delete(id: Long)
}

/** 어떤 기록도 갖지 않는 일차 번호. */
private const val NO_DAY = -1
