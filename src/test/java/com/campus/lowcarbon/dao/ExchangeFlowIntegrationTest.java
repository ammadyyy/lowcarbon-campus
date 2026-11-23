package com.campus.lowcarbon.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campus.lowcarbon.common.DuplicateException;
import com.campus.lowcarbon.common.ValidationException;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemMessage;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.Review;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.support.TestContext;

/**
 * 迭代三集成测试：留言 → 申请 → 接受 → 完成 → 互评 的完整链路，
 * 全部跑在真实的 SQLite 临时库上（不 mock 数据库），验证服务层与三张新表的配合。
 */
@DisplayName("迭代三集成：供需沟通、流转记录与互评")
class ExchangeFlowIntegrationTest {

    @TempDir
    Path directory;

    private TestContext context;
    private User owner;
    private User buyer;
    private User third;
    private Item item;

    @BeforeEach
    void setUp() {
        context = new TestContext(directory);
        owner = context.newStudent("flow_owner");
        buyer = context.newStudent("flow_buyer");
        third = context.newStudent("flow_third");
        item = context.newItem(owner, "二手教材《软件构造》", "30.00");
    }

    @Test
    @DisplayName("留言 → 申请 → 接受 → 完成 → 双向评价，物品与信用分同步变化")
    void fullExchangeFlow() {
        ItemMessage message = context.messageService().send(buyer.getId(), item.getId(), "还在吗？我下午可以自取");
        assertEquals(item.getId(), message.getItemId());
        assertEquals(owner.getId(), message.getToUserId());
        assertEquals(1, context.messageService().listByItem(item.getId()).size());
        assertEquals(1, context.messageService().inbox(owner.getId()).size());

        ExchangeRecord request = context.exchangeService().request(buyer.getId(), item.getId(), "想要这本书");
        assertEquals(ExchangeStatus.PENDING, request.getStatus());
        assertEquals(1, context.exchangeService().listReceived(owner.getId()).size());

        assertThrows(DuplicateException.class,
                () -> context.exchangeService().request(buyer.getId(), item.getId(), "再申请一次"));

        ExchangeRecord competitor = context.exchangeService().request(third.getId(), item.getId(), "我也想要");
        assertEquals(2, context.exchangeService().listByItem(owner.getId(), item.getId()).size());

        ExchangeRecord accepted = context.exchangeService().accept(owner.getId(), request.getId());
        assertEquals(ExchangeStatus.ACCEPTED, accepted.getStatus());
        assertEquals(ItemStatus.LOCKED, context.itemService().requireItem(item.getId()).getStatus());
        assertEquals(ExchangeStatus.REJECTED,
                context.exchangeService().requireRecord(competitor.getId()).getStatus());
        assertThrows(ValidationException.class,
                () -> context.exchangeService().request(third.getId(), item.getId(), "交易中还想插队"));

        ExchangeRecord finished = context.exchangeService().finish(owner.getId(), accepted.getId());
        assertEquals(ExchangeStatus.FINISHED, finished.getStatus());
        assertNotNull(finished.getFinishedAt());
        assertEquals(ItemStatus.COMPLETED, context.itemService().requireItem(item.getId()).getStatus());

        Review low = context.reviewService().submit(buyer.getId(), finished.getId(), 2, "书里有笔记");
        assertEquals(-2, low.creditDelta());
        assertEquals(98, context.userService().requireUser(owner.getId()).getCreditScore());
        assertThrows(DuplicateException.class,
                () -> context.reviewService().submit(buyer.getId(), finished.getId(), 5, "重复评价"));

        Review high = context.reviewService().submit(owner.getId(), finished.getId(), 5, "很守约");
        assertEquals(4, high.creditDelta());
        assertEquals(100, context.userService().requireUser(buyer.getId()).getCreditScore());
        assertEquals(2, context.reviewService().reviewsOfRecord(finished.getId()).size());
        assertEquals(1, context.reviewService().countOf(owner.getId()));
        assertEquals(2.0, context.reviewService().averageOf(owner.getId()), 0.001);
        assertTrue(context.reviewService().pendingFor(buyer.getId()).isEmpty());
    }

    @Test
    @DisplayName("申请方撤回待确认的申请后，物品仍在架且可以再次申请")
    void cancelPendingKeepsItemOnSale() {
        ExchangeRecord request = context.exchangeService().request(buyer.getId(), item.getId(), "先排个队");
        ExchangeRecord canceled = context.exchangeService().cancel(buyer.getId(), request.getId());
        assertEquals(ExchangeStatus.CANCELED, canceled.getStatus());
        assertEquals(ItemStatus.ON_SALE, context.itemService().requireItem(item.getId()).getStatus());
        ExchangeRecord again = context.exchangeService().request(buyer.getId(), item.getId(), "再申请一次");
        assertEquals(ExchangeStatus.PENDING, again.getStatus());
    }

    @Test
    @DisplayName("交易中取消后物品回到在架，状态机拒绝重复完成")
    void cancelAcceptedRestoresItem() {
        ExchangeRecord request = context.exchangeService().request(buyer.getId(), item.getId(), "约明天");
        context.exchangeService().accept(owner.getId(), request.getId());
        ExchangeRecord canceled = context.exchangeService().cancel(buyer.getId(), request.getId());
        assertEquals(ExchangeStatus.CANCELED, canceled.getStatus());
        assertEquals(ItemStatus.ON_SALE, context.itemService().requireItem(item.getId()).getStatus());
        assertThrows(ValidationException.class,
                () -> context.exchangeService().finish(owner.getId(), request.getId()));
    }

    @Test
    @DisplayName("只有物品发布者能接受申请，未完成的流转不能评价")
    void permissionAndReviewGuards() {
        ExchangeRecord request = context.exchangeService().request(buyer.getId(), item.getId(), "申请");
        assertThrows(com.campus.lowcarbon.common.PermissionException.class,
                () -> context.exchangeService().accept(buyer.getId(), request.getId()));
        assertThrows(ValidationException.class,
                () -> context.reviewService().submit(owner.getId(), request.getId(), 5, "还没完成就评价"));
        assertThrows(com.campus.lowcarbon.common.AuthException.class,
                () -> context.exchangeService().listByItem(buyer.getId(), item.getId()));
    }

    @Test
    @DisplayName("不能申请自己的物品，也不能给自己的物品留言")
    void cannotTradeWithSelf() {
        assertThrows(ValidationException.class,
                () -> context.exchangeService().request(owner.getId(), item.getId(), "自娱自乐"));
        assertThrows(ValidationException.class,
                () -> context.messageService().send(owner.getId(), item.getId(), "自己留言"));
    }

    @Test
    @DisplayName("完成后再删除物品，流转与评价记录随物品级联清理")
    void cascadeDeleteKeepsDatabaseClean() {
        ExchangeRecord request = context.exchangeService().request(buyer.getId(), item.getId(), "申请");
        context.exchangeService().accept(owner.getId(), request.getId());
        ExchangeRecord finished = context.exchangeService().finish(owner.getId(), request.getId());
        context.reviewService().submit(buyer.getId(), finished.getId(), 5, "很好");

        context.itemService().remove(owner.getId(), item.getId());

        assertFalse(context.daoFactory().exchangeRecordDao().findById(finished.getId()).isPresent());
        assertTrue(context.reviewService().reviewsOfRecord(finished.getId()).isEmpty());
        assertEquals(0, context.itemService().totalCount());
    }
}
