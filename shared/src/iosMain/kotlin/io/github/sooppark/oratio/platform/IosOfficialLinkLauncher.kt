package io.github.sooppark.oratio.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import kotlin.coroutines.resume

/** `UIApplication.openURL` on the main thread; its completion says whether anything opened. */
internal class IosOfficialLinkLauncher : OfficialLinkLauncher {
    override suspend fun open(link: OfficialLink, date: LocalDate, target: LinkTarget): OpenResult =
        withContext(Dispatchers.Main) {
            for (step in launchPlan(link, date, LinkPlatform.IOS, target)) {
                val url = when (step) {
                    is LaunchStep.Web -> step.url
                    is LaunchStep.Store -> step.url
                    is LaunchStep.AndroidApp -> continue
                }
                val nsUrl = NSURL.URLWithString(url) ?: continue
                if (openUrl(nsUrl)) return@withContext OpenResult.Opened(step)
            }
            OpenResult.Failed
        }

    private suspend fun openUrl(url: NSURL): Boolean = suspendCancellableCoroutine { continuation ->
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>()) { opened ->
            if (continuation.isActive) continuation.resume(opened)
        }
    }
}
