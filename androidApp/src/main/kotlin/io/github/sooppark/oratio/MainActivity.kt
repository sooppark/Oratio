package io.github.sooppark.oratio

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * 프로세스 전체의 그래프([OratioApplication])로 [App]을 호스팅한다. 엣지 투 엣지이며, 시스템 바는 App()이 그 뒤에
 * 칠하는 종이 위에서 투명하다. 첫 바 스타일은 시스템 다크 설정을 따르고(App()이 설정을 읽기 전 프레임을 덮는다),
 * 그 뒤로는 App()의 SystemBarsEffect가 바 아이콘을 정해진 앱 테마(나 › 화면 모드)에 맞춘다.
 *
 * 뒤로 가기는 오늘의 루트에 이를 때까지 App() 안(Navigation 3)에서 처리한다. 거기서는 시스템으로 넘어가
 * 태스크를 백그라운드로 보낸다.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val barStyle = if (night == Configuration.UI_MODE_NIGHT_YES) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        super.onCreate(savedInstanceState)

        val graph = (application as OratioApplication).graph
        setContent {
            App(graph)
        }
    }
}
