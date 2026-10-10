package io.github.sooppark.oratio.core.designsystem

/**
 * 테마의 강조색 묶음이며 순수하게 시각적인 개념이다(docs/03 §2-2).
 *
 * 이 모듈은 전례를 모른다. 전례색을 강조색에 대응시키는 일(예: 흰색 → [Gold])은
 * `shared`의 함수 하나가 맡는다(docs/03 §3-1).
 */
enum class OratioAccent {
    Green,
    Violet,
    Rose,
    Gold,
    Red,
}
