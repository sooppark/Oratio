package io.github.sooppark.oratio.feature.rosary

import kotlin.test.assertTrue

/**
 * Words that blame the person praying (design review D-7, the list F3 uses too). Rosary copy is
 * warm 해요체: a stop is "이어서 바치기", never a failure.
 */
internal val GuiltWords = listOf(
    "실패", "끊", "놓치", "놓친", "놓쳤", "놓침", "밀림", "밀린", "밀렸", "밀려",
    "미뤘", "미룬", "늦었", "늦게", "빠뜨", "빼먹", "못 했", "못했",
)

internal fun assertNoGuiltWords(copy: Collection<String>) {
    assertTrue(copy.isNotEmpty())
    copy.forEach { text -> GuiltWords.forEach { word -> assertTrue(word !in text, "'$word' in \"$text\"") } }
}
