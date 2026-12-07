package com.campus.lowcarbon.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.campus.lowcarbon.dao.BaseJdbcDao;
import com.campus.lowcarbon.dao.ConnectionProvider;
import com.campus.lowcarbon.dao.RowMapper;
import com.campus.lowcarbon.dao.StatisticsDao;

/**
 * 统计查询的 JDBC 实现（迭代四新增）。
 * <p>
 * 只写聚合 SQL，不写业务判断；所有 GROUP BY 结果都是有序的
 * {@link LinkedHashMap}，界面与 CSV 导出可以直接照着顺序渲染。
 * </p>
 */
public class JdbcStatisticsDao extends BaseJdbcDao implements StatisticsDao {

    /** 只统计"仍在流通"的物品时使用的状态集合。 */
    private static final String VISIBLE_STATUS = "('ON_SALE', 'LOCKED')";

    public JdbcStatisticsDao(ConnectionProvider provider) {
        super(provider);
    }

    @Override
    public int countItems() {
        return queryInt("SELECT COUNT(*) FROM items");
    }

    @Override
    public Map<String, Integer> itemCountByCategory() {
        return groupCount("SELECT c.name AS name, COUNT(i.id) AS total "
                + "FROM items i JOIN categories c ON c.id = i.category_id "
                + "GROUP BY c.id, c.name ORDER BY total DESC, c.name");
    }

    @Override
    public Map<String, Integer> itemCountByTradeType() {
        return groupCount("SELECT trade_type, COUNT(*) FROM items "
                + "GROUP BY trade_type ORDER BY COUNT(*) DESC");
    }

    @Override
    public Map<String, Integer> itemCountByCondition() {
        return groupCount("SELECT condition_level, COUNT(*) FROM items "
                + "GROUP BY condition_level ORDER BY COUNT(*) DESC");
    }

    @Override
    public Map<String, Integer> itemCountByMonth(int months) {
        int span = months <= 0 ? 6 : months;
        LocalDateTime from = LocalDate.now().withDayOfMonth(1).minusMonths(span - 1L).atStartOfDay();
        return groupCount("SELECT strftime('%Y-%m', created_at) AS month, COUNT(*) FROM items "
                + "WHERE created_at >= ? GROUP BY month ORDER BY month", toDbTime(from));
    }

    @Override
    public int countUsers() {
        return queryInt("SELECT COUNT(*) FROM users");
    }

    @Override
    public int countBannedUsers() {
        return queryInt("SELECT COUNT(*) FROM users WHERE banned = 1");
    }

    @Override
    public double averageCreditScore() {
        return queryDouble("SELECT AVG(credit_score) FROM users");
    }

    @Override
    public int countReviews() {
        return queryInt("SELECT COUNT(*) FROM reviews");
    }

    @Override
    public double averageReviewScore() {
        return queryDouble("SELECT AVG(score) FROM reviews");
    }

    @Override
    public int countMessages() {
        return queryInt("SELECT COUNT(*) FROM item_messages");
    }

    @Override
    public int totalFavorites() {
        return queryInt("SELECT COALESCE(SUM(favorite_count), 0) FROM items");
    }

    @Override
    public int countItemsCreatedAfter(LocalDateTime time) {
        return queryInt("SELECT COUNT(*) FROM items WHERE created_at >= ?", time);
    }

    @Override
    public int countExchangesFinishedAfter(LocalDateTime time) {
        return queryInt("SELECT COUNT(*) FROM exchange_records "
                + "WHERE finished_at IS NOT NULL AND finished_at >= ?", time);
    }

    /**
     * 两列结果集（key, count）→ 有序 Map 的公共模板。
     * <p>分类/流转方式/成色/月份四张分布表都是这个形状，抽一个方法避免复制四次。</p>
     */
    private Map<String, Integer> groupCount(String sql, Object... params) {
        RowMapper<String[]> pair = new RowMapper<String[]>() {
            @Override
            public String[] map(ResultSet rows) throws SQLException {
                return new String[] {rows.getString(1), String.valueOf(rows.getInt(2))};
            }
        };
        List<String[]> rows = queryList(sql, pair, params);
        Map<String, Integer> result = new LinkedHashMap<String, Integer>();
        for (String[] row : rows) {
            result.put(row[0], Integer.valueOf(row[1]));
        }
        return result;
    }
}
