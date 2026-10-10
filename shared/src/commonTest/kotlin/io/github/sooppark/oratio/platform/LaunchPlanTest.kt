package io.github.sooppark.oratio.platform

import io.github.sooppark.oratio.platform.LaunchStep.AndroidApp
import io.github.sooppark.oratio.platform.LaunchStep.Store
import io.github.sooppark.oratio.platform.LaunchStep.Web
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LaunchPlanTest {
    private val oct3 = LocalDate(2026, 10, 3)

    @Test
    fun dailyMissalUrlUsesThePaddedDate() {
        // when & then
        assertEquals("https://missa.cbck.or.kr/DailyMissa/20261003", OfficialLinks.dailyMissalUrl(oct3))
        assertEquals("https://missa.cbck.or.kr/DailyMissa/20260105", OfficialLinks.dailyMissalUrl(LocalDate(2026, 1, 5)))
        assertEquals("https://missa.cbck.or.kr/DailyMissa/20281231", OfficialLinks.dailyMissalUrl(LocalDate(2028, 12, 31)))
    }

    @Test
    fun androidTriesTheAppThenWebThenStores() {
        // when & then
        assertEquals(
            listOf(
                AndroidApp("pk.catholic.missa"),
                Web("https://missa.cbck.or.kr/DailyMissa/20261003"),
                Store("market://details?id=pk.catholic.missa"),
                Store("https://play.google.com/store/apps/details?id=pk.catholic.missa"),
            ),
            launchPlan(OfficialLink.DAILY_MISSAL, oct3, LinkPlatform.ANDROID),
        )
        assertEquals(
            listOf(
                AndroidApp("kr.or.catholic.bible"),
                Web("https://bible.cbck.or.kr/"),
                Store("market://details?id=kr.or.catholic.bible"),
                Store("https://play.google.com/store/apps/details?id=kr.or.catholic.bible"),
            ),
            launchPlan(OfficialLink.BIBLE, oct3, LinkPlatform.ANDROID),
        )
    }

    @Test
    fun iosOpensTheWebThenTheAppStore() {
        // when & then
        assertEquals(
            listOf(Web("https://missa.cbck.or.kr/DailyMissa/20261003"), Store("https://apps.apple.com/kr/app/id346753847")),
            launchPlan(OfficialLink.DAILY_MISSAL, oct3, LinkPlatform.IOS),
        )
        assertEquals(
            listOf(Web("https://bible.cbck.or.kr/"), Store("https://apps.apple.com/kr/app/id351056793")),
            launchPlan(OfficialLink.BIBLE, oct3, LinkPlatform.IOS),
        )
    }

    @Test
    fun explicitTargetsOfferOnlyThatKind() {
        // when & then
        assertEquals(
            listOf(Web("https://missa.cbck.or.kr/DailyMissa/20261003")),
            launchPlan(OfficialLink.DAILY_MISSAL, oct3, LinkPlatform.ANDROID, LinkTarget.WEB),
        )
        assertEquals(
            listOf(Store("market://details?id=kr.or.catholic.bible"), Store("https://play.google.com/store/apps/details?id=kr.or.catholic.bible")),
            launchPlan(OfficialLink.BIBLE, oct3, LinkPlatform.ANDROID, LinkTarget.STORE),
        )
        assertEquals(listOf(Web("https://bible.cbck.or.kr/")), launchPlan(OfficialLink.BIBLE, oct3, LinkPlatform.IOS, LinkTarget.WEB))
        assertEquals(
            listOf(Store("https://apps.apple.com/kr/app/id346753847")),
            launchPlan(OfficialLink.DAILY_MISSAL, oct3, LinkPlatform.IOS, LinkTarget.STORE),
        )
    }

    @Test
    fun theBibleLinkDoesNotDependOnTheDate() {
        // when & then
        assertEquals(
            launchPlan(OfficialLink.BIBLE, oct3, LinkPlatform.ANDROID),
            launchPlan(OfficialLink.BIBLE, LocalDate(2030, 6, 1), LinkPlatform.ANDROID),
        )
    }
}
