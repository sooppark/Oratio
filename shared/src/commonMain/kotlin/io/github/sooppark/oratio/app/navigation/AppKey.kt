package io.github.sooppark.oratio.app.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

/**
 * Every destination of the app. Back stacks hold these keys and are saved through
 * kotlinx-serialization ([appSavedStateConfiguration]), so a key must be `@Serializable` and
 * carry only serializable arguments. The sealed hierarchy registers every key automatically.
 *
 * Tab roots and feature entry points live in this file. A feature's inner destinations go in a
 * file of their own in this package (for example `NovenaKeys.kt`): a sealed interface accepts
 * subclasses from any file of its package, and features then never edit the same file.
 */
@Serializable
internal sealed interface AppKey : NavKey

/** Root of the 오늘 tab (F1 Today). */
@Serializable
internal data object TodayKey : AppKey

/** Root of the 기도 tab: a card per prayer feature. */
@Serializable
internal data object PrayKey : AppKey

/**
 * F2 묵주기도's start screen, opened from the 기도 tab. [mystery] is the set to preselect (F3 opens
 * the set of a novena's day); null = the prayer day's set (RVM 38). A rosary in progress is always
 * offered first (resume card); starting a different set replaces it after inline confirmation.
 */
@Serializable
internal data class RosaryKey(val mystery: RosaryMystery? = null) : AppKey

/** F3 54일·9일기도, opened from the 기도 tab. */
@Serializable
internal data object NovenaKey : AppKey

/** Root of the 함께 tab (F4 later). */
@Serializable
internal data object TogetherKey : AppKey

/** Root of the 나 tab: settings v0. */
@Serializable
internal data object MeKey : AppKey

/** Design-system catalog (debug builds; reached from 나 › 개발자). */
@Serializable
internal data object DesignCatalogKey : AppKey

/** Open-source licences of the bundled fonts and icons (reached from 나). */
@Serializable
internal data object LicensesKey : AppKey

/**
 * Saves and restores back stacks of [AppKey]s. iOS has no reflection, so every key type is
 * registered for `NavKey` polymorphism here; `rememberNavBackStack` requires this configuration.
 */
@OptIn(ExperimentalSerializationApi::class)
internal val appSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclassesOfSealed<AppKey>()
        }
    }
}
