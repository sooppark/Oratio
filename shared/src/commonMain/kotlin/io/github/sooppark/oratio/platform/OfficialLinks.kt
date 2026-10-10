package io.github.sooppark.oratio.platform

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** 앱이 본문을 싣는 대신 연결하는 천주교주교회의(CBCK) 공식 서비스(docs/04 §5-7). */
internal enum class OfficialLink { DAILY_MISSAL, BIBLE }

/** 시도할 방식. [AUTO]는 공식 앱 → 웹 → 스토어이고, [WEB]·[STORE]는 그것만 시도한다(실패 카드의 버튼). */
internal enum class LinkTarget { AUTO, WEB, STORE }

internal enum class LinkPlatform { ANDROID, IOS }

/** [launchPlan]의 시도 하나. */
internal sealed interface LaunchStep {
    /** 설치된 Android 앱을 실행한다(앱 매니페스트에 `<queries>` 항목이 필요하다). */
    data class AndroidApp(val packageName: String) : LaunchStep

    data class Web(val url: String) : LaunchStep

    data class Store(val url: String) : LaunchStep
}

internal sealed interface OpenResult {
    data class Opened(val step: LaunchStep) : OpenResult

    /** 아무것도 열 수 없었다(브라우저도 스토어도 없다). UI는 웹에서 열기 / 스토어에서 받기를 제안한다. */
    data object Failed : OpenResult
}

/** [OfficialLink]를 [launchPlan] 순서대로 시도해 연다. 플랫폼별 구현은 androidMain/iosMain에 있다. */
internal interface OfficialLinkLauncher {
    /** @param date 매일미사에서 열 날(머리글에 보이는 달력 날짜). 가톨릭성경에서는 무시한다. */
    suspend fun open(link: OfficialLink, date: LocalDate, target: LinkTarget = LinkTarget.AUTO): OpenResult
}

/** 2026-10-03에 열리는 것을 확인한 주소(각각 HEAD 요청 한 번, 내용은 받지 않았다). */
internal object OfficialLinks {
    const val DAILY_MISSAL_ROOT = "https://missa.cbck.or.kr/"
    const val BIBLE_WEB = "https://bible.cbck.or.kr/"

    const val DAILY_MISSAL_ANDROID_PACKAGE = "pk.catholic.missa"
    const val BIBLE_ANDROID_PACKAGE = "kr.or.catholic.bible"

    /** App Store id: 매일미사와 가톨릭성경. iOS URL 스킴을 알 수 없어서 iOS는 앱을 직접 실행하지 않는다. */
    const val DAILY_MISSAL_APP_STORE_ID = "id346753847"
    const val BIBLE_APP_STORE_ID = "id351056793"

    /** [date]의 매일미사 페이지: `https://missa.cbck.or.kr/DailyMissa/yyyyMMdd`. */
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
 * [platform]에서 [link]를 여는 시도 순서. 순수 함수여서 순서를 단위 테스트한다.
 *
 * - Android: 설치된 앱 → 웹 → Play 스토어 앱(`market://`) → Play 스토어 웹.
 * - iOS: 웹(유니버설 링크가 그 주소를 맡고 있으면 공식 앱이 열린다) → App Store.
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
