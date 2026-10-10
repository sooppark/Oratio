package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable

/**
 * 묵주기도의 진행(한 단마다, 그리고 완료)을 live region이 믿을 만하지 않은 곳에서 스크린 리더로
 * 말한다. live region이 믿을 만한 곳에서는 null(docs/02 §8-3 AC9).
 *
 * - Android: 안내 이벤트(`View.announceForAccessibility`). TalkBack은 같은 노드의 반복되는
 *   내용 변경을 일정 간격 이상으로만 읽어(window-content-change 필터), 카운터를 live region으로
 *   두면 알 하나 걸러 한 번씩만 읽혔고(docs/09 §5-1), 카운터가 사라질 때 포커스 음성이
 *   완료 메시지를 끊어 버렸다. 안내 이벤트는 빈도가 제한되지 않고 TalkBack이 끊을 수 없는
 *   항목으로 대기열에 넣는다. 포커스된 카운터의 새 상태 설명을 가끔 읽을 수도 있지만
 *   같은 글이라 TalkBack이 중복으로 보고 버린다.
 * - iOS: null. Compose Multiplatform이 live region이 바뀔 때마다 VoiceOver 안내를 게시한다.
 */
@Composable
internal expect fun rememberProgressAnnouncer(): ((String) -> Unit)?
