package io.github.sooppark.oratio

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * Hosts [App] only. Edge to edge, with transparent system bars over the paper that App() paints
 * behind them; the bar icons follow the system dark setting, which is the theme App() starts in.
 *
 * Limitation (skeleton): the catalog's in-app dark toggle is state inside DesignCatalog and does
 * not reach this Activity, so after toggling it the icons keep the system setting's colour.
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

        setContent {
            App()
        }
    }
}
