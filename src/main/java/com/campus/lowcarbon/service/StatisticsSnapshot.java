package com.campus.lowcarbon.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统计快照（迭代四新增）：某一时刻平台各项指标的一次性读取结果。
 * <p>
 * 不可变对象 + 建造者：界面、CSV 导出、控制台报表共用同一份数据，
 * 避免"界面读一遍库、导出再读一遍库"导致两处数字对不上。
 * </p>
 */
public final class StatisticsSnapshot {

    private final LocalDateTime generatedAt;

    private final int userCount;
    private final int bannedUserCount;
    private final double averageCreditScore;

    private final int itemCount;
    private final int onSaleCount;
    private final int lockedCount;
    private final int offShelfCount;
    private final int completedCount;

    private final Map<String, Integer> itemCountByCategory;
    private final Map<String, Integer> itemCountByTradeType;
    private final Map<String, Integer> itemCountByCondition;
    private final Map<String, Integer> monthlyItemCount;

    private final int exchangeCount;
    private final int pendingExchangeCount;
    private final int acceptedExchangeCount;
    private final int finishedExchangeCount;
    private final int canceledExchangeCount;
    private final int rejectedExchangeCount;

    private final int favoriteTotal;
    private final int reviewCount;
    private final double averageReviewScore;
    private final int messageCount;
    private final int recentItemCount;
    private final int recentFinishedExchangeCount;

    private StatisticsSnapshot(Builder builder) {
        this.generatedAt = builder.generatedAt == null ? LocalDateTime.now() : builder.generatedAt;
        this.userCount = builder.userCount;
        this.bannedUserCount = builder.bannedUserCount;
        this.averageCreditScore = builder.averageCreditScore;
        this.itemCount = builder.itemCount;
        this.onSaleCount = builder.onSaleCount;
        this.lockedCount = builder.lockedCount;
        this.offShelfCount = builder.offShelfCount;
        this.completedCount = builder.completedCount;
        this.itemCountByCategory = immutable(builder.itemCountByCategory);
        this.itemCountByTradeType = immutable(builder.itemCountByTradeType);
        this.itemCountByCondition = immutable(builder.itemCountByCondition);
        this.monthlyItemCount = immutable(builder.monthlyItemCount);
        this.exchangeCount = builder.exchangeCount;
        this.pendingExchangeCount = builder.pendingExchangeCount;
        this.acceptedExchangeCount = builder.acceptedExchangeCount;
        this.finishedExchangeCount = builder.finishedExchangeCount;
        this.canceledExchangeCount = builder.canceledExchangeCount;
        this.rejectedExchangeCount = builder.rejectedExchangeCount;
        this.favoriteTotal = builder.favoriteTotal;
        this.reviewCount = builder.reviewCount;
        this.averageReviewScore = builder.averageReviewScore;
        this.messageCount = builder.messageCount;
        this.recentItemCount = builder.recentItemCount;
        this.recentFinishedExchangeCount = builder.recentFinishedExchangeCount;
    }

    private static Map<String, Integer> immutable(Map<String, Integer> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(source));
    }

    public static Builder builder() {
        return new Builder();
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public int getUserCount() {
        return userCount;
    }

    public int getBannedUserCount() {
        return bannedUserCount;
    }

    /** 平均信用分，保留两位小数。 */
    public double getAverageCreditScore() {
        return round2(averageCreditScore);
    }

    public int getItemCount() {
        return itemCount;
    }

    public int getOnSaleCount() {
        return onSaleCount;
    }

    public int getLockedCount() {
        return lockedCount;
    }

    public int getOffShelfCount() {
        return offShelfCount;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public Map<String, Integer> getItemCountByCategory() {
        return itemCountByCategory;
    }

    public Map<String, Integer> getItemCountByTradeType() {
        return itemCountByTradeType;
    }

    public Map<String, Integer> getItemCountByCondition() {
        return itemCountByCondition;
    }

    public Map<String, Integer> getMonthlyItemCount() {
        return monthlyItemCount;
    }

    public int getExchangeCount() {
        return exchangeCount;
    }

    public int getPendingExchangeCount() {
        return pendingExchangeCount;
    }

    public int getAcceptedExchangeCount() {
        return acceptedExchangeCount;
    }

    public int getFinishedExchangeCount() {
        return finishedExchangeCount;
    }

    public int getCanceledExchangeCount() {
        return canceledExchangeCount;
    }

    public int getRejectedExchangeCount() {
        return rejectedExchangeCount;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    /** 平均评分，保留两位小数。 */
    public double getAverageReviewScore() {
        return round2(averageReviewScore);
    }

    public int getMessageCount() {
        return messageCount;
    }

    public int getRecentItemCount() {
        return recentItemCount;
    }

    public int getRecentFinishedExchangeCount() {
        return recentFinishedExchangeCount;
    }

    /** 成交率 = 已完成流转 / 全部流转。 */
    public double finishedRate() {
        return exchangeCount == 0 ? 0.0d : (double) finishedExchangeCount / exchangeCount;
    }

    /** 在架率 = 在架物品 / 全部物品。 */
    public double onSaleRate() {
        return itemCount == 0 ? 0.0d : (double) onSaleCount / itemCount;
    }

    /** 平均每件物品收到的收藏数。 */
    public double averageFavorites() {
        return itemCount == 0 ? 0.0d : (double) favoriteTotal / itemCount;
    }

    public int getFavoriteTotal() {
        return favoriteTotal;
    }

    /** 平均每件物品的留言数。 */
    public double averageMessagesPerItem() {
        return itemCount == 0 ? 0.0d : (double) messageCount / itemCount;
    }

    /** 把流转漏斗压成一行，方便控制台与报告引用。 */
    public String exchangeFunnel() {
        return "待确认 " + pendingExchangeCount
                + " / 交易中 " + acceptedExchangeCount
                + " / 已完成 " + finishedExchangeCount
                + " / 已取消 " + canceledExchangeCount
                + " / 已拒绝 " + rejectedExchangeCount;
    }

    public static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** 建造者：字段多但都是简单数值，Builder 比 21 个参数的构造器可读得多。 */
    public static final class Builder {

        private LocalDateTime generatedAt;
        private int userCount;
        private int bannedUserCount;
        private double averageCreditScore;
        private int itemCount;
        private int onSaleCount;
        private int lockedCount;
        private int offShelfCount;
        private int completedCount;
        private Map<String, Integer> itemCountByCategory;
        private Map<String, Integer> itemCountByTradeType;
        private Map<String, Integer> itemCountByCondition;
        private Map<String, Integer> monthlyItemCount;
        private int exchangeCount;
        private int pendingExchangeCount;
        private int acceptedExchangeCount;
        private int finishedExchangeCount;
        private int canceledExchangeCount;
        private int rejectedExchangeCount;
        private int favoriteTotal;
        private int reviewCount;
        private double averageReviewScore;
        private int messageCount;
        private int recentItemCount;
        private int recentFinishedExchangeCount;

        public Builder generatedAt(LocalDateTime value) {
            this.generatedAt = value;
            return this;
        }

        public Builder userCount(int value) {
            this.userCount = value;
            return this;
        }

        public Builder bannedUserCount(int value) {
            this.bannedUserCount = value;
            return this;
        }

        public Builder averageCreditScore(double value) {
            this.averageCreditScore = value;
            return this;
        }

        public Builder itemCount(int value) {
            this.itemCount = value;
            return this;
        }

        public Builder onSaleCount(int value) {
            this.onSaleCount = value;
            return this;
        }

        public Builder lockedCount(int value) {
            this.lockedCount = value;
            return this;
        }

        public Builder offShelfCount(int value) {
            this.offShelfCount = value;
            return this;
        }

        public Builder completedCount(int value) {
            this.completedCount = value;
            return this;
        }

        public Builder itemCountByCategory(Map<String, Integer> value) {
            this.itemCountByCategory = value;
            return this;
        }

        public Builder itemCountByTradeType(Map<String, Integer> value) {
            this.itemCountByTradeType = value;
            return this;
        }

        public Builder itemCountByCondition(Map<String, Integer> value) {
            this.itemCountByCondition = value;
            return this;
        }

        public Builder monthlyItemCount(Map<String, Integer> value) {
            this.monthlyItemCount = value;
            return this;
        }

        public Builder exchangeCount(int value) {
            this.exchangeCount = value;
            return this;
        }

        public Builder pendingExchangeCount(int value) {
            this.pendingExchangeCount = value;
            return this;
        }

        public Builder acceptedExchangeCount(int value) {
            this.acceptedExchangeCount = value;
            return this;
        }

        public Builder finishedExchangeCount(int value) {
            this.finishedExchangeCount = value;
            return this;
        }

        public Builder canceledExchangeCount(int value) {
            this.canceledExchangeCount = value;
            return this;
        }

        public Builder rejectedExchangeCount(int value) {
            this.rejectedExchangeCount = value;
            return this;
        }

        public Builder favoriteTotal(int value) {
            this.favoriteTotal = value;
            return this;
        }

        public Builder reviewCount(int value) {
            this.reviewCount = value;
            return this;
        }

        public Builder averageReviewScore(double value) {
            this.averageReviewScore = value;
            return this;
        }

        public Builder messageCount(int value) {
            this.messageCount = value;
            return this;
        }

        public Builder recentItemCount(int value) {
            this.recentItemCount = value;
            return this;
        }

        public Builder recentFinishedExchangeCount(int value) {
            this.recentFinishedExchangeCount = value;
            return this;
        }

        public StatisticsSnapshot build() {
            return new StatisticsSnapshot(this);
        }
    }
}
