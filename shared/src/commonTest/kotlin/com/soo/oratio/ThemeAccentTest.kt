package com.soo.oratio

import com.soo.oratio.core.designsystem.OratioAccent
import com.soo.oratio.core.liturgy.LiturgicalColor
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeAccentTest {

    @Test
    fun mapsEachLiturgicalColorToItsAccent() {
        // when & then
        assertEquals(OratioAccent.Green, LiturgicalColor.GREEN.toOratioAccent())
        assertEquals(OratioAccent.Violet, LiturgicalColor.VIOLET.toOratioAccent())
        assertEquals(OratioAccent.Rose, LiturgicalColor.ROSE.toOratioAccent())
        assertEquals(OratioAccent.Gold, LiturgicalColor.WHITE.toOratioAccent())
        assertEquals(OratioAccent.Red, LiturgicalColor.RED.toOratioAccent())
    }

    @Test
    fun everyAccentIsReachedExactlyOnce() {
        // when
        val accents = LiturgicalColor.entries.map { it.toOratioAccent() }

        // then
        assertEquals(OratioAccent.entries.toSet() - OratioAccent.Blue, accents.toSet())
        assertEquals(accents.size, accents.toSet().size)
    }
}
