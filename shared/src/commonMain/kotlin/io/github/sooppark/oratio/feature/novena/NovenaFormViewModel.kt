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
 * 입력란 밖에서 폼이 보여 주는 것. 시작하는 기도일, 상한에 이미 닿았는지, 마지막 시도가 상한에 걸렸는지
 * ([limitReached], 예: 그사이 다른 곳에서 시작했다)이다.
 */
internal data class NovenaFormContext(val snapshot: TodaySnapshot, val atCap: Boolean, val limitReached: Boolean = false)

/**
 * 새 기도 시작 / 진행 중인 기도 가져오기. 입력란은 화면에 있다. 이 ViewModel은 보이는 기도일(다른 곳처럼
 * 경계에서 바뀐다)을 유지하고 9일기도를 한 번 만든 뒤 [NovenaFormEffect.Created]를 보낸다.
 */
internal class NovenaFormViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaFormContext?, NovenaFormIntent, NovenaFormEffect>(scope) {

    private val limitReached = MutableStateFlow(false)

    /** 기도일과 9일기도를 읽기 전에는 null이다. */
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

    /** [prayerDay](폼에 보이는 기도일)에 [draft]를 시작한다. 저장 중의 두 번째 누름은 무시한다. */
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
