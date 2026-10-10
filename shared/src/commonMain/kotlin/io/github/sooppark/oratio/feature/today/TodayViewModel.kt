package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import io.github.sooppark.oratio.platform.OfficialLinkLauncher
import io.github.sooppark.oratio.platform.OpenResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * State, intents and effects of the 오늘 screen (F1, docs/02 §8-2).
 *
 * [state] follows the clock without a restart: [TodayProvider] emits at midnight (header, theme,
 * 매일미사 date) and at the prayer-day boundary (checklist), and the records of the shown prayer
 * day, the settings (which items are on), the 54일·9일기도 (F3) and a failed link are combined
 * into one [TodayUiState].
 *
 * Nothing is reduced: [state] is derived, and the intents write to storage or to the link
 * launcher, whose result comes back through the same flows. Opening a link stays here (not an
 * effect): the launcher is a platform port and its failure is state (the failure card).
 *
 * Create it through an explicit initializer (`viewModel { TodayViewModel(graph.today, …) }`): iOS
 * has no reflection-based default factory.
 *
 * @param dayOf the liturgical calendar (a fake in tests).
 * @param scope becomes `viewModelScope` (cancelled when the ViewModel is cleared); tests pass their own.
 */
internal class TodayViewModel(
    today: TodayProvider,
    settings: SettingsRepository,
    private val records: PrayerRecordRepository,
    private val links: OfficialLinkLauncher,
    private val novenas: NovenaRepository,
    dayOf: (LocalDate) -> LiturgicalDay = LiturgicalCalendar::dayOf,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<TodayUiState?, TodayIntent, TodayEffect>(scope) {

    /** The link that failed and the header date it was opened for: a failure belongs to that day's page only. */
    private val linkFailure = MutableStateFlow<Pair<OfficialLink, LocalDate>?>(null)

    /** null until the settings and the prayer day's records are read (a few milliseconds after the first frame). */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: StateFlow<TodayUiState?> = today.today
        .flatMapLatest { snapshot ->
            combine(settings.settings, records.completedOn(snapshot.prayerDay), linkFailure, novenas.novenas) { current, done, failure, all ->
                // Once the date turns, yesterday's failure no longer describes the page the buttons open.
                val failedToday = failure?.takeIf { it.second == snapshot.calendarDate }?.first
                buildTodayUiState(snapshot, current, done, dayOf, all).copy(linkFailure = failedToday)
            }
        }
        .toState(initialValue = null)

    override fun onIntent(intent: TodayIntent) {
        when (intent) {
            is TodayIntent.CheckChanged -> setCompleted(intent.prayerDay, intent.item, intent.done)
            is TodayIntent.OpenOfficial -> openOfficial(intent.link, intent.target)
            TodayIntent.DismissLinkFailure -> linkFailure.value = null
            TodayIntent.OpenMe -> sendEffect(TodayEffect.OpenMe)
            is TodayIntent.NovenaPrayedChanged -> setNovenaPrayed(intent.prayerDay, intent.novenaId, intent.day, intent.done)
            is TodayIntent.ContinueNovena -> continueNovena(intent.novenaId, intent.prayerDay)
            is TodayIntent.KeepNovena -> keepNovena(intent.novenaId, intent.prayerDay)
        }
    }

    /**
     * Records [item] as prayed (or not) on [prayerDay]. Pass the prayer day of the list on screen,
     * not "now": a tap just after 03:00 still belongs to the list the user was looking at.
     */
    private fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean) {
        viewModelScope.launch { records.setCompleted(prayerDay, item, done) }
    }

    /**
     * Opens [link] for the date in the header (the 매일미사 page turns at midnight, not at 03:00).
     * [LinkTarget.AUTO] tries the official app, then the web, then the store; if nothing opens the
     * state carries the failure so the screen can offer the web or the store instead.
     */
    private fun openOfficial(link: OfficialLink, target: LinkTarget) {
        val date = state.value?.calendarDate ?: return
        viewModelScope.launch {
            linkFailure.value = when (links.open(link, date, target)) {
                is OpenResult.Opened -> null
                OpenResult.Failed -> link to date
            }
        }
    }

    /**
     * Ticks (or unticks) [day] of novena [novenaId] on [prayerDay], the prayer day of the list on
     * screen: at 02:59 that is yesterday's day, even if the tap lands after 03:00 (design-review D-6).
     * It never ticks 묵주기도 (provisional P13).
     */
    private fun setNovenaPrayed(prayerDay: LocalDate, novenaId: Long, day: Int, done: Boolean) {
        viewModelScope.launch {
            if (done) novenas.markPrayed(novenaId, day, prayerDay, RecordKind.ON_DAY) else novenas.clearPrayed(novenaId, day)
        }
    }

    /** 이어 가기 for the prompt shown for [prayerDay]. */
    private fun continueNovena(novenaId: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.continueMissed(novenaId, prayerDay) }
    }

    /** 보충하기 for the prompt shown for [prayerDay]. */
    private fun keepNovena(novenaId: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.keepMissed(novenaId, prayerDay) }
    }
}