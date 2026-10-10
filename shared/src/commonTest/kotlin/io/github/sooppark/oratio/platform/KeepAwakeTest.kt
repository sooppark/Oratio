package io.github.sooppark.oratio.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class KeepAwakeTest {

    @Test
    fun theScreenStaysOnUntilTheLastHolderLeaves() {
        // given
        val holders = KeepAwakeHolders()
        val flags = mutableListOf<Boolean>()

        // when: 기도 중 → 뒤로 → "이어서 바치기"가 크로스페이드 안에서 일어난다. 새 화면이 먼저 잡고 나서 옛 화면이 놓는다.
        flags += holders.acquire()
        flags += holders.acquire()
        flags += holders.release()
        // 이어서 사용자가 기도 화면을 완전히 떠난다.
        flags += holders.release()
        // 남는 release가 한 번 더 와도 음수가 되지 않는다. 다음 hold는 여전히 화면을 켜고, 그 release는 끈다.
        flags += holders.release()
        flags += holders.acquire()
        flags += holders.release()

        // then
        assertEquals(listOf(true, true, true, false, false, true, false), flags)
    }

    @Test
    fun eachScreenAppliesTheCountedFlagWhenItLeaves() {
        // given
        val holders = KeepAwakeHolders()
        val flags = mutableListOf<Boolean>()
        val apply: (Boolean) -> Unit = { flags += it }

        // when: 옛 기도 화면의 release가 새 화면의 hold보다 늦게 온다. 화면은 계속 켜져 있다.
        val leaving = holders.hold(apply)
        val entering = holders.hold(apply)
        leaving()

        // then
        assertEquals(listOf(true, true, true), flags)

        // when
        entering()

        // then
        assertEquals(listOf(true, true, true, false), flags)
    }
}
