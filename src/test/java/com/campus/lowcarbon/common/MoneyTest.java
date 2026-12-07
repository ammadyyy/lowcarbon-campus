package com.campus.lowcarbon.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 金额格式化工具：界面、控制台、CSV 三处共用同一套规则。 */
class MoneyTest {

    @Test
    @DisplayName("整数金额不带小数位")
    void formatIntegerDropsDecimals() {
        assertEquals("25 元", Money.format(new BigDecimal("25.00")));
        assertEquals("0 元", Money.format(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("非整数金额保留两位并按四舍五入")
    void formatDecimalsUsesTwoPlaces() {
        assertEquals("45.50 元", Money.format(new BigDecimal("45.5")));
        assertEquals("19.99 元", Money.format(new BigDecimal("19.994")));
    }

    @Test
    @DisplayName("null 金额显示为短横线")
    void formatNull() {
        assertEquals("-", Money.format(null));
        assertEquals("", Money.plain(null));
    }

    @Test
    @DisplayName("CSV 用纯数字，不带单位和尾零")
    void plainIfForCsv() {
        assertEquals("45.5", Money.plain(new BigDecimal("45.50")));
        assertEquals("25", Money.plain(new BigDecimal("25.00")));
        assertEquals("0", Money.plain(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("解析空串为零，其余交给校验器")
    void parse() {
        assertEquals(BigDecimal.ZERO, Money.parse(""));
        assertEquals(BigDecimal.ZERO, Money.parse(null));
        assertEquals(new BigDecimal("12.30"), Money.parse(" 12.30 "));
        assertThrows(ValidationException.class, () -> Money.parse("-1"));
        assertThrows(ValidationException.class, () -> Money.parse("abc"));
    }

    @Test
    @DisplayName("百分比保留一位小数")
    void percent() {
        assertEquals("62.5%", Money.percent(0.625));
        assertEquals("100.0%", Money.percent(1.0));
        assertEquals("0.0%", Money.percent(0.0));
    }
}
