package io.github.sooppark.oratio.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.datetime.LocalDate

/**
 * Starts activities from the application context (hence NEW_TASK). Seeing whether the official
 * apps are installed needs their packages in the manifest's `<queries>` (Android 11+).
 */
internal class AndroidOfficialLinkLauncher(private val context: Context) : OfficialLinkLauncher {
    override suspend fun open(link: OfficialLink, date: LocalDate, target: LinkTarget): OpenResult {
        for (step in launchPlan(link, date, LinkPlatform.ANDROID, target)) {
            val intent = when (step) {
                is LaunchStep.AndroidApp -> context.packageManager.getLaunchIntentForPackage(step.packageName) ?: continue
                is LaunchStep.Web -> Intent(Intent.ACTION_VIEW, Uri.parse(step.url))
                is LaunchStep.Store -> Intent(Intent.ACTION_VIEW, Uri.parse(step.url))
            }
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return OpenResult.Opened(step)
            } catch (_: ActivityNotFoundException) {
                // No handler (e.g. no browser or no Play Store): try the next step.
            }
        }
        return OpenResult.Failed
    }
}
