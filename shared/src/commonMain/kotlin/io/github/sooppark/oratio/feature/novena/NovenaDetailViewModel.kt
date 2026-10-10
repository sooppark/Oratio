package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.time.TodayProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
 *
 * [state] turns [NovenaDetailContent.Gone] when the novena is deleted, and [NovenaDetailEffect.Gone]
 * asks the Route to leave once, whether it was deleted here or never existed (a restored screen of a
 * deleted novena).
 */
internal class NovenaDetailViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    private val novenaId: Long,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaDetailContent?, NovenaDetailIntent, NovenaDetailEffect>(scope) {

    /** null while loading. */
    override val state: StateFlow<NovenaDetailContent?> = combine(today.today, novenas.novena(novenaId)) { snapshot, novena ->
        if (novena == null) NovenaDetailContent.Gone else NovenaDetailContent.Shown(novena, novenaDetailUiState(novena, snapshot.prayerDay))
    }.toState(initialValue = null)

    init {
        viewModelScope.launch {
            novenas.novena(novenaId).first { it == null }
            sendEffect(NovenaDetailEffect.Gone)
        }
    }

    override fun onIntent(intent: NovenaDetailIntent) {
        when (intent) {
            is NovenaDetailIntent.DayChecked -> setDone(intent.day, intent.done, intent.prayerDay)
            is NovenaDetailIntent.DayActionChosen -> {
                val kind = intent.action.kind.recordKind
                if (kind == null) clear(intent.day) else mark(intent.day, kind, intent.prayerDay)
            }
            is NovenaDetailIntent.KeepMissedClicked -> viewModelScope.launch { novenas.keepMissed(novenaId, intent.prayerDay) }
            is NovenaDetailIntent.ContinueMissedClicked -> viewModelScope.launch { novenas.continueMissed(novenaId, intent.prayerDay) }
            is NovenaDetailIntent.OpenRosaryClicked -> sendEffect(NovenaDetailEffect.OpenRosary(intent.mystery))
            NovenaDetailIntent.EditIntentionClicked -> sendEffect(NovenaDetailEffect.OpenIntentionEditor)
            NovenaDetailIntent.ArchiveConfirmed -> viewModelScope.launch { novenas.archive(novenaId) }
            // Deletes the novena and its records; [state] then turns Gone.
            NovenaDetailIntent.DeleteConfirmed -> viewModelScope.launch { novenas.delete(novenaId) }
            NovenaDetailIntent.BackClicked -> sendEffect(NovenaDetailEffect.NavigateBack)
        }
    }

    /** Records [day] ([RecordKind.ON_DAY] on its date, or a make-up on [prayerDay]). */
    private fun mark(day: Int, kind: RecordKind, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.markPrayed(novenaId, day, prayerDay, kind) }
    }

    private fun clear(day: Int) {
        viewModelScope.launch { novenas.clearPrayed(novenaId, day) }
    }

    /** The today card's check row. */
    private fun setDone(day: Int, done: Boolean, prayerDay: LocalDate) {
        if (done) mark(day, RecordKind.ON_DAY, prayerDay) else clear(day)
    }
}
