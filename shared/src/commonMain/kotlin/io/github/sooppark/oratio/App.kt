package io.github.sooppark.oratio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Temporary literal colours (paper / ink). Replaced by OratioTheme tokens from :core:designsystem.
private val Paper = Color(0xFFFAF7F0)
private val Ink = Color(0xFF2A2521)
private val InkMuted = Color(0xFF5F564D)

/** Shared UI root hosted by MainActivity (Android) and MainViewController (iOS). */
@Composable
fun App() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .safeDrawingPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = "Oratio",
            style = TextStyle(color = Ink, fontSize = 40.sp, fontWeight = FontWeight.SemiBold),
        )
        BasicText(
            text = "KMP skeleton",
            style = TextStyle(color = InkMuted, fontSize = 16.sp),
        )
    }
}
