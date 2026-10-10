package io.github.sooppark.oratio.core.data.rosary

import kotlinx.datetime.LocalDate

/**
 * 끝내지 않은 묵주기도 하나가 멈춘 곳(docs/02 §8-3: 탭할 때마다 저장하고, 강제 종료·전화·재부팅 뒤에
 * 이어 한다). 단과 구슬이 무엇을 뜻하는지는 묵주기도 기능의 몫이며, 기능이 번들된 순서에 맞춰 값을
 * 보정하므로 나중에 순서를 고쳐도 사용자는 같은 단에 머문다.
 *
 * @property section 0 = 시작, 1..5 = 단, 6 = 마침.
 * @property bead [section] 안의 위치(0부터): 지금 바치는(아직 탭하지 않은) 구슬.
 * @property prayerDay 이 묵주기도가 기록될 기도일: 시작했거나 명시적으로 이어 하거나 다시 연 날
 *   (docs/02 §8-3 결정).
 */
data class RosaryProgress(
    val mystery: RosaryMystery,
    val section: Int,
    val bead: Int,
    val prayerDay: LocalDate,
)

/**
 * 사용자의 묵주기도 선택. 묵주기도 파일에 저장하므로 파일이 손상되면 이것도 초기화된다
 * (P0에서는 감수하며, F6 읽기·접근성에서 앱 설정으로 옮긴다).
 */
data class RosaryPreferences(val hapticsEnabled: Boolean = true)
