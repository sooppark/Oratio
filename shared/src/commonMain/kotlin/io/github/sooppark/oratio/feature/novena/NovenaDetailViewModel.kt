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

/** 상세 화면의 내용: 불러오는 중, 사라짐(삭제되었거나 없었음), 또는 보여 주는 기도일의 기도. */
internal sealed interface NovenaDetailContent {
    data object Gone : NovenaDetailContent

    data class Shown(val novena: Novena, val state: NovenaDetailUiState) : NovenaDetailContent
}

/**
 * 기도 하나(design §5-5). 모든 쓰기는 사용자가 행동한 화면의 기도일을 넘긴다(03:00 규칙, design-review D-6).
 * 02:59의 틱은 03:00 이후에 도착해도 어제의 날에 속한다.
 *
 * 기도가 삭제되면 [state]는 [NovenaDetailContent.Gone]이 되고, [NovenaDetailEffect.Gone]은 여기서 삭제했든 원래
 * 없었든(삭제된 기도의 복원된 화면) Route에 한 번 떠나라고 요청한다.
 */
internal class NovenaDetailViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    private val novenaId: Long,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaDetailContent?, NovenaDetailIntent, NovenaDetailEffect>(scope) {

    /** 불러오는 중에는 null. */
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
            // 기도와 그 기록을 삭제한다. 그러면 [state]가 Gone이 된다.
            NovenaDetailIntent.DeleteConfirmed -> viewModelScope.launch { novenas.delete(novenaId) }
            NovenaDetailIntent.BackClicked -> sendEffect(NovenaDetailEffect.NavigateBack)
        }
    }

    /** [day]를 기록한다([RecordKind.ON_DAY]는 그 날짜에, 보충은 [prayerDay]에). */
    private fun mark(day: Int, kind: RecordKind, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.markPrayed(novenaId, day, prayerDay, kind) }
    }

    private fun clear(day: Int) {
        viewModelScope.launch { novenas.clearPrayed(novenaId, day) }
    }

    /** 오늘 카드의 체크 줄. */
    private fun setDone(day: Int, done: Boolean, prayerDay: LocalDate) {
        if (done) mark(day, RecordKind.ON_DAY, prayerDay) else clear(day)
    }
}
