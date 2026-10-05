package io.github.sooppark.oratio.platform

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** Official CBCK services the app links to instead of carrying their text (docs/04 §5-7). */
internal enum class OfficialLink { DAILY_MISSAL, BIBLE }

/** What to try: [AUTO] = official app → web → store; [WEB] / [STORE] = only that (the failure card's buttons). */
internal enum class LinkTarget { AUTO, WEB, STORE }

internal enum class LinkPlatform { ANDROID, IOS }

/** One attempt in a [launchPlan]. */
internal sealed interface LaunchStep {
    /** Launch the installed Android app (needs a `<queries>` entry in the app manifest). */
    data class AndroidApp(val packageName: String) : LaunchStep

    data class Web(val url: String) : LaunchStep

    data class Store(val url: String) : LaunchStep
}

internal sealed interface OpenResult {
    data class Opened(val step: LaunchStep) : OpenResult

    /** Nothing could be opened (no browser, no store). The UI offers 웹에서 열기 / 스토어에서 받기. */
    data object Failed : OpenResult
}

/** Opens an [OfficialLink] by trying its [launchPlan] in order. Platform implementations in androidMain/iosMain. */
internal interface OfficialLinkLauncher {
    /** @param date the day to open in 매일미사 (the calendar date shown in the header); ignored for the Bible. */
    suspend fun open(link: OfficialLink, date: LocalDate, target: LinkTarget = LinkTarget.AUTO): OpenResult
}

/** Addresses confirmed to resolve on 2026-10-03 (one HEAD request each; no content fetched). */
internal object OfficialLinks {
    const val DAILY_MISSAL_ROOT = "https://missa.cbck.or.kr/"
    const val BIBLE_WEB = "https://bible.cbck.or.kr/"

    const val DAILY_MISSAL_ANDROID_PACKAGE = "pk.catholic.missa"
    const val BIBLE_ANDROID_PACKAGE = "kr.or.catholic.bible"

    /** App Store ids: 매일미사 and 가톨릭성경. iOS URL schemes are unknown, so iOS never launches the app directly. */
    const val DAILY_MISSAL_APP_STORE_ID = "id346753847"
    const val BIBLE_APP_STORE_ID = "id351056793"

    /** The 매일미사 page of [date]: `https://missa.cbck.or.kr/DailyMissa/yyyyMMdd`. */
    fun dailyMissalUrl(date: LocalDate): String =
        "${DAILY_MISSAL_ROOT}DailyMissa/${date.year.pad(4)}${date.month.number.pad(2)}${date.day.pad(2)}"

    fun webUrl(link: OfficialLink, date: LocalDate): String = when (link) {
        OfficialLink.DAILY_MISSAL -> dailyMissalUrl(date)
        OfficialLink.BIBLE -> BIBLE_WEB
    }

    fun androidPackage(link: OfficialLink): String = when (link) {
        OfficialLink.DAILY_MISSAL -> DAILY_MISSAL_ANDROID_PACKAGE
        OfficialLink.BIBLE -> BIBLE_ANDROID_PACKAGE
    }

    fun appStoreUrl(link: OfficialLink): String = "https://apps.apple.com/kr/app/" + when (link) {
        OfficialLink.DAILY_MISSAL -> DAILY_MISSAL_APP_STORE_ID
        OfficialLink.BIBLE -> BIBLE_APP_STORE_ID
    }

    private fun Int.pad(length: Int): String = toString().padStart(length, '0')
}

/**
 * The ordered attempts for opening [link] on [platform]. Pure, so the order is unit-tested.
 *
 * - Android: installed app → web → Play Store app (`market://`) → Play Store web.
 * - iOS: web (a universal link opens the official app if it claims the address) → App Store.
 */
internal fun launchPlan(
    link: OfficialLink,
    date: LocalDate,
    platform: LinkPlatform,
    target: LinkTarget = LinkTarget.AUTO,
): List<LaunchStep> {
    val web = LaunchStep.Web(OfficialLinks.webUrl(link, date))
    return when (platform) {
        LinkPlatform.ANDROID -> {
            val pkg = OfficialLinks.androidPackage(link)
            val stores = listOf(
                LaunchStep.Store("market://details?id=$pkg"),
                LaunchStep.Store("https://play.google.com/store/apps/details?id=$pkg"),
            )
            when (target) {
                LinkTarget.AUTO -> listOf(LaunchStep.AndroidApp(pkg), web) + stores
                LinkTarget.WEB -> listOf(web)
                LinkTarget.STORE -> stores
            }
        }
        LinkPlatform.IOS -> {
            val store = LaunchStep.Store(OfficialLinks.appStoreUrl(link))
            when (target) {
                LinkTarget.AUTO -> listOf(web, store)
                LinkTarget.WEB -> listOf(web)
                LinkTarget.STORE -> listOf(store)
            }
        }
    }
}
