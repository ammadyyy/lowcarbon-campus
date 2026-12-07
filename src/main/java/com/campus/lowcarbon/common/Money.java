package com.campus.lowcarbon.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 金额与数量的统一格式化工具（迭代四重构新增）。
 * <p>
 * 重构前，"25 元""25.00 元""25.000" 这类展示逻辑散落在 {@code UiContext}、{@code DemoRunner}
 * 与控制台代码里，各写一遍、规则还不一致（同一件 25 元的物品在列表里显示 25 元、在详情里显示
 * 25.00 元）。收敛到这里之后，界面、控制台、CSV 导出共用同一套规则。
 * </p>
 */
public final class Money {

    /** 人民币符号后缀，全系统统一。 */
    public static final String UNIT = " 元";

    private Money() {
    }

    /**
     * 人类可读的价格：整数不带小数（25 元），有小数则保留两位（45.50 元）。
     * <p>null 视为"面议"，返回 {@code -}。</p>
     */
    public static String format(BigDecimal price) {
        if (price == null) {
            return "-";
        }
        BigDecimal normalized = price.stripTrailingZeros();
        if (normalized.scale() <= 0) {
            return normalized.toPlainString() + UNIT;
        }
        return price.setScale(2, RoundingMode.HALF_UP).toPlainString() + UNIT;
    }

    /** 导出/入库用的纯数字文本，不带单位，去掉无意义的尾随零。 */
    public static String plain(BigDecimal price) {
        if (price == null) {
            return "";
        }
        return price.stripTrailingZeros().toPlainString();
    }

    /** 解析用户输入的价格文本，空串按 0 处理。 */
    public static BigDecimal parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        return Validators.parsePrice(text);
    }

    /** 百分比展示：0.5333 → 53.3%。 */
    public static String percent(double ratio) {
        return String.format(java.util.Locale.ROOT, "%.1f%%", ratio * 100.0);
    }
}
