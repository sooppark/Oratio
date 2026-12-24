package com.soo.oratio.app.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import com.soo.oratio.core.data.rosary.RosaryMystery
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 백 스택은 [appSavedStateConfiguration]으로 저장된다(Android는 구성 변경과 프로세스 종료,
 * iOS는 리플렉션이 없다). 그래서 모든 key는 `NavKey`로 왕복해도 그대로여야 한다.
 */
class AppKeyTest {
    private val json = Json { serializersModule = appSavedStateConfiguration.serializersModule }
    private val navKey = PolymorphicSerializer(NavKey::class)

    // 한 줄에 key 하나, 기능마다 한 묶음으로 둔다. 기능끼리 서로의 줄을 건드리지 않고 key를 더할 수 있다.
    private val allKeys: List<AppKey> = listOf(
        // 탭 루트와 나 탭의 화면
        TodayKey,
        PrayKey,
        TogetherKey,
        MeKey,
        SettingsKey,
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
        PrayerDetailKey("hail-mary"),

        // F5 알림
        ReminderSettingsKey,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun theListBelowCoversEveryKey() {
        // when: sealed 직렬화기의 두 번째 요소는 하위 클래스 목록이다. 여기에 없는 새 key는 실패한다.
        val registered = AppKey.serializer().descriptor.getElementDescriptor(1).elementNames.toSet()

        // then
        assertEquals(registered, allKeys.map { serialNameOf(it) }.toSet())
    }

    @Test
    fun everyKeyRoundTripsAsANavKey() {
        allKeys.forEach { key ->
            // when
            val encoded = json.encodeToString(navKey, key)
            val decoded = json.decodeFromString(navKey, encoded)

            // then
            assertEquals(key, decoded, encoded)
        }
    }

    @Test
    fun aBackStackRoundTripsInOrder() {
        // given
        val serializer = NavBackStackSerializer(navKey)
        val stack = NavBackStack<NavKey>(MeKey, SettingsKey, LicensesKey)

        // when
        val restored = json.decodeFromString(serializer, json.encodeToString(serializer, stack))

        // then
        assertEquals(listOf<NavKey>(MeKey, SettingsKey, LicensesKey), restored.toList())
    }

    /** [key]에 기록되는 다형성 타입 이름이다. */
    private fun serialNameOf(key: AppKey): String =
        json.encodeToJsonElement(navKey, key).jsonObject.getValue("type").jsonPrimitive.content
}
