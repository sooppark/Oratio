package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.Novena
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.ChecklistItem
import com.soo.oratio.core.liturgy.LiturgicalSeason
import com.soo.oratio.feature.novena.NovenaCopy
import com.soo.oratio.feature.today.checklistLabel

/**
 * 알림에 보이는 문구(docs/02 §8-6). 독촉이 아니라 초대하는 해요체이고, 빠진 날을 탓하는 말과 금지어
 * (`GuiltWords`)를 쓰지 않는다. 삼종기도 이름은 오늘 체크리스트와 같은 함수([checklistLabel])를 쓰므로 부활 시기에만
 * "부활 삼종기도"다. 54일·9일기도는 기도 화면과 같은 이름·안내([NovenaCopy])를 쓴다. 지향 메모는 넣지 않는다
 * (docs/02 §8-4 P15).
 *
 * 묵주기도 문구는 날마다 같은 정적 문구다. 요일별 신비 이름을 넣으면 iOS가 반복 트리거 하나로 묶을 수 없다
 * (docs/02 §8-6 P6).
 */
internal object ReminderCopy {

    // REVIEW: draft — 직접 쓴 알림 문구, 검수 전(docs/02 §8-6 P14).

    /** 삼종기도 알림 제목. 부활 시기에만 "부활 삼종기도". */
    fun angelusTitle(season: LiturgicalSeason): String = checklistLabel(ChecklistItem.ANGELUS, season)

    /** "아침 삼종기도 시간이에요. 잠깐 멈춰 바쳐 볼까요?" 부활 시기에는 이름이 본문에서도 "부활 삼종기도"다. */
    fun angelusBody(slot: AngelusSlot, season: LiturgicalSeason): String =
        "${timeOfDay(slot)} ${angelusTitle(season)} 시간이에요. 잠깐 멈춰 바쳐 볼까요?"

    private fun timeOfDay(slot: AngelusSlot): String = when (slot) {
        AngelusSlot.MORNING -> "아침"
        AngelusSlot.NOON -> "낮"
        AngelusSlot.EVENING -> "저녁"
    }

    const val ROSARY_TITLE = "묵주기도"
    const val ROSARY_BODY = "묵주기도 시간이에요. 잠시 시간을 내 볼까요?"

    /** "54일기도 12일째". */
    fun novenaTitle(novena: Novena, day: Int): String = "${NovenaCopy.kindName(novena.kind)} ${NovenaCopy.dayName(day)}"

    /** 그날 바칠 기도 안내. 신비 주기가 있으면 "고통의 신비로 묵주기도 5단을 바치며, …"이다. */
    fun novenaBody(novena: Novena, day: Int): String = NovenaCopy.dailyGuide(novena.mystery(day), novena.phase(day))
}
