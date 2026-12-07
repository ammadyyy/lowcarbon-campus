package com.campus.lowcarbon.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.campus.lowcarbon.common.Money;
import com.campus.lowcarbon.dao.ExchangeRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.ItemQuery;
import com.campus.lowcarbon.dao.ReviewDao;
import com.campus.lowcarbon.dao.SortOrder;
import com.campus.lowcarbon.dao.StatisticsDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemCondition;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.TradeType;
import com.campus.lowcarbon.domain.User;

/**
 * 统计服务（迭代四新增）：把分散在各张表里的指标汇总成一份报表。
 * <p>
 * 这里是"读模型"的组装点：DAO 只回答"某一张表某一种状态有多少条"，
 * 业务含义（成交率、在架率、平均收藏数）在服务层算，界面与控制台
 * 只负责展示，不再自己拼计数逻辑。
 * </p>
 */
public class StatisticsService {

    private static final Logger log = LoggerFactory.getLogger(StatisticsService.class);

    /** 平均页展示的"活跃物品"数量上限。 */
    private static final int TOP_LIMIT = 5;

    private final ItemDao itemDao;
    private final UserDao userDao;
    private final ExchangeRecordDao exchangeRecordDao;
    private final ReviewDao reviewDao;
    private final StatisticsDao statisticsDao;

    public StatisticsService(ItemDao itemDao, UserDao userDao, ExchangeRecordDao exchangeRecordDao,
                             ReviewDao reviewDao, StatisticsDao statisticsDao) {
        this.itemDao = itemDao;
        this.userDao = userDao;
        this.exchangeRecordDao = exchangeRecordDao;
        this.reviewDao = reviewDao;
        this.statisticsDao = statisticsDao;
    }

    /** 一次性读出全部指标。 */
    public StatisticsSnapshot snapshot() {
        int republished = statisticsDao.countItems();
        StatisticsSnapshot snapshot = StatisticsSnapshot.builder()
                .generatedAt(LocalDateTime.now())
                .userCount(statisticsDao.countUsers())
                .bannedUserCount(statisticsDao.countBannedUsers())
                .averageCreditScore(statisticsDao.averageCreditScore())
                .itemCount(republished)
                .onSaleCount(countItems(ItemStatus.ON_SALE))
                .lockedCount(countItems(ItemStatus.LOCKED))
                .offShelfCount(countItems(ItemStatus.OFF_SHELF))
                .completedCount(countItems(ItemStatus.COMPLETED))
                .itemCountByCategory(statisticsDao.itemCountByCategory())
                .itemCountByTradeType(translateTradeTypes(statisticsDao.itemCountByTradeType()))
                .itemCountByCondition(translateConditions(statisticsDao.itemCountByCondition()))
                .monthlyItemCount(statisticsDao.itemCountByMonth(6))
                .exchangeCount(totalExchanges())
                .pendingExchangeCount(exchangeRecordDao.countByStatus(ExchangeStatus.PENDING))
                .acceptedExchangeCount(exchangeRecordDao.countByStatus(ExchangeStatus.ACCEPTED))
                .finishedExchangeCount(exchangeRecordDao.countByStatus(ExchangeStatus.FINISHED))
                .canceledExchangeCount(exchangeRecordDao.countByStatus(ExchangeStatus.CANCELED))
                .rejectedExchangeCount(exchangeRecordDao.countByStatus(ExchangeStatus.REJECTED))
                .favoriteTotal(statisticsDao.totalFavorites())
                .reviewCount(statisticsDao.countReviews())
                .averageReviewScore(statisticsDao.averageReviewScore())
                .messageCount(statisticsDao.countMessages())
                .recentItemCount(statisticsDao.countItemsCreatedAfter(LocalDateTime.now().minusDays(7)))
                .recentFinishedExchangeCount(statisticsDao.countExchangesFinishedAfter(LocalDateTime.now().minusDays(7)))
                .build();
        log.debug("统计快照生成：物品 {}，用户 {}，流转 {}", republished, snapshot.getUserCount(),
                snapshot.getExchangeCount());
        return snapshot;
    }

    /** 收藏最多的物品（最多 limit 件）。 */
    public List<Item> popularItems(int limit) {
        int size = limit <= 0 ? TOP_LIMIT : limit;
        return itemDao.search(ItemQuery.builder().sort(SortOrder.POPULAR).limit(size).build());
    }

    /** 信用分最高的用户（最多 limit 个），用于展示"校园好同学"。 */
    public List<User> mostTrustedUsers(int limit) {
        int size = limit <= 0 ? TOP_LIMIT : limit;
        List<User> users = new ArrayList<User>(userDao.findAll());
        Collections.sort(users, new Comparator<User>() {
            @Override
            public int compare(User left, User right) {
                int byCredit = Integer.compare(right.getCreditScore(), left.getCreditScore());
                return byCredit != 0 ? byCredit : left.getUsername().compareTo(right.getUsername());
            }
        });
        return users.size() <= size ? users : new ArrayList<User>(users.subList(0, size));
    }

    /** 控制台/演示用的纯文本报表（不依赖 Swing，便于脚本与测试）。 */
    public String renderText(StatisticsSnapshot snapshot) {
        StringBuilder builder = new StringBuilder();
        builder.append("统计时间：").append(snapshot.getGeneratedAt()).append('\n');
        builder.append("用户：").append(snapshot.getUserCount())
                .append(" 人（封禁 ").append(snapshot.getBannedUserCount())
                .append("），平均信用分 ").append(snapshot.getAverageCreditScore()).append('\n');
        builder.append("物品：总数 ").append(snapshot.getItemCount())
                .append("，在架 ").append(snapshot.getOnSaleCount())
                .append("，交易中 ").append(snapshot.getLockedCount())
                .append("，已下架 ").append(snapshot.getOffShelfCount())
                .append("，已完成 ").append(snapshot.getCompletedCount())
                .append("（在架率 ").append(Money.percent(snapshot.onSaleRate())).append("）\n");
        builder.append("流转：").append(snapshot.getExchangeCount()).append(" 条｜")
                .append(snapshot.exchangeFunnel())
                .append("（成交率 ").append(Money.percent(snapshot.finishedRate())).append("）\n");
        builder.append("评价：").append(snapshot.getReviewCount())
                .append(" 条，平均 ").append(snapshot.getAverageReviewScore()).append(" 分")
                .append("；留言 ").append(snapshot.getMessageCount()).append(" 条")
                .append("；收藏 ").append(snapshot.getFavoriteTotal()).append(" 次\n");
        builder.append("近 7 天：新增物品 ").append(snapshot.getRecentItemCount())
                .append(" 件，完成流转 ").append(snapshot.getRecentFinishedExchangeCount()).append(" 条\n");
        appendDistribution(builder, "分类分布", snapshot.getItemCountByCategory());
        appendDistribution(builder, "流转方式", snapshot.getItemCountByTradeType());
        appendDistribution(builder, "成色分布", snapshot.getItemCountByCondition());
        appendDistribution(builder, "近半年新增", snapshot.getMonthlyItemCount());
        return builder.toString();
    }

    private static void appendDistribution(StringBuilder builder, String title, java.util.Map<String, Integer> data) {
        if (data == null || data.isEmpty()) {
            builder.append(title).append("：暂无数据\n");
            return;
        }
        builder.append(title).append("：");
        boolean first = true;
        for (java.util.Map.Entry<String, Integer> entry : data.entrySet()) {
            if (!first) {
                builder.append("，");
            }
            builder.append(entry.getKey()).append(' ').append(entry.getValue());
            first = false;
        }
        builder.append('\n');
    }

    private int countItems(ItemStatus status) {
        return itemDao.count(ItemQuery.builder().status(status).build());
    }

    private int totalExchanges() {
        int total = 0;
        for (ExchangeStatus status : ExchangeStatus.values()) {
            total += exchangeRecordDao.countByStatus(status);
        }
        return total;
    }

    /** 把数据库里的 code 翻译成中文展示名，避免界面出现 ON_SALE 之类的裸字符串。 */
    private static java.util.Map<String, Integer> translateTradeTypes(java.util.Map<String, Integer> raw) {
        java.util.Map<String, Integer> result = new java.util.LinkedHashMap<String, Integer>();
        for (java.util.Map.Entry<String, Integer> entry : raw.entrySet()) {
            result.put(TradeType.fromCode(entry.getKey()).label(), entry.getValue());
        }
        return result;
    }

    private static java.util.Map<String, Integer> translateConditions(java.util.Map<String, Integer> raw) {
        java.util.Map<String, Integer> result = new java.util.LinkedHashMap<String, Integer>();
        for (java.util.Map.Entry<String, Integer> entry : raw.entrySet()) {
            result.put(ItemCondition.fromCode(entry.getKey()).label(), entry.getValue());
        }
        return result;
    }

    /** 供界面直接取用的统计 DAO（导出时复用同一批查询）。 */
    public StatisticsDao statisticsDao() {
        return statisticsDao;
    }

    public ReviewDao reviewDao() {
        return reviewDao;
    }
}
