package io.github.sooppark.oratio

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeAccentTest {

    @Test
    fun mapsEachLiturgicalColorToItsAccent() {
        // when & then
        assertEquals(OratioAccent.Green, LiturgicalColor.GREEN.toOratioAccent())
        assertEquals(OratioAccent.Violet, LiturgicalColor.VIOLET.toOratioAccent())
        assertEquals(OratioAccent.Rose, LiturgicalColor.ROSE.toOratioAccent())
        assertEquals(OratioAccent.Gold, LiturgicalColor.WHITE.toOratioAccent())
        assertEquals(OratioAccent.Red, LiturgicalColor.RED.toOratioAccent())
    }

    @Test
    fun everyAccentIsReachedExactlyOnce() {
        // when
        val accents = LiturgicalColor.entries.map { it.toOratioAccent() }

        // then
        assertEquals(OratioAccent.entries.toSet(), accents.toSet())
        assertEquals(accents.size, accents.toSet().size)
    }

    @Test
    fun unpinnedThemeFollowsTheDayColor() {
        LiturgicalColor.entries.forEach { color ->
            // when & then
            assertEquals(color.toOratioAccent(), themeAccent(day(color)), "color $color")
        }
    }

    @Test
    fun pinnedAccentWinsOverTheDayColor() {
        LiturgicalColor.entries.forEach { color ->
            OratioAccent.entries.forEach { pinned ->
                // when & then
                assertEquals(pinned, themeAccent(day(color), pinned), "color $color, pinned $pinned")
            }
        }
    }

    @Test
    fun datedCases2026() {
        // when & then
        assertTheme("2026-10-03", OratioAccent.Green) // 연중 평일
        assertTheme("2026-12-13", OratioAccent.Violet) // 대림 제3주일 — 장미색은 기본값이 아니다
        assertTheme("2026-03-29", OratioAccent.Red) // 주님 수난 성지 주일
        assertTheme("2026-04-02", OratioAccent.Gold) // 성목요일 (백색)
        assertTheme("2026-04-03", OratioAccent.Red) // 성금요일
        assertTheme("2026-04-05", OratioAccent.Gold) // 부활 대축일 (백색)
        assertTheme("2026-05-24", OratioAccent.Red) // 성령 강림
        assertTheme("2026-12-25", OratioAccent.Gold) // 주님 성탄 (백색)
    }

    @Test
    fun feastsAndAboveTakeTheDayColourEverythingElseTheSeasonColour() {
        // given: 녹색 연중 시기의 홍색 축일을 UNLY 59의 모든 등급에 대해 본다.
        val expected = mapOf(
            LiturgicalRank.TRIDUUM to OratioAccent.Red,
            LiturgicalRank.PRINCIPAL to OratioAccent.Red,
            LiturgicalRank.SOLEMNITY to OratioAccent.Red,
            LiturgicalRank.PROPER_SOLEMNITY to OratioAccent.Red,
            LiturgicalRank.FEAST_OF_THE_LORD to OratioAccent.Red,
            LiturgicalRank.SUNDAY to OratioAccent.Red,
            LiturgicalRank.FEAST to OratioAccent.Red,
            LiturgicalRank.PROPER_FEAST to OratioAccent.Red,
            LiturgicalRank.PRIVILEGED_WEEKDAY to OratioAccent.Green,
            LiturgicalRank.MEMORIAL to OratioAccent.Green,
            LiturgicalRank.PROPER_MEMORIAL to OratioAccent.Green,
            LiturgicalRank.OPTIONAL_MEMORIAL to OratioAccent.Green,
            LiturgicalRank.WEEKDAY to OratioAccent.Green,
        )
        assertEquals(LiturgicalRank.entries.toSet(), expected.keys)
        expected.forEach { (rank, accent) ->
            val day = day(LiturgicalColor.RED).copy(seasonColor = LiturgicalColor.GREEN, rank = rank)

            // when & then
            assertEquals(accent, themeAccent(day), "rank $rank")
        }
    }

    @Test
    fun celebrationDays2026() {
        // when & then
        // 기념일은 시기 색을 유지하고, 머리말은 그 기념일 자신의 색을 말한다.
        assertTheme("2026-05-29", OratioAccent.Green) // 복자 윤지충 바오로와 동료 순교자 기념일 (홍색) — 연중
        assertTheme("2026-05-25", OratioAccent.Green) // 교회의 어머니 기념일 (백색) — 연중
        assertTheme("2026-10-01", OratioAccent.Green) // 아기 예수의 성녀 데레사 기념일 (백색) — 연중
        assertTheme("2025-05-29", OratioAccent.Gold) // 같은 기념일이 부활 시기면 시기 색 백색
        // 대축일과 축일은 자신의 색을 따른다.
        assertTheme("2026-09-20", OratioAccent.Red) // 한국 순교자 대축일 (주일)
        assertTheme("2026-05-31", OratioAccent.Gold) // 삼위일체 대축일
        assertTheme("2026-06-07", OratioAccent.Gold) // 성체 성혈 대축일
        assertTheme("2026-12-08", OratioAccent.Gold) // 원죄 없이 잉태되신 동정 마리아 대축일 — 대림 시기(자색) 안
        assertTheme("2026-11-01", OratioAccent.Gold) // 모든 성인 대축일
        assertTheme("2026-11-22", OratioAccent.Gold) // 그리스도왕 대축일
        assertTheme("2027-02-22", OratioAccent.Gold) // 성 베드로 사도좌 축일 — 사순 평일 위
        assertTheme("2026-11-02", OratioAccent.Violet) // 위령의 날 (순위 3)
        // 기원 미사는 아무것도 바꾸지 않는다.
        assertTheme("2026-02-17", OratioAccent.Green) // 설 — 기원 미사(백색)는 테마를 바꾸지 않는다
    }

    @Test
    fun headerColourAndThemeDifferOnAMemorial() {
        // given
        val day = LiturgicalCalendar.dayOf(LocalDate(2026, 5, 29))

        // when
        val accent = themeAccent(day)

        // then
        assertEquals(LiturgicalColor.RED, day.color) // 머리말은 홍색이라고 한다
        assertEquals(OratioAccent.Green, accent)
    }

    @Test
    fun pinnedAccentWinsOnCelebrationDaysToo() {
        listOf("2026-05-29", "2026-09-20", "2026-12-08", "2026-11-02", "2026-04-05").forEach { iso ->
            // given
            val day = LiturgicalCalendar.dayOf(LocalDate.parse(iso))
            OratioAccent.entries.forEach { pinned ->
                // when & then
                assertEquals(pinned, themeAccent(day, pinned), "$iso pinned $pinned")
            }
        }
    }

    /** 축일이 없는 날이다. 시기 색은 [color]다. */
    private fun day(color: LiturgicalColor) =
        LiturgicalDay(LocalDate(2026, 10, 3), LiturgicalSeason.ORDINARY, color)

    private fun assertTheme(iso: String, expected: OratioAccent) {
        assertEquals(expected, themeAccent(LiturgicalCalendar.dayOf(LocalDate.parse(iso))), iso)
    }
}
