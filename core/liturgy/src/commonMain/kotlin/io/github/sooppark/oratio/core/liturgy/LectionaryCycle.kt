package io.github.sooppark.oratio.core.liturgy

/** Sunday lectionary cycle (docs/04 §7-7): liturgical year % 3 — 1 = A (가해), 2 = B (나해), 0 = C (다해). */
enum class SundayCycle { A, B, C }

/** Weekday lectionary cycle (docs/04 §7-7): odd liturgical year = I (1해), even = II (2해). */
enum class WeekdayCycle { I, II }
