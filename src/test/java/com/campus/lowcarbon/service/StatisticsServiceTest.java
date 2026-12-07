package com.campus.lowcarbon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.support.TestContext;

/** 统计口径：真库造数据，断言用户/物品/流转/评价四组数字与分布。 */
class StatisticsServiceTest {

    @Test
    @DisplayName("快照覆盖用户、物品、流转与评价四组核心指标")
    void snapshotCountsCoreMetrics(@TempDir Path directory) {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("stat_owner");
        User buyer = context.newStudent("stat_buyer");
        User third = context.newStudent("stat_third");

        com.campus.lowcarbon.domain.Item item = context.newItem(owner, "统计用教材", "30.00");
        context.newItem(owner, "统计用耳机", "99.00");
        context.itemService().favorite(buyer.getId(), item.getId());
        context.itemService().favorite(third.getId(), item.getId());
        context.messageService().send(buyer.getId(), item.getId(), "还在吗？");

        ExchangeRecord record = context.exchangeService().request(buyer.getId(), item.getId(), "我想要");
        context.exchangeService().accept(owner.getId(), record.getId());
        context.exchangeService().finish(buyer.getId(), record.getId());
        context.reviewService().submit(buyer.getId(), record.getId(), 5, "很好");
        context.reviewService().submit(owner.getId(), record.getId(), 4, "准时");

        StatisticsSnapshot snapshot = context.statisticsService().snapshot();
        assertEquals(3, snapshot.getUserCount());
        assertEquals(0, snapshot.getBannedUserCount());
        assertEquals(2, snapshot.getItemCount());
        assertEquals(1, snapshot.getOnSaleCount());
        assertEquals(1, snapshot.getCompletedCount());
        assertEquals(1, snapshot.getExchangeCount());
        assertEquals(1, snapshot.getFinishedExchangeCount());
        assertEquals(2, snapshot.getReviewCount());
        assertEquals(1, snapshot.getMessageCount());
        assertEquals(2, snapshot.getFavoriteTotal());
        assertEquals(4.5, StatisticsSnapshot.round2(snapshot.getAverageReviewScore()), 0.001);
        assertTrue(snapshot.finishedRate() > 0.9, "唯一一条流转已完成，成交率应为 100%");
        assertTrue(snapshot.exchangeFunnel().contains("已完成 1"));
    }

    @Test
    @DisplayName("分类分布与月度趋势覆盖全部物品，且总数与 itemCount 一致")
    void distributionsMatchItemCount(@TempDir Path directory) {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("dist_owner");
        context.newItem(owner, "分布物品一", "10.00");
        context.newItem(owner, "分布物品二", "20.00");

        StatisticsSnapshot snapshot = context.statisticsService().snapshot();
        int sum = 0;
        for (Integer count : snapshot.getItemCountByCategory().values()) {
            sum += count;
        }
        assertEquals(snapshot.getItemCount(), sum);

        int monthly = 0;
        for (Integer count : snapshot.getMonthlyItemCount().values()) {
            monthly += count;
        }
        assertEquals(snapshot.getItemCount(), monthly);
        assertTrue(snapshot.getMonthlyItemCount().size() >= 1);
    }

    @Test
    @DisplayName("封禁用户计入 banned 计数，平均信用分随评价变化")
    void bannedUsersAndCredit(@TempDir Path directory) {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("credit_owner");
        User buyer = context.newStudent("credit_buyer");
        context.userService().setBanned(buyer.getId(), true);

        StatisticsSnapshot snapshot = context.statisticsService().snapshot();
        assertEquals(1, snapshot.getBannedUserCount());
        assertEquals(100.0, StatisticsSnapshot.round2(snapshot.getAverageCreditScore()), 0.001);

        User admin = context.userService().registerAdmin("credit_admin", "admin1234", "13900000000");
        context.userService().adjustCredit(admin.getId(), -10);
        assertEquals(1, context.statisticsService().snapshot().getBannedUserCount());
        assertTrue(context.statisticsService().snapshot().getAverageCreditScore() < 100.0);
    }

    @Test
    @DisplayName("热门物品按收藏数倒序，信任用户按信用分倒序")
    void rankings(@TempDir Path directory) {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("rank_owner");
        User fan = context.newStudent("rank_fan");
        com.campus.lowcarbon.domain.Item hot = context.newItem(owner, "热门物品", "5.00");
        context.newItem(owner, "冷门物品", "6.00");
        context.itemService().favorite(fan.getId(), hot.getId());

        List<com.campus.lowcarbon.domain.Item> popular = context.statisticsService().popularItems(3);
        assertFalse(popular.isEmpty());
        assertEquals("热门物品", popular.get(0).getTitle());

        context.userService().adjustCredit(owner.getId(), -20);
        List<User> trusted = context.statisticsService().mostTrustedUsers(5);
        assertTrue(trusted.size() >= 2);
        assertTrue(trusted.get(0).getCreditScore() >= trusted.get(trusted.size() - 1).getCreditScore());
    }

    @Test
    @DisplayName("文本报表包含四组关键数字")
    void renderText(@TempDir Path directory) {
        TestContext context = new TestContext(directory);
        User owner = context.newStudent("text_owner");
        context.newItem(owner, "报表物品", "8.00");
        String text = context.statisticsService().renderText(context.statisticsService().snapshot());
        assertTrue(text.contains("用户"));
        assertTrue(text.contains("物品"));
        assertTrue(text.contains("流转"));
        assertTrue(text.contains("评价"));
    }
}
