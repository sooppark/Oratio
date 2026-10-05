package io.github.sooppark.oratio.feature.novena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.CreateResult
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaLimits
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The prayer day the form starts on and whether the cap is already reached. */
internal data class NovenaFormContext(val snapshot: TodaySnapshot, val atCap: Boolean)

/** What came of [NovenaFormViewModel.submit]. */
internal sealed interface FormOutcome {
    data class Created(val id: Long) : FormOutcome

    data object LimitReached : FormOutcome
}

/**
 * 새 기도 시작 / 진행 중인 기도 가져오기. The fields live in the screen; this keeps the shown prayer
 * day (it turns at the boundary like everywhere else) and creates the novena once.
 */
internal class NovenaFormViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {

    val context: StateFlow<NovenaFormContext?> = combine(today.today, novenas.novenas) { snapshot, all ->
        NovenaFormContext(snapshot, atCap = all.count { it.isActive(snapshot.prayerDay) } >= NovenaLimits.MAX_ACTIVE)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    private val _outcome = MutableStateFlow<FormOutcome?>(null)
    val outcome: StateFlow<FormOutcome?> = _outcome.asStateFlow()

    private var saving = false

    /** Starts [draft] on [prayerDay] (the prayer day shown in the form). A second tap while saving is ignored. */
    fun submit(draft: NovenaDraft, prayerDay: LocalDate) {
        if (saving || _outcome.value is FormOutcome.Created) return
        saving = true
        viewModelScope.launch {
            try {
                _outcome.value = when (val result = novenas.create(draft, prayerDay)) {
                    is CreateResult.Created -> FormOutcome.Created(result.id)
                    CreateResult.LimitReached -> FormOutcome.LimitReached
                    is CreateResult.Invalid -> null
                }
            } finally {
                saving = false
            }
        }
    }
}
