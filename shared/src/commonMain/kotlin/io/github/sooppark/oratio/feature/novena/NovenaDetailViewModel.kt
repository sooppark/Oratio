package io.github.sooppark.oratio.feature.novena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.time.TodayProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The detail screen's content: loading, gone (deleted or never existed), or the novena on the shown prayer day. */
internal sealed interface NovenaDetailContent {
    data object Gone : NovenaDetailContent

    data class Shown(val novena: Novena, val state: NovenaDetailUiState) : NovenaDetailContent
}

/**
 * One novena (design §5-5). Every write passes the prayer day of the screen the user acted on
 * (03:00 rule, design-review D-6): a tick at 02:59 belongs to yesterday's day even if it lands after 03:00.
 */
internal class NovenaDetailViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    private val novenaId: Long,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {

    /** null while loading. */
    val content: StateFlow<NovenaDetailContent?> = combine(today.today, novenas.novena(novenaId)) { snapshot, novena ->
        if (novena == null) NovenaDetailContent.Gone else NovenaDetailContent.Shown(novena, novenaDetailUiState(novena, snapshot.prayerDay))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    /** Records [day] ([RecordKind.ON_DAY] on its date, or a make-up on [prayerDay]). */
    fun mark(day: Int, kind: RecordKind, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.markPrayed(novenaId, day, prayerDay, kind) }
    }

    fun clear(day: Int) {
        viewModelScope.launch { novenas.clearPrayed(novenaId, day) }
    }

    /** The today card's check row. */
    fun setDone(day: Int, done: Boolean, prayerDay: LocalDate) {
        if (done) mark(day, RecordKind.ON_DAY, prayerDay) else clear(day)
    }

    fun continueMissed(prayerDay: LocalDate) {
        viewModelScope.launch { novenas.continueMissed(novenaId, prayerDay) }
    }

    fun keepMissed(prayerDay: LocalDate) {
        viewModelScope.launch { novenas.keepMissed(novenaId, prayerDay) }
    }

    fun archive() {
        viewModelScope.launch { novenas.archive(novenaId) }
    }

    /** Deletes the novena and its records; [content] then turns [NovenaDetailContent.Gone]. */
    fun delete() {
        viewModelScope.launch { novenas.delete(novenaId) }
    }
}
