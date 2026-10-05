package io.github.sooppark.oratio.app.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Back stacks are saved through [appSavedStateConfiguration] (Android: configuration changes and
 * process death; iOS has no reflection), so every key must survive a round trip as a `NavKey`.
 */
class AppKeyTest {
    private val json = Json { serializersModule = appSavedStateConfiguration.serializersModule }
    private val navKey = PolymorphicSerializer(NavKey::class)

    // One key per line, a group per feature, so features add their keys without touching each other's lines.
    private val allKeys: List<AppKey> = listOf(
        // Tab roots and the 나 tab's screens
        TodayKey,
        PrayKey,
        TogetherKey,
        MeKey,
        DesignCatalogKey,
        LicensesKey,

        // F2 묵주기도
        RosaryKey(),
        RosaryKey(RosaryMystery.SORROWFUL),
        RosaryPrayingKey,

        // F3 54일·9일기도
        NovenaKey,
        NovenaFormKey(NovenaFormMode.NEW),
        NovenaFormKey(NovenaFormMode.IMPORT),
        NovenaDetailKey(1),
        NovenaIntentionKey(1),
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun theListBelowCoversEveryKey() {
        // A sealed serializer's second element lists its subclasses: a new key without a case here fails.
        val registered = AppKey.serializer().descriptor.getElementDescriptor(1).elementNames.toSet()
        assertEquals(registered, allKeys.map { serialNameOf(it) }.toSet())
    }

    @Test
    fun everyKeyRoundTripsAsANavKey() {
        allKeys.forEach { key ->
            val encoded = json.encodeToString(navKey, key)
            assertEquals(key, json.decodeFromString(navKey, encoded), encoded)
        }
    }

    @Test
    fun aBackStackRoundTripsInOrder() {
        val serializer = NavBackStackSerializer(navKey)
        val stack = NavBackStack<NavKey>(MeKey, LicensesKey, DesignCatalogKey)
        val restored = json.decodeFromString(serializer, json.encodeToString(serializer, stack))
        assertEquals(listOf<NavKey>(MeKey, LicensesKey, DesignCatalogKey), restored.toList())
    }

    /** The polymorphic type name written for [key]. */
    private fun serialNameOf(key: AppKey): String =
        json.encodeToJsonElement(navKey, key).jsonObject.getValue("type").jsonPrimitive.content
}
