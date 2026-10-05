package io.github.sooppark.oratio.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The API-level branches of the Android vibration (docs/04 §5-4). Expected effect ids are the
 * platform's constant values (`javap -constants` on android.jar: CLICK 0, DOUBLE_CLICK 1, TICK 2,
 * HEAVY_CLICK 5, DEFAULT_AMPLITUDE −1), written as numbers so the test does not share the code's
 * names. Pure: no Android framework call runs on the host.
 */
class AndroidVibrationPlanTest {

    @Test
    fun predefinedEffectsFromApi29() {
        listOf(29, 33, 36).forEach { sdk ->
            listOf(true, false).forEach { amplitude ->
                assertEquals(VibrationPlan.Predefined(2), androidVibrationPlan(HapticPattern.LIGHT, sdk, amplitude))
                assertEquals(VibrationPlan.Predefined(5), androidVibrationPlan(HapticPattern.MEDIUM, sdk, amplitude))
                assertEquals(VibrationPlan.Predefined(1), androidVibrationPlan(HapticPattern.UNDO, sdk, amplitude))
            }
        }
    }

    @Test
    fun oneShotsAndADoublePulseBeforeApi29WithAndWithoutAmplitudeControl() {
        listOf(26, 28).forEach { sdk ->
            assertEquals(VibrationPlan.OneShot(20, 90), androidVibrationPlan(HapticPattern.LIGHT, sdk, hasAmplitudeControl = true))
            assertEquals(VibrationPlan.OneShot(60, 255), androidVibrationPlan(HapticPattern.MEDIUM, sdk, hasAmplitudeControl = true))
            // Without amplitude control the length alone tells LIGHT and MEDIUM apart.
            assertEquals(VibrationPlan.OneShot(20, -1), androidVibrationPlan(HapticPattern.LIGHT, sdk, hasAmplitudeControl = false))
            assertEquals(VibrationPlan.OneShot(60, -1), androidVibrationPlan(HapticPattern.MEDIUM, sdk, hasAmplitudeControl = false))
            // Undo: two 20 ms pulses, 80 ms apart.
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
            val withAmplitude = androidVibrationPlan(HapticPattern.SUCCESS, sdk, hasAmplitudeControl = true) as VibrationPlan.Waveform
            assertEquals(listOf(0L, 40L, 90L, 40L, 90L, 120L), withAmplitude.timings)
            val beats = withAmplitude.amplitudes.orEmpty().filter { it > 0 }
            assertEquals(3, beats.size)
            assertTrue(beats.zipWithNext().all { (a, b) -> a < b }, "rising: $beats")

            val plain = androidVibrationPlan(HapticPattern.SUCCESS, sdk, hasAmplitudeControl = false) as VibrationPlan.Waveform
            assertEquals(withAmplitude.timings, plain.timings)
            assertEquals(null, plain.amplitudes)
        }
    }
}
