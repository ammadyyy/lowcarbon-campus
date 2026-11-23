package com.campus.lowcarbon.domain;

import java.util.Locale;

import com.campus.lowcarbon.common.ValidationException;

/**
 * 流转记录状态（迭代三）。
 * <p>状态机：待确认 → 交易中 / 已拒绝 / 已取消；交易中 → 已完成 / 已取消；其余为终态。</p>
 */
public enum ExchangeStatus {

    /** 已发起申请，等待物品发布者确认。 */
    PENDING("PENDING", "待确认"),
    /** 发布者已接受，物品进入交易中（LOCKED）。 */
    ACCEPTED("ACCEPTED", "交易中"),
    /** 发布者拒绝申请。 */
    REJECTED("REJECTED", "已拒绝"),
    /** 双方完成交接，物品标记为已完成。 */
    FINISHED("FINISHED", "已完成"),
    /** 申请方撤回，或交易中一方取消。 */
    CANCELED("CANCELED", "已取消");

    private final String code;
    private final String label;

    ExchangeStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String code() {
        return code;
    }

    public String label() {
        return label;
    }

    /**
     * 状态迁移是否合法。
     * <p>终态（已拒绝 / 已完成 / 已取消）不允许再变更。</p>
     */
    public boolean canTransitionTo(ExchangeStatus target) {
        if (target == null || target == this) {
            return false;
        }
        switch (this) {
            case PENDING:
                return target == ACCEPTED || target == REJECTED || target == CANCELED;
            case ACCEPTED:
                return target == FINISHED || target == CANCELED;
            default:
                return false;
        }
    }

    /** 是否处于进行中（待确认或交易中）。 */
    public boolean isOpen() {
        return this == PENDING || this == ACCEPTED;
    }

    /** 是否允许评价：只有已完成的流转可以互评。 */
    public boolean isReviewable() {
        return this == FINISHED;
    }

    public static ExchangeStatus fromCode(String code) {
        if (code == null) {
            throw new ValidationException("流转状态不能为空");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        for (ExchangeStatus status : values()) {
            if (status.code.equals(normalized)) {
                return status;
            }
        }
        throw new ValidationException("非法的流转状态：" + code);
    }
}
