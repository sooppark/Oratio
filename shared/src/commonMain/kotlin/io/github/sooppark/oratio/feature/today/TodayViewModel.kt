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
  * 오늘 화면의 상태·인텐트·효과(F1, docs/02 §8-2).
 *
  * [state]는 재시작 없이 시계를 따라간다. [TodayProvider]가 자정(머리말·테마·
  * 매일미사 날짜)과 기도일 경계(체크리스트)에 값을 내보내고, 보이는 기도일의 기록,
  * 설정(켜진 항목), 54일·9일기도(F3), 실패한 링크를 하나의
  * [TodayUiState]로 합친다.
 *
  * reduce하지 않는다. [state]는 파생값이고, 인텐트는 저장소나 링크 실행기에 쓴다.
  * 그 결과는 같은 흐름으로 돌아온다. 링크 열기는 효과가 아니라 여기에 둔다.
  * 실행기는 플랫폼 포트이고 그 실패는 상태(실패 카드)이기 때문이다.
 *
  * 명시적 초기화 블록으로 만든다(`viewModel { TodayViewModel(graph.today, …) }`). iOS에는
  * 리플렉션 기반 기본 팩토리가 없다.
 *
  * @param dayOf 전례력(테스트에서는 가짜).
  * @param scope `viewModelScope`가 된다(ViewModel이 정리될 때 취소). 테스트는 자기 것을 넘긴다.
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

    /** 실패한 링크와 그것을 연 머리말 날짜. 실패는 그날의 페이지에만 해당한다. */
    private val linkFailure = MutableStateFlow<Pair<OfficialLink, LocalDate>?>(null)

    /** 설정과 기도일 기록을 읽기 전에는 null이다(첫 프레임 몇 밀리초 뒤까지). */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: StateFlow<TodayUiState?> = today.today
        .flatMapLatest { snapshot ->
            combine(settings.settings, records.completedOn(snapshot.prayerDay), linkFailure, novenas.novenas) { current, done, failure, all ->
                // 날짜가 바뀌면 어제의 실패는 더 이상 버튼이 여는 페이지를 설명하지 않는다.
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
      * [prayerDay]에 [item]을 바쳤다고(또는 아니라고) 기록한다. "지금"이 아니라 화면에 보이는 목록의
      * 기도일을 넘긴다. 03:00 직후의 탭도 사용자가 보던 목록에 속한다.
     */
    private fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean) {
        viewModelScope.launch { records.setCompleted(prayerDay, item, done) }
    }

    /**
      * 머리말 날짜의 [link]를 연다(매일미사 페이지는 03:00가 아니라 자정에 바뀐다).
      * [LinkTarget.AUTO]는 공식 앱, 웹, 스토어 순으로 시도한다. 아무것도 열리지 않으면
      * 상태에 실패를 담아 화면이 웹이나 스토어를 권하게 한다.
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
      * 화면에 보이는 목록의 기도일 [prayerDay]에 9일기도 [novenaId]의 [day]를 체크(또는 해제)한다.
      * 02:59라면 그것은 어제의 날이며, 탭이 03:00 이후에 닿아도 그렇다(design-review D-6).
      * 묵주기도는 체크하지 않는다(잠정 P13).
     */
    private fun setNovenaPrayed(prayerDay: LocalDate, novenaId: Long, day: Int, done: Boolean) {
        viewModelScope.launch {
            if (done) novenas.markPrayed(novenaId, day, prayerDay, RecordKind.ON_DAY) else novenas.clearPrayed(novenaId, day)
        }
    }

    /** [prayerDay]에 표시된 안내의 이어 가기. */
    private fun continueNovena(novenaId: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.continueMissed(novenaId, prayerDay) }
    }

    /** [prayerDay]에 표시된 안내의 보충하기. */
    private fun keepNovena(novenaId: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.keepMissed(novenaId, prayerDay) }
    }
}