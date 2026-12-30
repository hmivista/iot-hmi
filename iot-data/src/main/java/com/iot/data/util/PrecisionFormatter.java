package com.iot.data.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 数值精度格式化：把 {@code number_format} 落到字符串。
 * <p>取值来自变量模板：{@code INTEGER}、{@code DECIMAL_1..4}、{@code DECIMAL_ALL}。
 * <p>采集上报、计算变量、手工录入三条链路必须共用这一份实现。
 * 之前 {@code DeviceDataDispatcher} 和 {@code CalculatedVariableEngine} 各写了一模一样的
 * {@code formatNumber}，一旦精度规则调整，两边很容易只改一处，导致同一个变量在不同入口
 * 显示的小数位不一致。
 * <p>注意：设备下发（写 PLC）**不走**这里。下发给 PLC 的报文只做数值规范化（去尾零），
 * 按展示精度截断会改变实际写入设备的数值，见 {@code DeviceRuntimeCommandService#validateWritableValue}。
 */
public final class PrecisionFormatter {

    private static final String DECIMAL_PREFIX = "DECIMAL_";
    private static final String DECIMAL_ALL = "DECIMAL_ALL";
    private static final String INTEGER = "INTEGER";

    private PrecisionFormatter() {
    }

    /**
     * 按精度格式化数值。
     *
     * @param value        原始数值，null 直接返回 null
     * @param numberFormat 精度配置；null 或无法识别时按“保留全部有效小数”处理
     * @return 格式化后的字符串，不带科学计数法
     */
    public static String format(BigDecimal value, String numberFormat) {
        if (value == null) {
            return null;
        }
        if (INTEGER.equals(numberFormat)) {
            return value.setScale(0, RoundingMode.HALF_UP).toPlainString();
        }
        if (numberFormat != null && numberFormat.startsWith(DECIMAL_PREFIX)) {
            if (DECIMAL_ALL.equals(numberFormat)) {
                return strip(value);
            }
            try {
                int scale = Integer.parseInt(numberFormat.substring(DECIMAL_PREFIX.length()));
                if (scale < 0) {
                    return strip(value);
                }
                return value.setScale(scale, RoundingMode.HALF_UP).toPlainString();
            } catch (NumberFormatException ignored) {
                // 非法配置不该让采集链路失败，退化成保留全部小数
            }
        }
        return strip(value);
    }

    /**
     * 数值字符串的便捷入口。
     *
     * @throws NumberFormatException 入参不是合法数值时抛出，由调用方转成业务提示
     */
    public static String format(String raw, String numberFormat) {
        if (raw == null) {
            return null;
        }
        return format(new BigDecimal(raw.trim()), numberFormat);
    }

    /** 去掉尾部多余的 0，且不用科学计数法（100 不能写成 1E+2）。 */
    private static String strip(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}