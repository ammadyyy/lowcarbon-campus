package com.campus.lowcarbon.dao;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 统计查询 DAO（迭代四新增）：只负责"聚合 SQL"，不做业务计算。
 * <p>
 * 与其它 DAO 的区别：它不返回实体，而是返回按维度分组后的计数，
 * 供 {@code StatisticsService} 组装成报表。把这些 GROUP BY 放在接口后面，
 * 业务层与界面层就完全看不到 SQL，将来换数据库只需换实现。
 * </p>
 */
public interface StatisticsDao {

    /** 物品总数（含各状态）。 */
    int countItems();

    /** 按分类分组的在架/交易中物品数：分类名 → 数量（按数量倒序）。 */
    Map<String, Integer> itemCountByCategory();

    /** 按流转方式分组：SELL/EXCHANGE/DONATE → 数量。 */
    Map<String, Integer> itemCountByTradeType();

    /** 按成色分组：NEW/LIKE_NEW/GOOD/FAIR → 数量。 */
    Map<String, Integer> itemCountByCondition();

    /** 近 N 个月每月新增物品数：yyyy-MM → 数量（按月份升序）。 */
    Map<String, Integer> itemCountByMonth(int months);

    /** 平台注册用户数。 */
    int countUsers();

    /** 被封禁用户数。 */
    int countBannedUsers();

    /** 平均信用分（无用户时为 0）。 */
    double averageCreditScore();

    /** 评价总数。 */
    int countReviews();

    /** 平均评分（无评价时为 0）。 */
    double averageReviewScore();

    /** 留言总数。 */
    int countMessages();

    /** 全站收藏总数（items.favorite_count 求和），用于计算平均收藏数。 */
    int totalFavorites();

    /** 指定时间之后新增的物品数（用于"近 7 天"这类指标）。 */
    int countItemsCreatedAfter(LocalDateTime time);

    /** 指定时间之后完成的流转数。 */
    int countExchangesFinishedAfter(LocalDateTime time);
}
