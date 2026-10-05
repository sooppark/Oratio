package io.github.sooppark.oratio

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * Hosts [App] with the process-wide graph from [OratioApplication]. Edge to edge, with transparent
 * system bars over the paper that App() paints behind them. The first bar style follows the system
 * dark setting (covering the frames before App() has read the settings); from then on App()'s
 * SystemBarsEffect keeps the bar icons in the resolved app theme (나 › 화면 모드).
 *
 * Back is handled inside App() (Navigation 3) until 오늘's root; there it falls through to the
 * system, which moves the task to the background.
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
