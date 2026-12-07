package com.campus.lowcarbon.console;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.campus.lowcarbon.dao.ItemQuery;
import com.campus.lowcarbon.dao.SortOrder;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemCondition;
import com.campus.lowcarbon.domain.TradeType;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.service.ItemDraft;
import com.campus.lowcarbon.service.StatisticsSnapshot;

/**
 * 控制台命令集合（迭代四重构）：游客 3 条、会员 12 条，全部实现 {@link Command}。
 * <p>
 * 用静态嵌套类而不是匿名内部类，是为了让菜单项在 IDE 里可搜索、可单独阅读；
 * {@link #guestCommands()} / {@link #memberCommands()} 就是唯一的注册表，菜单渲染与分发都从它来。
 * </p>
 */
public final class Commands {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private Commands() {
    }

    /** 未登录时的菜单：注册、登录、退出。 */
    public static List<Command> guestCommands() {
        return Arrays.<Command>asList(new RegisterCommand(), new LoginCommand(), new ExitCommand());
    }

    /** 登录后的菜单：物品、流转、评价、统计、导出、账号。 */
    public static List<Command> memberCommands() {
        return Arrays.<Command>asList(
                new BrowseCommand(),
                new SearchCommand(),
                new PublishCommand(),
                new MyItemsCommand(),
                new FavoriteCommand(),
                new MyFavoritesCommand(),
                new ExchangeCommand(),
                new ReviewCommand(),
                new StatisticsCommand(),
                new ExportCommand(),
                new ChangePasswordCommand(),
                new LogoutCommand());
    }

    // ---------------------------------------------------------------- 游客

    static final class RegisterCommand implements Command {
        @Override
        public String key() {
            return "1";
        }

        @Override
        public String label() {
            return "注册";
        }

        @Override
        public void execute(ConsoleSession session) {
            String username = session.read("用户名（3-20 位字母/数字/下划线）");
            String password = session.read("密码（8-64 位，需含字母与数字）");
            String contact = session.read("联系方式（可留空）");
            User user = session.userService().register(username, password, contact);
            session.println("注册成功，欢迎 " + user.getUsername() + "！请登录。");
        }
    }

    static final class LoginCommand implements Command {
        @Override
        public String key() {
            return "2";
        }

        @Override
        public String label() {
            return "登录";
        }

        @Override
        public void execute(ConsoleSession session) {
            String username = session.read("用户名");
            String password = session.read("密码");
            User user = session.userService().login(username, password);
            session.login(user);
            session.println("登录成功！");
        }
    }

    static final class ExitCommand implements Command {
        @Override
        public String key() {
            return "0";
        }

        @Override
        public String label() {
            return "退出";
        }

        @Override
        public void execute(ConsoleSession session) {
            session.quit();
        }
    }

    // ---------------------------------------------------------------- 会员

    static final class BrowseCommand implements Command {
        @Override
        public String key() {
            return "1";
        }

        @Override
        public String label() {
            return "浏览在架物品";
        }

        @Override
        public void execute(ConsoleSession session) {
            session.showItems(session.itemService().search(ItemQuery.builder().build()));
        }
    }

    static final class SearchCommand implements Command {
        @Override
        public String key() {
            return "2";
        }

        @Override
        public String label() {
            return "关键词检索";
        }

        @Override
        public void execute(ConsoleSession session) {
            String keyword = session.read("关键词（回车跳过）");
            String minText = session.read("最低价（回车跳过）");
            String maxText = session.read("最高价（回车跳过）");
            ItemQuery.Builder builder = ItemQuery.builder().sort(SortOrder.NEWEST);
            if (!keyword.isEmpty()) {
                builder.keyword(keyword);
            }
            BigDecimal min = minText.isEmpty() ? null : new BigDecimal(minText);
            BigDecimal max = maxText.isEmpty() ? null : new BigDecimal(maxText);
            if (min != null || max != null) {
                builder.priceRange(min, max);
            }
            session.showItems(session.itemService().search(builder.build()));
        }
    }

    static final class PublishCommand implements Command {
        @Override
        public String key() {
            return "3";
        }

        @Override
        public String label() {
            return "发布物品";
        }

        @Override
        public void execute(ConsoleSession session) {
            session.showCategories();
            String categoryText = session.read("分类编号");
            String title = session.read("标题");
            String description = session.read("描述（可留空）");
            String priceText = session.read("价格（元，0 表示赠送）");
            String tradeText = session.read("流转方式 1)出售 2)交换 3)赠送");
            String conditionText = session.read("成色 1)全新 2)几乎全新 3)良好 4)一般");
            String tags = session.read("标签（逗号分隔，最多 5 个，可留空）");

            ItemDraft draft = ItemDraft.builder()
                    .categoryId(Long.parseLong(categoryText.trim()))
                    .title(title)
                    .description(description)
                    .price(priceText)
                    .tradeType(parseTradeType(tradeText))
                    .condition(parseCondition(conditionText))
                    .tags(tags)
                    .build();
            Item item = session.itemService().publish(session.currentUser().getId(), draft);
            session.println("发布成功：" + item.summary());
        }
    }

    static final class MyItemsCommand implements Command {
        @Override
        public String key() {
            return "4";
        }

        @Override
        public String label() {
            return "我的物品";
        }

        @Override
        public void execute(ConsoleSession session) {
            List<Item> mine = session.itemService().myItems(session.currentUser().getId());
            if (mine.isEmpty()) {
                session.println("你还没有发布过物品。");
                return;
            }
            session.showItems(mine);
            long itemId = session.readId("输入要操作的物品编号（回车返回）");
            if (itemId < 0) {
                return;
            }
            String action = session.read("1) 下架  2) 重新上架  3) 删除  4) 查看收到的申请");
            long actorId = session.currentUser().getId();
            if ("1".equals(action)) {
                session.println("已下架：" + session.itemService().offShelf(actorId, itemId).summary());
            } else if ("2".equals(action)) {
                session.println("已上架：" + session.itemService().relist(actorId, itemId).summary());
            } else if ("3".equals(action)) {
                session.itemService().remove(actorId, itemId);
                session.println("已删除物品 #" + itemId);
            } else if ("4".equals(action)) {
                showRecords(session, session.exchangeService().listByItem(actorId, itemId));
            } else {
                session.println("已取消操作");
            }
        }
    }

    static final class FavoriteCommand implements Command {
        @Override
        public String key() {
            return "5";
        }

        @Override
        public String label() {
            return "收藏物品";
        }

        @Override
        public void execute(ConsoleSession session) {
            long itemId = session.readId("要收藏的物品编号");
            if (itemId < 0) {
                session.println("请输入正确的物品编号");
                return;
            }
            boolean added = session.itemService().favorite(session.currentUser().getId(), itemId);
            session.println(added ? "收藏成功" : "你已经收藏过该物品");
        }
    }

    static final class MyFavoritesCommand implements Command {
        @Override
        public String key() {
            return "6";
        }

        @Override
        public String label() {
            return "我的收藏";
        }

        @Override
        public void execute(ConsoleSession session) {
            session.showItems(session.itemService().favorites(session.currentUser().getId()));
        }
    }

    /** 流转中心：查看收到的/发起的申请，并按状态允许接受、拒绝、完成、撤回。 */
    static final class ExchangeCommand implements Command {
        @Override
        public String key() {
            return "7";
        }

        @Override
        public String label() {
            return "流转中心";
        }

        @Override
        public void execute(ConsoleSession session) {
            long userId = session.currentUser().getId();
            session.println("我收到的申请：");
            showRecords(session, session.exchangeService().listReceived(userId));
            session.println("我发起的申请：");
            showRecords(session, session.exchangeService().listRequested(userId));
            long recordId = session.readId("输入要处理的流转编号（回车返回）");
            if (recordId < 0) {
                return;
            }
            ExchangeRecord record = session.exchangeService().requireRecord(recordId);
            String action = session.read("1) 接受申请  2) 拒绝申请  3) 确认完成  4) 撤回申请（回车跳过）");
            if ("1".equals(action)) {
                session.println("已接受，物品进入交易中：" + session.exchangeService().accept(userId, recordId).summary());
            } else if ("2".equals(action)) {
                session.println("已拒绝：" + session.exchangeService().reject(userId, recordId).summary());
            } else if ("3".equals(action)) {
                session.println("已完成，双方可以互评：" + session.exchangeService().finish(userId, recordId).summary());
            } else if ("4".equals(action)) {
                session.println("已撤回：" + session.exchangeService().cancel(userId, recordId).summary());
            } else {
                session.println("已取消操作（当前状态：" + record.getStatus().label() + "）");
            }
        }
    }

    /** 评价与信用：对已完成的流转打分，并展示信用分与均分。 */
    static final class ReviewCommand implements Command {
        @Override
        public String key() {
            return "8";
        }

        @Override
        public String label() {
            return "评价与信用";
        }

        @Override
        public void execute(ConsoleSession session) {
            long userId = session.currentUser().getId();
            List<ExchangeRecord> pending = session.reviewService().pendingFor(userId);
            session.println("我的信用分：" + session.currentUser().getCreditScore()
                    + "｜收到评价 " + session.reviewService().countOf(userId) + " 条"
                    + "｜平均 " + String.format("%.1f", session.reviewService().averageOf(userId)) + " 星");
            if (pending.isEmpty()) {
                session.println("（没有待评价的流转：只有已完成的流转才能评价）");
                return;
            }
            showRecords(session, pending);
            long recordId = session.readId("输入要评价的流转编号（回车返回）");
            if (recordId < 0) {
                return;
            }
            String scoreText = session.read("评分 1-5（5 最好）");
            String comment = session.read("评语（可留空）");
            int score = Integer.parseInt(scoreText.trim());
            session.reviewService().submit(userId, recordId, score, comment);
            session.println("评价已提交，对方信用分已按 (score-3)*2 调整。");
        }
    }

    /** 数据统计：控制台版报表（与界面「数据统计」页签同源）。 */
    static final class StatisticsCommand implements Command {
        @Override
        public String key() {
            return "9";
        }

        @Override
        public String label() {
            return "数据统计";
        }

        @Override
        public void execute(ConsoleSession session) {
            StatisticsSnapshot snapshot = session.statisticsService().snapshot();
            session.println(session.statisticsService().renderText(snapshot));
        }
    }

    /** 导出 CSV 到 exports/console-时间戳/ 下（Excel 可直接打开，含 BOM）。 */
    static final class ExportCommand implements Command {
        @Override
        public String key() {
            return "10";
        }

        @Override
        public String label() {
            return "导出 CSV";
        }

        @Override
        public void execute(ConsoleSession session) {
            String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now());
            Path directory = Paths.get("exports", "console-" + stamp);
            try {
                List<Path> files = session.exportService().exportAll(directory);
                session.println("已导出 " + files.size() + " 个文件：");
                for (Path file : files) {
                    session.println("  " + file.toAbsolutePath());
                }
            } catch (IOException ex) {
                session.println("导出失败：" + ex.getMessage());
            }
        }
    }

    static final class ChangePasswordCommand implements Command {
        @Override
        public String key() {
            return "11";
        }

        @Override
        public String label() {
            return "修改密码";
        }

        @Override
        public void execute(ConsoleSession session) {
            String oldPassword = session.read("原密码");
            String newPassword = session.read("新密码");
            User user = session.userService().changePassword(session.currentUser().getId(), oldPassword, newPassword);
            session.login(user);
            session.println("密码修改成功。");
        }
    }

    static final class LogoutCommand implements Command {
        @Override
        public String key() {
            return "0";
        }

        @Override
        public String label() {
            return "退出登录";
        }

        @Override
        public void execute(ConsoleSession session) {
            session.logout();
        }
    }

    // ---------------------------------------------------------------- 公共输出

    private static void showRecords(ConsoleSession session, List<ExchangeRecord> records) {
        if (records.isEmpty()) {
            session.println("  （没有记录）");
            return;
        }
        for (ExchangeRecord record : records) {
            session.println("  #" + record.getId() + " 物品#" + record.getItemId()
                    + " 申请人=" + safeName(session, record.getRequesterId())
                    + " [" + record.getStatus().label() + "] "
                    + TIME_FORMAT.format(record.getCreatedAt())
                    + (record.getMessage() == null || record.getMessage().isEmpty()
                            ? "" : " 留言：" + record.getMessage()));
        }
    }

    private static String safeName(ConsoleSession session, long userId) {
        try {
            return session.userService().requireUser(userId).getUsername();
        } catch (RuntimeException ex) {
            return "用户#" + userId;
        }
    }

    static TradeType parseTradeType(String text) {
        if ("2".equals(text.trim())) {
            return TradeType.EXCHANGE;
        }
        if ("3".equals(text.trim())) {
            return TradeType.DONATE;
        }
        return TradeType.SELL;
    }

    static ItemCondition parseCondition(String text) {
        String value = text.trim();
        if ("1".equals(value)) {
            return ItemCondition.NEW;
        }
        if ("2".equals(value)) {
            return ItemCondition.LIKE_NEW;
        }
        if ("4".equals(value)) {
            return ItemCondition.FAIR;
        }
        return ItemCondition.GOOD;
    }

    /** 供测试使用的命令 key 列表（保持顺序）。 */
    public static List<String> keys(List<Command> commands) {
        List<String> keys = new ArrayList<String>();
        for (Command command : commands) {
            keys.add(command.key());
        }
        return keys;
    }

    /** 状态枚举的展示顺序（流转中心提示用）。 */
    static List<ExchangeStatus> openStatuses() {
        return Arrays.asList(ExchangeStatus.PENDING, ExchangeStatus.ACCEPTED);
    }
}
