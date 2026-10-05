package io.github.sooppark.oratio.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class KeepAwakeTest {

    @Test
    fun theScreenStaysOnUntilTheLastHolderLeaves() {
        val holders = KeepAwakeHolders()
        val flags = mutableListOf<Boolean>()

        // Praying → back → "이어서 바치기" within the cross-fade: the new screen holds before the old one releases.
        flags += holders.acquire()
        flags += holders.acquire()
        flags += holders.release()
        // Then the user leaves the praying screen for good.
        flags += holders.release()
        // A stray extra release does not go negative: the next hold still turns the screen on and its release off.
        flags += holders.release()
        flags += holders.acquire()
        flags += holders.release()

        assertEquals(listOf(true, true, true, false, false, true, false), flags)
    }
}
