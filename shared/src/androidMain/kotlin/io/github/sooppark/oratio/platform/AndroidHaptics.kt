package io.github.sooppark.oratio.platform

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** What to hand the [Vibrator] for one pattern; chosen by the pure [androidVibrationPlan]. */
internal sealed interface VibrationPlan {
    /** `VibrationEffect.createPredefined` (API 29+): the device's own tuned effect. */
    data class Predefined(val effectId: Int) : VibrationPlan

    data class OneShot(val millis: Long, val amplitude: Int) : VibrationPlan

    /** Off/on durations from an "off" start; [amplitudes] null on devices without amplitude control. */
    data class Waveform(val timings: List<Long>, val amplitudes: List<Int>?) : VibrationPlan
}

/**
 * The vibration for [pattern] on API [sdkInt] (docs/04 §5-4). Predefined effects from API 29;
 * before that, one-shots told apart by length, so they differ even without amplitude control.
 *
 * | pattern | API 29+ | API 26–28 |
 * |---|---|---|
 * | LIGHT | EFFECT_TICK | 20 ms |
 * | MEDIUM | EFFECT_HEAVY_CLICK | 60 ms (3× longer) |
 * | SUCCESS | three rising beats | the same |
 * | UNDO | EFFECT_DOUBLE_CLICK | two 20 ms pulses |
 */
internal fun androidVibrationPlan(pattern: HapticPattern, sdkInt: Int, hasAmplitudeControl: Boolean): VibrationPlan {
    val predefined = sdkInt >= Build.VERSION_CODES.Q
    fun amplitude(value: Int) = if (hasAmplitudeControl) value else VibrationEffect.DEFAULT_AMPLITUDE
    return when (pattern) {
        HapticPattern.LIGHT ->
            if (predefined) VibrationPlan.Predefined(VibrationEffect.EFFECT_TICK) else VibrationPlan.OneShot(20, amplitude(90))
        HapticPattern.MEDIUM ->
            if (predefined) VibrationPlan.Predefined(VibrationEffect.EFFECT_HEAVY_CLICK) else VibrationPlan.OneShot(60, amplitude(255))
        HapticPattern.SUCCESS ->
            VibrationPlan.Waveform(listOf(0, 40, 90, 40, 90, 120), listOf(0, 110, 0, 180, 0, 255).takeIf { hasAmplitudeControl })
        HapticPattern.UNDO ->
            if (predefined) {
                VibrationPlan.Predefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            } else {
                VibrationPlan.Waveform(listOf(0, 20, 80, 20), listOf(0, 120, 0, 120).takeIf { hasAmplitudeControl })
            }
    }
}

/**
 * [Haptics] on the device vibrator, with usage MEDIA (docs/02 §8-3 임시 규칙 P11): on API 33+ that
 * follows the "미디어 진동" strength, not the "터치 진동" switch that many people turn off to quiet
 * the keyboard; on older versions the system may still treat short effects as touch feedback.
 * Battery saver still suppresses it ([availability] says so). Needs the VIBRATE permission
 * (androidApp manifest; granted at install).
 */
internal class AndroidHaptics(context: Context) : Haptics {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    private val power: PowerManager? = context.getSystemService(PowerManager::class.java)

    override fun play(pattern: HapticPattern) {
        if (!vibrator.hasVibrator()) return
        val effect = androidVibrationPlan(pattern, Build.VERSION.SDK_INT, vibrator.hasAmplitudeControl()).toEffect()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
        }
    }

    override fun prepare() = Unit

    override fun availability(): HapticAvailability = when {
        !vibrator.hasVibrator() -> HapticAvailability.NO_VIBRATOR
        power?.isPowerSaveMode == true -> HapticAvailability.POWER_SAVING
        else -> HapticAvailability.AVAILABLE
    }
}

// androidVibrationPlan returns Predefined only from API 29, where createPredefined exists.
@SuppressLint("NewApi")
private fun VibrationPlan.toEffect(): VibrationEffect = when (this) {
    is VibrationPlan.Predefined -> VibrationEffect.createPredefined(effectId)
    is VibrationPlan.OneShot -> VibrationEffect.createOneShot(millis, amplitude)
    is VibrationPlan.Waveform ->
        if (amplitudes == null) {
            VibrationEffect.createWaveform(timings.toLongArray(), NO_REPEAT)
        } else {
            VibrationEffect.createWaveform(timings.toLongArray(), amplitudes.toIntArray(), NO_REPEAT)
        }
}

private const val NO_REPEAT = -1
