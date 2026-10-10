package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.mvi.MviViewModel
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * What the form shows from outside its own fields: the prayer day it starts on, whether the cap is
 * already reached, and whether the last attempt hit it ([limitReached], e.g. started elsewhere meanwhile).
 */
internal data class NovenaFormContext(val snapshot: TodaySnapshot, val atCap: Boolean, val limitReached: Boolean = false)

/**
 * 새 기도 시작 / 진행 중인 기도 가져오기. The fields live in the screen; this keeps the shown prayer
 * day (it turns at the boundary like everywhere else) and creates the novena once, then sends
 * [NovenaFormEffect.Created].
 */
internal class NovenaFormViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaFormContext?, NovenaFormIntent, NovenaFormEffect>(scope) {

    private val limitReached = MutableStateFlow(false)

    /** null until the prayer day and the novenas are read. */
    override val state: StateFlow<NovenaFormContext?> = combine(today.today, novenas.novenas, limitReached) { snapshot, all, reached ->
        NovenaFormContext(snapshot, atCap = all.count { it.isActive(snapshot.prayerDay) } >= NovenaLimits.MAX_ACTIVE, limitReached = reached)
    }.toState(initialValue = null)

    private var saving = false
    private var created = false

    override fun onIntent(intent: NovenaFormIntent) {
        when (intent) {
            is NovenaFormIntent.Submitted -> submit(intent.draft, intent.prayerDay)
            NovenaFormIntent.BackClicked -> sendEffect(NovenaFormEffect.NavigateBack)
        }
    }

    /** Starts [draft] on [prayerDay] (the prayer day shown in the form). A second tap while saving is ignored. */
    private fun submit(draft: NovenaDraft, prayerDay: LocalDate) {
        if (saving || created) return
        saving = true
        viewModelScope.launch {
            try {
                when (val result = novenas.create(draft, prayerDay)) {
                    is CreateResult.Created -> {
                        created = true
                        limitReached.value = false
                        sendEffect(NovenaFormEffect.Created(result.id))
                    }
                    CreateResult.LimitReached -> limitReached.value = true
                    is CreateResult.Invalid -> limitReached.value = false
                }
            } finally {
                saving = false
            }
        }
    }
}
