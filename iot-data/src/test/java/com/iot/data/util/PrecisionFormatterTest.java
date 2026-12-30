package com.iot.data.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 数值精度格式化的行为约束。
 * <p>这些用例锁住三件事：四舍五入的方向、DECIMAL_ALL 的语义、以及不出现科学计数法。
 */
class PrecisionFormatterTest {

    @Test
    void 整数按四舍五入取整() {
        assertEquals("13", PrecisionFormatter.format(new BigDecimal("12.5"), "INTEGER"));
        assertEquals("12", PrecisionFormatter.format(new BigDecimal("12.49"), "INTEGER"));
        assertEquals("13", PrecisionFormatter.format(new BigDecimal("12.999"), "INTEGER"));
    }

    @Test
    void 保留两位小数并四舍五入() {
        assertEquals("12.35", PrecisionFormatter.format(new BigDecimal("12.345"), "DECIMAL_2"));
        assertEquals("12.34", PrecisionFormatter.format(new BigDecimal("12.344"), "DECIMAL_2"));
        assertEquals("12.30", PrecisionFormatter.format(new BigDecimal("12.3"), "DECIMAL_2"));
    }

    @Test
    void 保留一位和四位() {
        assertEquals("12.1", PrecisionFormatter.format(new BigDecimal("12.05"), "DECIMAL_1"));
        assertEquals("12.3457", PrecisionFormatter.format(new BigDecimal("12.34565"), "DECIMAL_4"));
    }

    @Test
    void DECIMAL_ALL保留全部有效小数且去掉尾部零() {
        assertEquals("12.34", PrecisionFormatter.format(new BigDecimal("12.3400"), "DECIMAL_ALL"));
        // S7 REAL 的典型精度噪声：DECIMAL_ALL 就是要原样展示
        assertEquals("12.300000190734863",
                PrecisionFormatter.format(new BigDecimal("12.300000190734863"), "DECIMAL_ALL"));
    }

    @Test
    void 未配置精度时不去截断() {
        assertEquals("12.345678", PrecisionFormatter.format(new BigDecimal("12.345678"), null));
        assertEquals("12.345678", PrecisionFormatter.format(new BigDecimal("12.345678"), ""));
    }

    @Test
    void 非法精度配置退化为保留全部小数() {
        assertEquals("1.5", PrecisionFormatter.format(new BigDecimal("1.50"), "DECIMAL_X"));
        assertEquals("1.5", PrecisionFormatter.format(new BigDecimal("1.50"), "DECIMAL_"));
    }

    @Test
    void 不出科学计数法() {
        // stripTrailingZeros 会把 100 变成 1E+2，输出必须是 100
        assertEquals("100", PrecisionFormatter.format(new BigDecimal("100"), "DECIMAL_ALL"));
        assertEquals("1000", PrecisionFormatter.format(new BigDecimal("1000.00"), null));
        assertEquals("0", PrecisionFormatter.format(new BigDecimal("0.000"), "DECIMAL_ALL"));
    }

    @Test
    void 负数与零() {
        assertEquals("-12.35", PrecisionFormatter.format(new BigDecimal("-12.345"), "DECIMAL_2"));
        assertEquals("0", PrecisionFormatter.format(new BigDecimal("0"), "INTEGER"));
        assertEquals("0.00", PrecisionFormatter.format(new BigDecimal("0"), "DECIMAL_2"));
    }

    @Test
    void 空值安全() {
        assertNull(PrecisionFormatter.format((BigDecimal) null, "DECIMAL_2"));
        assertNull(PrecisionFormatter.format((String) null, "DECIMAL_2"));
    }

    @Test
    void 字符串入口自动去空格() {
        assertEquals("12.35", PrecisionFormatter.format(" 12.345 ", "DECIMAL_2"));
    }

    @Test
    void 字符串入口遇到非数值抛出() {
        assertThrows(NumberFormatException.class,
                () -> PrecisionFormatter.format("abc", "DECIMAL_2"));
    }
}