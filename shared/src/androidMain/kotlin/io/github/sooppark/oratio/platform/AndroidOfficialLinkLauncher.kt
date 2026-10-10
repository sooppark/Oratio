package io.github.sooppark.oratio.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.datetime.LocalDate

/**
 * 애플리케이션 컨텍스트에서 액티비티를 시작한다(그래서 NEW_TASK). 공식 앱이 설치되어 있는지 보려면
 * 매니페스트의 `<queries>`에 그 패키지가 있어야 한다(Android 11+).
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
                // 처리할 앱이 없다(예: 브라우저나 Play 스토어가 없음): 다음 단계를 시도한다.
            }
        }
        return OpenResult.Failed
    }
}
