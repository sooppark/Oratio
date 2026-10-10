package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate

// 묵주기도가 어느 날에 속하는가(docs/02 §8-3 결정). 모든 쓰기는 사용자가 행동한 화면의 기도일을 따른다.
// 경계(03:00) 전에 시작한 것은 이전 기도일에 속한다.

/**
 * 스냅샷의 기도일에 바치는 묶음(RVM 38). 토요일 01:00에는 아직 금요일의 기도이므로 금요일의 묶음이며,
 * 묵주기도가 기록될 날과 같다.
 */
internal fun defaultMystery(snapshot: TodaySnapshot): RosaryMystery = RosaryMystery.forWeekday(snapshot.prayerDay.dayOfWeek)

/** 시작 화면에서 사용자가 고른 것, 없으면 요청된 묶음(F3은 9일기도 일차의 묶음을 연다), 없으면 그날의 묶음. */
internal fun chosenMystery(userChoice: RosaryMystery?, requested: RosaryMystery?, snapshot: TodaySnapshot): RosaryMystery =
    userChoice ?: requested ?: defaultMystery(snapshot)

/** 십자가에서 시작하는 [mystery]의 새 묵주기도. 시작한 기도일에 기록된다. */
internal fun newProgress(mystery: RosaryMystery, snapshot: TodaySnapshot): RosaryProgress =
    RosaryProgress(mystery, RosarySection.OPENING, bead = 0, prayerDay = snapshot.prayerDay)

/**
 * 다른 기도일의 묵주기도를 이어 할 때(또는 그 기도 화면을 다시 열 때) 옮겨 가는 날. [snapshot]의 기도일이며,
 * 새 날에 이어 한 묵주기도는 그날의 기도가 된다. 다른 날은 모두 옮기며 이전 날도 마찬가지이다
 * (시계나 시간대를 되돌린 경우). 기록은 화면에 보이는 날에 남는다. 이미 [snapshot]의 기도일에
 * 속하면 null이다.
 */
internal fun redatedDay(progress: RosaryProgress, snapshot: TodaySnapshot): LocalDate? =
    snapshot.prayerDay.takeIf { it != progress.prayerDay }
