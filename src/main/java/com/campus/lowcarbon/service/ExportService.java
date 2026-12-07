package com.campus.lowcarbon.service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.campus.lowcarbon.common.Money;
import com.campus.lowcarbon.dao.ExchangeRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.User;

/**
 * 导出服务（迭代四新增）：把实体列表摊平成 CSV 行，再交给 {@link CsvExporter} 落盘。
 * <p>
 * 导出与界面共用同一批 DAO/服务，因此"界面上看到多少条，文件里就有多少条"；
 * 时间统一用 {@code yyyy-MM-dd HH:mm}，金额用 {@link Money#plain}，避免导出文件
 * 里出现 "45.50 元" 这种带单位、无法再计算的字段。
 * </p>
 */
public class ExportService {

    private static final Logger log = LoggerFactory.getLogger(ExportService.class);

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ItemDao itemDao;
    private final UserDao userDao;
    private final ExchangeRecordDao exchangeRecordDao;
    private final StatisticsService statisticsService;

    public ExportService(ItemDao itemDao, UserDao userDao, ExchangeRecordDao exchangeRecordDao,
                         StatisticsService statisticsService) {
        this.itemDao = itemDao;
        this.userDao = userDao;
        this.exchangeRecordDao = exchangeRecordDao;
        this.statisticsService = statisticsService;
    }

    /** 导出物品清单，返回写入的行数（不含表头）。 */
    public int exportItems(Path file) throws IOException {
        List<Item> items = itemDao.findAll();
        List<List<String>> rows = new ArrayList<List<String>>();
        for (Item item : items) {
            rows.add(Arrays.asList(
                    String.valueOf(item.getId()),
                    item.getTitle(),
                    String.valueOf(item.getCategoryId()),
                    item.getTradeType().label(),
                    item.getCondition().label(),
                    item.getStatus().label(),
                    Money.plain(item.getPrice()),
                    String.join(",", item.getTags()),
                    String.valueOf(item.getOwnerId()),
                    String.valueOf(item.getFavoriteCount()),
                    format(item.getCreatedAt()),
                    format(item.getUpdatedAt())));
        }
        CsvExporter.write(file, CsvExporter.render(Arrays.asList(
                "物品编号", "标题", "分类编号", "流转方式", "成色", "状态", "价格",
                "标签", "发布者编号", "收藏数", "发布时间", "更新时间"), rows));
        log.info("导出物品 {} 行 → {}", rows.size(), file);
        return rows.size();
    }

    /** 导出流转记录。 */
    public int exportExchanges(Path file) throws IOException {
        List<ExchangeRecord> records = exchangeRecordDao.findAll();
        List<List<String>> rows = new ArrayList<List<String>>();
        for (ExchangeRecord record : records) {
            rows.add(Arrays.asList(
                    String.valueOf(record.getId()),
                    String.valueOf(record.getItemId()),
                    String.valueOf(record.getRequesterId()),
                    String.valueOf(record.getOwnerId()),
                    record.getStatus().label(),
                    record.getMessage(),
                    format(record.getCreatedAt()),
                    record.getFinishedAt() == null ? "" : format(record.getFinishedAt())));
        }
        CsvExporter.write(file, CsvExporter.render(Arrays.asList(
                "流转编号", "物品编号", "申请人编号", "发布者编号", "状态", "申请留言",
                "发起时间", "完成时间"), rows));
        log.info("导出流转 {} 行 → {}", rows.size(), file);
        return rows.size();
    }

    /** 导出用户清单（不含口令散列等敏感字段）。 */
    public int exportUsers(Path file) throws IOException {
        List<User> users = userDao.findAll();
        List<List<String>> rows = new ArrayList<List<String>>();
        for (User user : users) {
            rows.add(Arrays.asList(
                    String.valueOf(user.getId()),
                    user.getUsername(),
                    user.getRole().label(),
                    String.valueOf(user.getCreditScore()),
                    user.getContact(),
                    user.isBanned() ? "已封禁" : "正常",
                    format(user.getCreatedAt())));
        }
        CsvExporter.write(file, CsvExporter.render(Arrays.asList(
                "用户编号", "用户名", "角色", "信用分", "联系方式", "状态", "注册时间"), rows));
        log.info("导出用户 {} 行 → {}", rows.size(), file);
        return rows.size();
    }

    /** 导出统计报表（指标, 数值, 说明），供报告直接引用。 */
    public int exportSummary(Path file, StatisticsSnapshot snapshot) throws IOException {
        List<List<String>> rows = new ArrayList<List<String>>();
        rows.add(Arrays.asList("用户总数", String.valueOf(snapshot.getUserCount()), "含管理员"));
        rows.add(Arrays.asList("封禁用户数", String.valueOf(snapshot.getBannedUserCount()), "banned=1"));
        rows.add(Arrays.asList("平均信用分", String.valueOf(snapshot.getAverageCreditScore()), "0-100"));
        rows.add(Arrays.asList("物品总数", String.valueOf(snapshot.getItemCount()), "含各状态"));
        rows.add(Arrays.asList("在架物品", String.valueOf(snapshot.getOnSaleCount()), "ON_SALE"));
        rows.add(Arrays.asList("交易中物品", String.valueOf(snapshot.getLockedCount()), "LOCKED"));
        rows.add(Arrays.asList("已下架物品", String.valueOf(snapshot.getOffShelfCount()), "OFF_SHELF"));
        rows.add(Arrays.asList("已完成物品", String.valueOf(snapshot.getCompletedCount()), "COMPLETED"));
        rows.add(Arrays.asList("在架率", Money.percent(snapshot.onSaleRate()), "在架/全部"));
        rows.add(Arrays.asList("流转总数", String.valueOf(snapshot.getExchangeCount()), "全部状态"));
        rows.add(Arrays.asList("已完成流转", String.valueOf(snapshot.getFinishedExchangeCount()), "FINISHED"));
        rows.add(Arrays.asList("成交率", Money.percent(snapshot.finishedRate()), "已完成/全部"));
        rows.add(Arrays.asList("评价数", String.valueOf(snapshot.getReviewCount()), "reviews"));
        rows.add(Arrays.asList("平均评分", String.valueOf(snapshot.getAverageReviewScore()), "1-5"));
        rows.add(Arrays.asList("留言数", String.valueOf(snapshot.getMessageCount()), "item_messages"));
        rows.add(Arrays.asList("收藏总数", String.valueOf(snapshot.getFavoriteTotal()), "favorite_count 求和"));
        rows.add(Arrays.asList("近 7 天新增物品", String.valueOf(snapshot.getRecentItemCount()), "created_at >= now-7d"));
        rows.add(Arrays.asList("近 7 天完成流转", String.valueOf(snapshot.getRecentFinishedExchangeCount()), "finished_at >= now-7d"));
        for (Map.Entry<String, Integer> entry : snapshot.getItemCountByCategory().entrySet()) {
            rows.add(Arrays.asList("分类·" + entry.getKey(), String.valueOf(entry.getValue()), "物品数"));
        }
        CsvExporter.write(file, CsvExporter.render(Arrays.asList("指标", "数值", "说明"), rows));
        log.info("导出统计 {} 行 → {}", rows.size(), file);
        return rows.size();
    }

    /**
     * 一次导出四张表到目录：items.csv / exchanges.csv / users.csv / summary.csv。
     *
     * @return 实际写出的文件路径（按上述顺序）
     */
    public List<Path> exportAll(Path directory) throws IOException {
        StatisticsSnapshot snapshot = statisticsService.snapshot();
        List<Path> files = new ArrayList<Path>();
        Path items = directory.resolve("items.csv");
        exportItems(items);
        files.add(items);
        Path exchanges = directory.resolve("exchanges.csv");
        exportExchanges(exchanges);
        files.add(exchanges);
        Path users = directory.resolve("users.csv");
        exportUsers(users);
        files.add(users);
        Path summary = directory.resolve("summary.csv");
        exportSummary(summary, snapshot);
        files.add(summary);
        return files;
    }

    private static String format(LocalDateTime time) {
        return time == null ? "" : TIME_FORMAT.format(time);
    }
}
