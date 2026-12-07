package com.campus.lowcarbon;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.campus.lowcarbon.common.Passwords;
import com.campus.lowcarbon.dao.ItemQuery;
import com.campus.lowcarbon.dao.SortOrder;
import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemCondition;
import com.campus.lowcarbon.domain.ItemMessage;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.Review;
import com.campus.lowcarbon.domain.TradeType;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.ExchangeService;
import com.campus.lowcarbon.service.ItemDraft;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.ExportService;
import com.campus.lowcarbon.service.MessageService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.StatisticsService;
import com.campus.lowcarbon.service.StatisticsSnapshot;
import com.campus.lowcarbon.service.UserService;

/**
 * 迭代二 / 迭代三的验收演示脚本（无界面，可在控制台或 CI 中运行）。
 * <p>
 * 覆盖：注册与登录、口令加密入库、发布物品、检索与筛选、收藏事务、
 * 权限校验（他人不能修改）、上下架状态机（迭代二）；
 * 供需留言、流转申请与接受、其它申请自动拒绝、完成流转、双方互评、
 * 信用分规则与管理后台（迭代三）。执行 {@code java -jar xxx.jar demo} 触发。
 * </p>
 */
public final class DemoRunner {

    private static final String DEMO_OWNER = "demo_owner";
    private static final String DEMO_BUYER = "demo_buyer";
    private static final String DEMO_THIRD = "demo_third";
    private static final String DEMO_PASSWORD = "demo1234";

    private final UserService userService;
    private final ItemService itemService;
    private final CategoryService categoryService;
    private final ExchangeService exchangeService;
    private final ReviewService reviewService;
    private final MessageService messageService;
    private final StatisticsService statisticsService;
    private final ExportService exportService;

    /**
     * 迭代四重构：不再逐个接收服务，统一从 {@link ApplicationContext} 取，
     * 新增服务（统计、导出）不会影响本类构造签名。
     */
    public DemoRunner(ApplicationContext application) {
        this.userService = application.userService();
        this.itemService = application.itemService();
        this.categoryService = application.categoryService();
        this.exchangeService = application.exchangeService();
        this.reviewService = application.reviewService();
        this.messageService = application.messageService();
        this.statisticsService = application.statisticsService();
        this.exportService = application.exportService();
    }

    /** 执行完整演示，输出关键结果。 */
    public void run() {
        section("1. 账号模块：注册 / 登录 / 口令散列");
        User owner = ensureUser(DEMO_OWNER, "13800000001");
        User buyer = ensureUser(DEMO_BUYER, "13800000002");
        System.out.println("注册/复用用户：" + owner.getUsername() + "（信用分 " + owner.getCreditScore() + "）");
        System.out.println("数据库中的口令字段（前 40 字符）："
                + owner.getPasswordHash().substring(0, Math.min(40, owner.getPasswordHash().length())) + "...");
        System.out.println("口令是否为 PBKDF2 编码串：" + Passwords.isEncoded(owner.getPasswordHash()));
        User logged = userService.login(DEMO_OWNER, DEMO_PASSWORD);
        System.out.println("登录成功：" + logged.getUsername() + "，角色 " + logged.getRole().label());

        section("2. 物品模块：发布（含分类、成色、标签校验）");
        if (itemService.myItems(owner.getId()).isEmpty()) {
            Category book = requireCategory("教材书籍");
            Category digital = requireCategory("数码配件");
            Category life = requireCategory("生活物资");

            Item published = itemService.publish(owner.getId(), ItemDraft.builder()
                    .categoryId(book.getId())
                    .title("《数据结构与算法分析》第三版")
                    .description("仅翻阅，无笔记无划线，配套习题答案")
                    .price(new BigDecimal("25.00"))
                    .tradeType(TradeType.SELL)
                    .condition(ItemCondition.LIKE_NEW)
                    .tags("教材,计算机,九成新")
                    .build());
            itemService.publish(owner.getId(), ItemDraft.builder()
                    .categoryId(digital.getId())
                    .title("65W 氮化镓充电器")
                    .description("多口快充，宿舍桌面必备")
                    .price(new BigDecimal("45.50"))
                    .tradeType(TradeType.SELL)
                    .condition(ItemCondition.GOOD)
                    .tags("数码,充电器")
                    .build());
            itemService.publish(owner.getId(), ItemDraft.builder()
                    .categoryId(life.getId())
                    .title("闲置折叠收纳箱（免费赠送）")
                    .description("搬宿舍剩余，自取")
                    .price(BigDecimal.ZERO)
                    .tradeType(TradeType.DONATE)
                    .condition(ItemCondition.FAIR)
                    .tags("收纳,免费")
                    .build());
            System.out.println("已发布 3 件物品，首件编号：" + published.getId());
        } else {
            System.out.println("演示物品已存在，跳过发布（保证脚本可重复执行）");
        }

        section("3. 检索模块：关键词 + 价格区间 + 排序");
        List<Item> all = itemService.search(ItemQuery.builder().build());
        System.out.println("全部在架物品：" + all.size() + " 件");
        print(all);

        List<Item> cheap = itemService.search(ItemQuery.builder()
                .priceRange(new BigDecimal("0"), new BigDecimal("30"))
                .sort(SortOrder.PRICE_ASC)
                .build());
        System.out.println("\n价格 0-30 元（价格升序）：");
        print(cheap);

        List<Item> keyword = itemService.search(ItemQuery.builder().keyword("充电").build());
        System.out.println("\n关键词“充电”命中 " + keyword.size() + " 件：");
        print(keyword);

        section("4. 收藏模块：事务保证收藏关系与计数一致");
        if (!all.isEmpty()) {
            Item target = all.get(0);
            boolean added = itemService.favorite(buyer.getId(), target.getId());
            System.out.println("收藏结果新增=" + added + "，当前收藏数="
                    + itemService.requireItem(target.getId()).getFavoriteCount());
            System.out.println("我的收藏：" + itemService.favoriteCount(buyer.getId()) + " 件");
        }

        section("5. 权限与状态机：越权修改被拒绝、下架生效");
        if (!all.isEmpty()) {
            Item target = all.get(0);
            try {
                itemService.offShelf(buyer.getId(), target.getId());
                System.out.println("异常：非发布者竟然下架成功");
            } catch (RuntimeException ex) {
                System.out.println("越权下架被拒绝：" + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            }
            Item off = itemService.offShelf(owner.getId(), target.getId());
            System.out.println("发布者下架成功，新状态：" + off.getStatus().label());
            ItemQuery visible = ItemQuery.builder().keyword(target.getTitle()).build();
            System.out.println("下架后再检索同名物品：" + itemService.count(visible) + " 件（应为 0）");
            itemService.relist(owner.getId(), target.getId());
            System.out.println("重新上架后检索：" + itemService.count(visible) + " 件（应为 1）");
        }

        ExchangeRecord finished = null;
        section("6. 数据统计");
        System.out.println("用户总数：" + userService.count()
                + "，物品总数：" + itemService.totalCount()
                + "，分类数：" + categoryService.count());

        section("7. 供需沟通与流转：留言 → 申请 → 接受 → 物品锁定");
        Item target = firstOnSale(owner);
        if (target == null && !itemService.myItems(owner.getId()).isEmpty()) {
            // 上一次演示可能已经把物品走完流程（已完成是终态），这里补发一件，
            // 保证脚本在任何时候重跑都能完整演示流转链路。
            target = itemService.publish(owner.getId(), ItemDraft.builder()
                    .categoryId(requireCategory("其他闲置").getId())
                    .title("演示流转物品 #" + (itemService.totalCount() + 1))
                    .description("发布后才能演示流转，可重复运行")
                    .price(new BigDecimal("9.90"))
                    .tradeType(TradeType.SELL)
                    .condition(ItemCondition.GOOD)
                    .tags("演示,流转")
                    .build());
            System.out.println("为演示补发一件物品：" + target.summary());
        }
        if (target == null) {
            System.out.println("当前没有在架物品，跳过流转演示（可删除 data\\campus.db 后重新运行）");
        } else {
            User third = ensureUser(DEMO_THIRD, "13800000003");
            messageService.send(buyer.getId(), target.getId(),
                    "你好，这件还在吗？我想约明天下午在图书馆门口交接。");
            System.out.println("围绕「" + target.getTitle() + "」的留言：");
            for (ItemMessage message : messageService.listByItem(target.getId())) {
                System.out.println("  - " + userService.requireUser(message.getFromUserId()).getUsername()
                        + "：" + message.getContent());
            }

            ExchangeRecord thirdRecord = ensureRequest(third, target, "我也想要，今晚可以自取");
            ExchangeRecord buyerRecord = ensureRequest(buyer, target, "想要这件，明天下午可以自取");
            System.out.println("收到申请：" + thirdRecord.summary());
            System.out.println("收到申请：" + buyerRecord.summary());

            ExchangeRecord accepted = exchangeService.accept(owner.getId(), buyerRecord.getId());
            System.out.println("发布者接受 " + buyer.getUsername() + " 的申请，流转状态："
                    + accepted.getStatus().label());
            System.out.println("物品状态：" + itemService.requireItem(target.getId()).getStatus().label()
                    + "（交易中，其它人不能再申请）");
            ExchangeRecord rejected = exchangeService.requireRecord(thirdRecord.getId());
            System.out.println("同物品其它申请被自动拒绝：" + rejected.getStatus().label());

            finished = exchangeService.finish(owner.getId(), accepted.getId());
        }

        section("8. 完成流转与互评：状态机 + 信用分规则");
        if (finished == null) {
            System.out.println("没有进行中的流转，跳过互评演示");
        } else {
            Item done = itemService.requireItem(finished.getItemId());
            System.out.println("流转状态：" + finished.getStatus().label()
                    + "，物品状态：" + done.getStatus().label() + "（已完成，终态）");
            submitReview(buyer, finished, 5, "书很新，沟通顺畅，推荐！");
            submitReview(owner, finished, 4, "按时来取，很守约。");
            User ownerAfter = userService.requireUser(owner.getId());
            User buyerAfter = userService.requireUser(buyer.getId());
            System.out.println("信用分规则 (score-3)*2，上限 100："
                    + owner.getUsername() + " 100 -> " + ownerAfter.getCreditScore()
                    + "，" + buyer.getUsername() + " 100 -> " + buyerAfter.getCreditScore());
            try {
                reviewService.submit(buyer.getId(), finished.getId(), 5, "重复提交");
                System.out.println("异常：同一条流转竟能重复评价");
            } catch (RuntimeException ex) {
                System.out.println("重复评价被拒绝：" + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            }
            List<Review> reviews = reviewService.reviewsOfRecord(finished.getId());
            System.out.println("该流转共 " + reviews.size() + " 条评价，"
                    + owner.getUsername() + " 平均 " + String.format("%.1f", reviewService.averageOf(owner.getId()))
                    + " 星（共 " + reviewService.countOf(owner.getId()) + " 条）");
        }

        section("9. 管理员后台：信用分调整与账号封禁");
        try {
            User admin = userService.login("admin", "admin123");
            User third = userService.requireUser(userService.findByUsername(DEMO_THIRD)
                    .orElseThrow(() -> new IllegalStateException("缺少演示用户 " + DEMO_THIRD)).getId());
            User adjusted = userService.adjustCredit(third.getId(), -8);
            System.out.println("管理员 " + admin.getUsername() + " 调整信用分："
                    + third.getUsername() + " 100 -> " + adjusted.getCreditScore());
            userService.setBanned(third.getId(), true);
            System.out.println("封禁后尝试登录：");
            try {
                userService.login(DEMO_THIRD, DEMO_PASSWORD);
                System.out.println("  异常：封禁账号竟然可以登录");
            } catch (RuntimeException ex) {
                System.out.println("  登录被拒绝：" + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            }
            userService.setBanned(third.getId(), false);
            System.out.println("已解封：" + userService.requireUser(third.getId()).getUsername());
        } catch (RuntimeException ex) {
            System.out.println("管理员演示跳过：" + ex.getMessage());
        }

        section("10. 统计汇总");
        System.out.println("用户 " + userService.count()
                + " 人，在架/交易中物品 " + itemService.totalCount()
                + " 件，分类 " + categoryService.count() + " 个");
        if (finished != null) {
            System.out.println("「" + itemService.requireItem(finished.getItemId()).getTitle() + "」相关流转 "
                    + exchangeService.listByItem(owner.getId(), finished.getItemId()).size() + " 条");
        }

        section("11. 数据统计与 CSV 导出（迭代四）");
        StatisticsSnapshot snapshot = statisticsService.snapshot();
        System.out.println("用户 " + snapshot.getUserCount() + " 人（封禁 " + snapshot.getBannedUserCount()
                + "），平均信用分 " + snapshot.getAverageCreditScore());
        System.out.println("物品 " + snapshot.getItemCount() + " 件：在架 " + snapshot.getOnSaleCount()
                + "、交易中 " + snapshot.getLockedCount()
                + "、已下架 " + snapshot.getOffShelfCount()
                + "、已完成 " + snapshot.getCompletedCount());
        System.out.println("流转漏斗：" + snapshot.exchangeFunnel()
                + "，成交率 " + com.campus.lowcarbon.common.Money.percent(snapshot.finishedRate()));
        System.out.println("评价 " + snapshot.getReviewCount() + " 条，平均 "
                + snapshot.getAverageReviewScore() + " 星；留言 " + snapshot.getMessageCount() + " 条");
        System.out.println("分类分布：");
        for (java.util.Map.Entry<String, Integer> entry : snapshot.getItemCountByCategory().entrySet()) {
            System.out.println("  - " + entry.getKey() + "：" + entry.getValue() + " 件");
        }
        System.out.println("月度新增（近 3 个月）：");
        for (java.util.Map.Entry<String, Integer> entry : snapshot.getMonthlyItemCount().entrySet()) {
            System.out.println("  - " + entry.getKey() + "：" + entry.getValue() + " 件");
        }
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now());
        Path directory = Paths.get("exports", "demo-" + stamp);
        try {
            List<Path> files = exportService.exportAll(directory);
            System.out.println("已导出 " + files.size() + " 个 CSV（UTF-8 + BOM，Excel 可直接打开）：");
            for (Path file : files) {
                System.out.println("  - " + file.toAbsolutePath());
            }
        } catch (IOException ex) {
            System.out.println("导出失败：" + ex.getMessage());
        }
        System.out.println("热门物品（收藏最多）：");
        print(statisticsService.popularItems(3));
        System.out.println("信用分最高的用户：");
        for (User user : statisticsService.mostTrustedUsers(3)) {
            System.out.println("  - " + user.getUsername() + "（信用分 " + user.getCreditScore() + "）");
        }
    }

    private void submitReview(User rater, ExchangeRecord record, int score, String comment) {
        try {
            Review review = reviewService.submit(rater.getId(), record.getId(), score, comment);
            System.out.println("评价成功：" + rater.getUsername() + " 给流转 #" + record.getId()
                    + " 打 " + Review.stars(score) + "，目标用户信用分变动 "
                    + (review.creditDelta() >= 0 ? "+" : "") + review.creditDelta());
        } catch (RuntimeException ex) {
            System.out.println("评价跳过（" + rater.getUsername() + "）：" + ex.getMessage());
        }
    }

    /** 找一件该用户名下仍在架的物品（演示脚本可重复执行）。 */
    private Item firstOnSale(User owner) {
        for (Item item : itemService.myItems(owner.getId())) {
            if (item.getStatus() == ItemStatus.ON_SALE) {
                return item;
            }
        }
        return null;
    }

    /** 已有进行中的申请就复用，避免重复执行脚本时状态冲突。 */
    private ExchangeRecord ensureRequest(User requester, Item item, String message) {
        for (ExchangeRecord record : exchangeService.listRequested(requester.getId())) {
            if (record.getItemId() == item.getId() && record.getStatus().isOpen()) {
                return record;
            }
        }
        return exchangeService.request(requester.getId(), item.getId(), message);
    }

    private User ensureUser(String username, String contact) {
        Optional<User> existing = userService.findByUsername(username);
        if (existing.isPresent()) {
            return userService.login(username, DEMO_PASSWORD);
        }
        return userService.register(username, DEMO_PASSWORD, contact);
    }

    private Category requireCategory(String name) {
        for (Category category : categoryService.listAll()) {
            if (category.getName().equals(name)) {
                return category;
            }
        }
        return categoryService.create(name, "", 60);
    }

    private static void print(List<Item> items) {
        for (Item item : items) {
            System.out.println("  - " + item.summary());
        }
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
    }
}
