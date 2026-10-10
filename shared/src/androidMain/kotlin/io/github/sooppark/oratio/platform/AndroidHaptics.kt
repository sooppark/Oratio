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

/** [Vibrator]에 넘길 진동 하나. 순수 함수 [androidVibrationPlan]이 고른다. */
internal sealed interface VibrationPlan {
    /** `VibrationEffect.createPredefined`(API 29+): 기기가 직접 조정해 둔 효과. */
    data class Predefined(val effectId: Int) : VibrationPlan

    data class OneShot(val millis: Long, val amplitude: Int) : VibrationPlan

    /** "꺼짐"에서 시작하는 꺼짐/켜짐 길이. 진폭 조절이 없는 기기에서는 [amplitudes]가 null. */
    data class Waveform(val timings: List<Long>, val amplitudes: List<Int>?) : VibrationPlan
}

/**
 * API [sdkInt]에서 [pattern]에 쓰는 진동(docs/04 §5-4). API 29부터는 미리 정의된 효과를 쓰고,
 * 그 전에는 길이로 구분한 단발 진동을 써서 진폭 조절이 없어도 서로 다르게 느껴진다.
 *
 * | 패턴 | API 29+ | API 26–28 |
 * |---|---|---|
 * | LIGHT | EFFECT_TICK | 20 ms |
 * | MEDIUM | EFFECT_HEAVY_CLICK | 60 ms (3배 길게) |
 * | SUCCESS | 점점 세지는 세 박 | 같음 |
 * | UNDO | EFFECT_DOUBLE_CLICK | 20 ms 두 번 |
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
 * 기기 진동기에 용도 MEDIA로 내보내는 [Haptics](docs/02 §8-3 임시 규칙 P11): API 33+에서는
 * 많은 사람이 키보드 소리를 줄이려고 끄는 "터치 진동" 스위치가 아니라 "미디어 진동" 세기를
 * 따른다. 더 낮은 버전에서는 짧은 효과를 시스템이 터치 피드백으로 취급할 수 있다.
 * 절전 모드는 여전히 진동을 막는다([availability]가 그렇게 알린다). VIBRATE 권한이 필요하다
 * (androidApp 매니페스트, 설치 시 부여).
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

// androidVibrationPlan은 createPredefined가 있는 API 29부터만 Predefined를 돌려준다.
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
