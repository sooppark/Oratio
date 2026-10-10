package io.github.sooppark.oratio.core.liturgy

/** 주일 독서 주기(docs/04 §7-7): 전례력 연도 % 3 — 1 = A (가해), 2 = B (나해), 0 = C (다해). */
enum class SundayCycle { A, B, C }

/** 평일 독서 주기(docs/04 §7-7): 전례력 연도가 홀수면 I (1해), 짝수면 II (2해). */
enum class WeekdayCycle { I, II }
