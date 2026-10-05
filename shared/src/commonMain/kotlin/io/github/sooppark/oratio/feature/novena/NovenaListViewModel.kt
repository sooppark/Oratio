package io.github.sooppark.oratio.feature.novena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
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

/**
 * The 54일·9일기도 list: every novena on the current prayer day (it turns at the boundary without
 * a restart, like 오늘), and the 기록이 없는 날 prompt of each active one.
 *
 * @param scope becomes `viewModelScope`; tests pass their own.
 */
internal class NovenaListViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {

    /** null until the prayer day and the novenas are read. */
    val state: StateFlow<NovenaListUiState?> = combine(today.today, novenas.novenas) { snapshot, all ->
        novenaListUiState(all, snapshot.prayerDay)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    /** 보충하기 for the prompt shown for [prayerDay]. */
    fun keepMissed(id: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.keepMissed(id, prayerDay) }
    }

    /** 이어 가기 for the prompt shown for [prayerDay]. */
    fun continueMissed(id: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.continueMissed(id, prayerDay) }
    }
}

/** Survives a quick trip to another tab or a configuration change without restarting the flows. */
internal const val STOP_TIMEOUT_MILLIS = 5_000L
