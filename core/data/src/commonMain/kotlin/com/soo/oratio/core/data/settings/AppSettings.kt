package com.soo.oratio.core.data.settings

import kotlinx.datetime.LocalTime

/** 앱 전체의 라이트·다크 선택. [SYSTEM]은 기기 설정을 따른다. */
enum class ThemeMode(internal val storageId: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
}

/** 매일 체크리스트 항목(F1). [storageId]가 기록과 설정에 저장되는 값이며 순서값(ordinal)은 저장하지 않는다. */
enum class ChecklistItem(val storageId: String) {
    ANGELUS("angelus"),
    MORNING("morning"),
    EVENING("evening"),
    ROSARY("rosary"),
    EXAMEN("examen"),
    ;

    companion object {
        /** [storageId]로 저장된 항목. 이 버전이 모르는 id이면 null. */
        fun fromStorageId(storageId: String): ChecklistItem? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * 삼종기도 알림의 시각(F5). 하루 세 번이며 각각 켜고 끌 수 있다. [storageId]가 설정에 저장되는 값이며
 * 순서값(ordinal)은 저장하지 않는다.
 */
enum class AngelusSlot(val hour: Int, val storageId: String) {
    MORNING(6, "06"),
    NOON(12, "12"),
    EVENING(18, "18"),
    ;

    companion object {
        /** [storageId]로 저장된 슬롯. 이 버전이 모르는 값이면 null. */
        fun fromStorageId(storageId: String): AngelusSlot? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * 사용자 설정(docs/04 §6-2). [SettingsRepository]가 [normalized] 설정만 저장하고 내보내므로 모든 값이
 * 구성상 올바르다.
 *
 * @property prayerScalePercent 앱 안 기도문 글자 배율. [PRAYER_SCALE_RANGE] 안에서 [PRAYER_SCALE_STEP] 단위다.
 * @property prayerDayBoundary 기도일이 시작하는 현지 시각(docs/04 §6-2).
 *   [BOUNDARY_EARLIEST]..[BOUNDARY_LATEST] 안이다.
 * @property angelusReminders 삼종기도 알림을 켠 시각들(F5). 기본은 모두 꺼짐이라 첫 실행에 알림 권한을 묻지 않는다.
 * @property rosaryReminder 묵주기도 알림 시각(F5). 분 단위이며 null이면 꺼짐이다.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false,
    val prayerScalePercent: Int = DEFAULT_PRAYER_SCALE_PERCENT,
    val prayerDayBoundary: LocalTime = DEFAULT_PRAYER_DAY_BOUNDARY,
    val enabledChecklist: Set<ChecklistItem> = DEFAULT_CHECKLIST,
    val angelusReminders: Set<AngelusSlot> = emptySet(),
    val rosaryReminder: LocalTime? = null,
) {
    /** 범위를 벗어난 값을 맞춘다: 배율은 가장 가까운 단계로, 경계는 허용 구간 안으로, 알림 시각은 분 단위로. */
    fun normalized(): AppSettings = copy(
        prayerScalePercent = normalizePrayerScale(prayerScalePercent),
        prayerDayBoundary = normalizeBoundary(prayerDayBoundary),
        rosaryReminder = rosaryReminder?.let { LocalTime(it.hour, it.minute) },
    )

    companion object {
        const val DEFAULT_PRAYER_SCALE_PERCENT: Int = 100
        const val PRAYER_SCALE_STEP: Int = 10
        val PRAYER_SCALE_RANGE: IntRange = 90..200

        val DEFAULT_PRAYER_DAY_BOUNDARY: LocalTime = LocalTime(3, 0)
        val BOUNDARY_EARLIEST: LocalTime = LocalTime(0, 0)
        val BOUNDARY_LATEST: LocalTime = LocalTime(5, 0)

        /** 기본값은 켜짐: 삼종기도와 묵주기도(제품 결정, plan §1). */
        val DEFAULT_CHECKLIST: Set<ChecklistItem> = setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY)

        internal fun normalizePrayerScale(percent: Int): Int {
            val clamped = percent.coerceIn(PRAYER_SCALE_RANGE)
            val steps = (clamped - PRAYER_SCALE_RANGE.first + PRAYER_SCALE_STEP / 2) / PRAYER_SCALE_STEP
            return (PRAYER_SCALE_RANGE.first + steps * PRAYER_SCALE_STEP).coerceAtMost(PRAYER_SCALE_RANGE.last)
        }

        internal fun normalizeBoundary(boundary: LocalTime): LocalTime {
            // 분 단위 정밀도: 초 단위가 있으면 UI에서 경계를 읽기 어렵다.
            val minutes = (boundary.hour * 60 + boundary.minute)
                .coerceIn(BOUNDARY_EARLIEST.minutesOfDay(), BOUNDARY_LATEST.minutesOfDay())
            return LocalTime(minutes / 60, minutes % 60)
        }

        private fun LocalTime.minutesOfDay(): Int = hour * 60 + minute
    }
}
