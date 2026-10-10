package io.github.sooppark.oratio.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Android 진동의 API 레벨별 분기를 확인한다(docs/04 §5-4). 기대하는 효과 id는 플랫폼 상수 값이다
 * (android.jar에 `javap -constants`를 쓴 결과: CLICK 0, DOUBLE_CLICK 1, TICK 2,
 * HEAVY_CLICK 5, DEFAULT_AMPLITUDE −1). 테스트가 코드와 이름을 공유하지 않도록 숫자로 적었다.
 * 순수 함수라서 호스트에서 Android 프레임워크를 호출하지 않는다.
 */
class AndroidVibrationPlanTest {

    @Test
    fun predefinedEffectsFromApi29() {
        listOf(29, 33, 36).forEach { sdk ->
            listOf(true, false).forEach { amplitude ->
                // when & then
                assertEquals(VibrationPlan.Predefined(2), androidVibrationPlan(HapticPattern.LIGHT, sdk, amplitude))
                assertEquals(VibrationPlan.Predefined(5), androidVibrationPlan(HapticPattern.MEDIUM, sdk, amplitude))
                assertEquals(VibrationPlan.Predefined(1), androidVibrationPlan(HapticPattern.UNDO, sdk, amplitude))
            }
        }
    }

    @Test
    fun oneShotsAndADoublePulseBeforeApi29WithAndWithoutAmplitudeControl() {
        listOf(26, 28).forEach { sdk ->
            // when & then
            assertEquals(VibrationPlan.OneShot(20, 90), androidVibrationPlan(HapticPattern.LIGHT, sdk, hasAmplitudeControl = true))
            assertEquals(VibrationPlan.OneShot(60, 255), androidVibrationPlan(HapticPattern.MEDIUM, sdk, hasAmplitudeControl = true))
            // 진폭 제어가 없으면 길이만으로 LIGHT와 MEDIUM을 구분한다.
            assertEquals(VibrationPlan.OneShot(20, -1), androidVibrationPlan(HapticPattern.LIGHT, sdk, hasAmplitudeControl = false))
            assertEquals(VibrationPlan.OneShot(60, -1), androidVibrationPlan(HapticPattern.MEDIUM, sdk, hasAmplitudeControl = false))
            // Undo는 20 ms 펄스 두 번을 80 ms 간격으로 낸다.
            assertEquals(
                VibrationPlan.Waveform(listOf(0L, 20L, 80L, 20L), listOf(0, 120, 0, 120)),
                androidVibrationPlan(HapticPattern.UNDO, sdk, hasAmplitudeControl = true),
            )
            assertEquals(
                VibrationPlan.Waveform(listOf(0L, 20L, 80L, 20L), null),
                androidVibrationPlan(HapticPattern.UNDO, sdk, hasAmplitudeControl = false),
            )
        }
    }

    @Test
    fun successIsThreeRisingBeatsOnEveryLevel() {
        listOf(26, 28, 29, 33, 36).forEach { sdk ->
            // when
            val withAmplitude = androidVibrationPlan(HapticPattern.SUCCESS, sdk, hasAmplitudeControl = true) as VibrationPlan.Waveform

            // then
            assertEquals(listOf(0L, 40L, 90L, 40L, 90L, 120L), withAmplitude.timings)
            val beats = withAmplitude.amplitudes.orEmpty().filter { it > 0 }
            assertEquals(3, beats.size)
            assertTrue(beats.zipWithNext().all { (a, b) -> a < b }, "rising: $beats")

            // when
            val plain = androidVibrationPlan(HapticPattern.SUCCESS, sdk, hasAmplitudeControl = false) as VibrationPlan.Waveform

            // then
            assertEquals(withAmplitude.timings, plain.timings)
            assertEquals(null, plain.amplitudes)
        }
    }
}
