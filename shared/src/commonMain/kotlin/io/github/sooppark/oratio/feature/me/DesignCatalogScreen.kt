package io.github.sooppark.oratio.feature.me

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.sooppark.oratio.app.LocalThemeAccent
import io.github.sooppark.oratio.core.designsystem.DesignCatalog
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioTopBar

/**
 * The design-system catalog (a verification harness, docs/03 §8) under a back bar — iOS has no
 * system back button. Starts in the app's current accent; its own toggles (dark, high contrast,
 * prayer scale) stay inside the catalog and do not change the app or the system bars.
 */
@Composable
internal fun DesignCatalogScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(OratioTheme.colors.paper)) {
        OratioTopBar(title = "디자인 카탈로그", onBack = onBack)
        // The bar above pads the status bar; the catalog pads the remaining safe drawing area itself.
        DesignCatalog(
            initialAccent = LocalThemeAccent.current,
            modifier = Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars),
        )
    }
}

@Preview
@Composable
private fun DesignCatalogScreenPreview() = OratioPreview { DesignCatalogScreen(onBack = {}) }
