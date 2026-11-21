package com.soo.oratio.feature.reminder

import androidx.lifecycle.viewModelScope
import com.soo.oratio.app.mvi.MviViewModel
import com.soo.oratio.core.data.novena.NovenaRepository
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.SettingsRepository
import com.soo.oratio.core.data.time.TodayProvider
import com.soo.oratio.feature.me.updateSettings
import com.soo.oratio.platform.NotificationSettingsTarget
import com.soo.oratio.platform.ReminderNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 알림 설정 화면의 상태, 인텐트, 효과(docs/02 §8-6).
 *
 * 켜는 순서(P8): 설정을 먼저 저장하고, 기기에서 알림이 막혀 있으면 그때 권한 창을 요청한다. 첫 실행에는 묻지
 * 않는다 — 알림이 모두 꺼진 채로 시작하고, 사용자가 켤 때만 묻는다. 거부해도 스위치는 켜진 채이고 안내 카드가
 * 설정으로 안내한다. 화면이 다시 보일 때 기기의 상태를 다시 읽는다.
 *
 * 저장과 알림 계획은 이어져 있지 않다. 계획은 앱 루트의 동기화([ReminderSync.inputChanges])가 설정·기도 변화를 보고
 * 다시 만든다. 권한을 방금 얻었을 때만 설정이 바뀌지 않으므로 [onScheduleChanged]로 다시 만들게 한다.
 *
 * 명시적 initializer(`viewModel { ReminderSettingsViewModel(graph.…) }`)로 만든다. iOS에는 리플렉션 기반 기본
 * 팩토리가 없다.
 *
 * @param today 진행 중인 기도를 가리는 기도일을 준다.
 * @param onScheduleChanged 알림 계획을 다시 만들게 한다(앱의 [ReminderSync.refresh]).
 * @param scope `viewModelScope`가 된다. 테스트는 자기 것을 넘긴다.
 */
internal class ReminderSettingsViewModel(
    private val settings: SettingsRepository,
    private val novenas: NovenaRepository,
    today: TodayProvider,
    private val notifier: ReminderNotifier,
    private val onScheduleChanged: () -> Unit,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<ReminderSettingsUiState?, ReminderSettingsIntent, ReminderSettingsEffect>(scope) {

    private val access = MutableStateFlow(DeviceAccess())

    init {
        readAccess()
    }

    override val state: StateFlow<ReminderSettingsUiState?> = combine(
        settings.settings,
        novenas.novenas,
        today.today.map { it.prayerDay }.distinctUntilChanged(),
        access,
    ) { current, all, prayerDay, device -> reminderSettingsUiState(current, all, prayerDay, device) }
        .toState(initialValue = null)

    override fun onIntent(intent: ReminderSettingsIntent) {
        when (intent) {
            is ReminderSettingsIntent.AngelusToggled -> {
                update { it.copy(angelusReminders = if (intent.on) it.angelusReminders + intent.slot else it.angelusReminders - intent.slot) }
                if (intent.on) askIfBlocked()
            }
            is ReminderSettingsIntent.RosaryToggled -> {
                update { it.copy(rosaryReminder = if (intent.on) it.rosaryReminder ?: DEFAULT_REMINDER_TIME else null) }
                if (intent.on) askIfBlocked()
            }
            is ReminderSettingsIntent.RosaryTimeChanged ->
                // 꺼져 있으면 시각을 바꿀 수 없다(화면도 켠 줄에만 시각 입력을 보인다).
                update { if (it.rosaryReminder == null) it else it.copy(rosaryReminder = intent.minutesOfDay.toTimeOfDay()) }
            is ReminderSettingsIntent.NovenaToggled -> {
                viewModelScope.launch { novenas.setReminderTime(intent.id, if (intent.on) DEFAULT_REMINDER_TIME else null) }
                if (intent.on) askIfBlocked()
            }
            is ReminderSettingsIntent.NovenaTimeChanged ->
                viewModelScope.launch { novenas.setReminderTime(intent.id, intent.minutesOfDay.toTimeOfDay()) }
            is ReminderSettingsIntent.PermissionAnswered -> {
                access.update { it.copy(allowed = intent.allowed, canRingOnTime = notifier.canRingOnTime()) }
                if (intent.allowed) onScheduleChanged()
            }
            ReminderSettingsIntent.OpenNotificationSettings -> notifier.openSettings(NotificationSettingsTarget.NOTIFICATIONS)
            ReminderSettingsIntent.OpenExactAlarmSettings -> notifier.openSettings(NotificationSettingsTarget.EXACT_ALARM)
            ReminderSettingsIntent.ScreenResumed -> readAccess()
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) = viewModelScope.updateSettings(settings, transform)

    /** 기기의 알림 상태를 읽어 둔다. */
    private fun readAccess() {
        viewModelScope.launch { access.value = DeviceAccess(notifier.notificationsAllowed(), notifier.canRingOnTime()) }
    }

    /**
     * 알림이 막혀 있으면 권한 창을 요청한다(Route가 플랫폼 권한 요청을 부른다). 창이 떠 있는 동안에는 허용 여부를
     * "알 수 없음"(null)으로 둔다 — 아직 묻는 중인데 "알림이 꺼져 있어요" 안내 카드가 창 뒤에 먼저 보이지 않게 한다.
     * 답이 오면([ReminderSettingsIntent.PermissionAnswered]) 정해진다.
     */
    private fun askIfBlocked() {
        viewModelScope.launch {
            val allowed = notifier.notificationsAllowed()
            access.value = DeviceAccess(allowed = if (allowed) true else null, canRingOnTime = notifier.canRingOnTime())
            if (!allowed) sendEffect(ReminderSettingsEffect.RequestPermission)
        }
    }
}
