package io.github.sooppark.oratio

import android.app.Application
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.createAppGraph

/**
 * Owns the app graph for the whole process, so the database and the settings DataStore are
 * created once (DataStore allows a single instance per file) and survive Activity recreation.
 */
class OratioApplication : Application() {
    val graph: AppGraph by lazy { createAppGraph(this) }
}
