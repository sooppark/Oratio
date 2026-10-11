package com.soo.oratio.core.designsystem

/**
 * 강조색 묶음이며 순수하게 시각적인 개념이다(docs/03 §2-2).
 *
 * - [Blue]: 앱의 테마 강조색(버튼·선택·진행). 앱은 항상 이것으로 테마를 만든다(2026-10-11 개편).
 * - 나머지: 전례색 배지·견본에만 쓰는 색. 이 모듈은 전례를 모른다. 전례색을 여기에 대응시키는 일
 *   (예: 흰색 → [Gold])은 `shared`의 함수 하나가 맡는다(docs/03 §3-1).
 */
enum class OratioAccent {
    Blue,
    Green,
    Violet,
    Rose,
    Gold,
    Red,
}
