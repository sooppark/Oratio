package com.soo.oratio.platform.reminder

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 알람 방식의 API 레벨별 분기를 확인한다(docs/04 §5-1, docs/02 §8-6 임시 규칙 P5). 정확한 알람 권한은
 * Android 12(API 31)부터라서 그보다 낮으면 권한 값과 상관없이 EXACT이고, 31 이상은 권한이 있을 때만 EXACT이다.
 * 순수 함수라서 호스트에서 Android 프레임워크를 호출하지 않는다.
 */
class AlarmModeTest {

    /** API 31 미만에는 정확한 알람 권한이 없다. `canScheduleExactAlarms()`가 무엇이든 정확한 알람을 건다. */
    @Test
    fun exactBelowApi31WhateverThePermissionSays() {
        listOf(26, 30).forEach { sdk ->
            listOf(true, false).forEach { canExact ->
                // when
                val mode = alarmMode(sdk, canExact)

                // then
                assertEquals(AlarmMode.EXACT, mode, "sdk=$sdk canExact=$canExact")
            }
        }
    }

    /** API 31 이상은 권한이 있으면 정확한 알람, 없으면 Doze 중에도 울리는 어긋날 수 있는 알람이다. */
    @Test
    fun exactFromApi31OnlyWhenThePermissionIsGranted() {
        listOf(31, 34, 36).forEach { sdk ->
            // when & then
            assertEquals(AlarmMode.EXACT, alarmMode(sdk, canScheduleExact = true), "sdk=$sdk granted")
            assertEquals(AlarmMode.INEXACT_IDLE, alarmMode(sdk, canScheduleExact = false), "sdk=$sdk denied")
        }
    }
}
