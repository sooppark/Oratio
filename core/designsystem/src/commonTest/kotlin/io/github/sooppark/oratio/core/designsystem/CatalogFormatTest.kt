package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

/** 디자인 카탈로그의 값 표기 형식을 확인한다. */
class CatalogFormatTest {

    /** 색은 `#` 뒤에 대문자 여섯 자리 16진수로 적는다. */
    @Test
    fun hexIsUppercaseSixDigits() {
        // when & then
        assertEquals("#FAF7F0", Color(0xFFFAF7F0).hex())
        assertEquals("#000000", Color.Black.hex())
        assertEquals("#0A0B0C", Color(0xFF0A0B0C).hex())
    }

    /** 대비 비율은 소수 둘째 자리까지 적는다. */
    @Test
    fun ratioHasTwoDecimals() {
        // when & then
        assertEquals("21.00:1", formatRatio(21.0))
        assertEquals("4.50:1", formatRatio(4.5))
        assertEquals("14.17:1", formatRatio(14.1666))
        assertEquals("1.05:1", formatRatio(1.049))
    }

    /** 값은 소수 첫째 자리까지 적는다. */
    @Test
    fun oneDecimal() {
        // when & then
        assertEquals("28.0", formatOneDecimal(28f))
        assertEquals("33.6", formatOneDecimal(33.6f))
        assertEquals("0.9", formatOneDecimal(0.9f))
    }
}
