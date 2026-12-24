package com.soo.oratio.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.conflate
import kotlin.coroutines.cancellation.CancellationException

/**
 * 알림 계획을 최신으로 유지한다(docs/02 §8-6). 화면이 보이는 동안 입력(설정, 54일·9일기도, 오늘의 체크, 자정·경계)이
 * 바뀔 때마다 다시 계획해 플랫폼에 올리고, 앱이 돌아올 때마다 한 번 더 다시 계획한다(권한을 바꿨거나 iOS의
 * 날짜 지정 요청을 채울 때). 백그라운드에서는 시계 타이머를 돌리지 않는다.
 *
 * 도중에 오는 새 입력은 [conflate]로 합쳐 진행 중인 동기화를 취소하지 않는다. 한 번의 실패(예: 플랫폼이 거절)가
 * 이후의 동기화를 막지 않는다 — 다음 입력 변화나 앱 복귀 때 다시 시도한다.
 */
@Composable
internal fun ReminderSyncEffect(graph: AppGraph) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(graph, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            graph.reminders.inputChanges.conflate().collect {
                try {
                    graph.reminders.sync()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 다음 입력 변화나 앱 복귀 때 다시 시도한다.
                }
            }
        }
    }
    LifecycleResumeEffect(graph) {
        graph.reminders.refresh()
        onPauseOrDispose { }
    }
}
