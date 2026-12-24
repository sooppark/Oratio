package com.soo.oratio.platform

import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * API 33+는 POST_NOTIFICATIONS 런타임 권한을 요청한다. 이미 허용돼 있으면 대화상자 없이 true를 알리고,
 * 거부를 되돌릴 수 없는 상태(두 번 거부)면 대화상자 없이 곧바로 false가 온다. API 32 이하에는 그 권한이 없어서
 * 사용자가 시스템 설정에서 알림을 켜 두었는지만 읽는다.
 */
@Composable
internal actual fun rememberNotificationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    // 요청이 끝났을 때 가장 최근 콜백을 부른다(화면이 다시 그려지거나 액티비티가 다시 만들어져도).
    val latest by rememberUpdatedState(onResult)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return remember(context) {
            { latest(context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()) }
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> latest(granted) }
    return remember(context, launcher) {
        {
            if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                latest(true)
            } else {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
