package com.campus.lowcarbon.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.campus.lowcarbon.domain.Category;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemCondition;
import com.campus.lowcarbon.domain.ItemMessage;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.Review;
import com.campus.lowcarbon.domain.Role;
import com.campus.lowcarbon.domain.TradeType;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.ui.model.ExchangeTableModel;
import com.campus.lowcarbon.ui.model.ItemTableModel;
import com.campus.lowcarbon.ui.model.ReviewTableModel;
import com.campus.lowcarbon.ui.model.UserTableModel;

/**
 * 界面表格模型测试（headless）。
 * <p>把"单元格显示什么"从 Swing 面板里抽成可测的 TableModel，
 * 这样界面层的格式化逻辑也能进 JUnit，而不必启动窗口。</p>
 */
@DisplayName("界面表格模型（headless）")
class TableModelTest {

    private Item item() {
        return Item.builder()
                .id(7L)
                .ownerId(3L)
                .categoryId(2L)
                .title("台灯")
                .description("九成新")
                .price(new BigDecimal("25.00"))
                .tradeType(TradeType.EXCHANGE)
                .condition(ItemCondition.LIKE_NEW)
                .status(ItemStatus.ON_SALE)
                .tags(Arrays.asList("宿舍", "照明"))
                .favoriteCount(4)
                .createdAt(LocalDateTime.of(2026, 11, 20, 10, 0))
                .updatedAt(LocalDateTime.of(2026, 11, 20, 10, 0))
                .build();
    }

    @Test
    @DisplayName("ItemTableModel 输出中文状态、分类名与格式化价格")
    void itemTableModel() {
        Map<Long, String> categories = new HashMap<Long, String>();
        categories.put(2L, "生活物资");
        ItemTableModel model = new ItemTableModel(categories);
        model.setItems(Arrays.asList(item()));

        assertEquals(8, model.getColumnCount());
        assertEquals("编号", model.getColumnName(0));
        assertEquals(1, model.getRowCount());
        assertEquals(7L, model.getValueAt(0, 0));
        assertEquals("台灯", model.getValueAt(0, 1));
        assertEquals("生活物资", model.getValueAt(0, 2));
        assertEquals("25 元", model.getValueAt(0, 3));
        assertEquals("交换", model.getValueAt(0, 4));
        assertEquals("几乎全新", model.getValueAt(0, 5));
        assertEquals("在架", model.getValueAt(0, 6));
        assertEquals(4, model.getValueAt(0, 7));
        assertEquals(Long.class, model.getColumnClass(0));

        assertEquals(7L, model.itemAt(0).getId());
        assertNull(model.itemAt(5));
        assertNull(model.itemAt(-1));

        model.setItems(null);
        assertEquals(0, model.getRowCount());
    }

    @Test
    @DisplayName("ItemTableModel 缺少分类名时用“分类#id”兜底")
    void itemTableModelFallbackCategory() {
        ItemTableModel model = new ItemTableModel(new HashMap<Long, String>());
        model.setItems(Arrays.asList(item()));
        assertEquals("分类#2", model.getValueAt(0, 2));
    }

    @Test
    @DisplayName("ExchangeTableModel 把物品/用户编号翻译成标题与用户名")
    void exchangeTableModel() {
        ExchangeRecord record = ExchangeRecord.builder()
                .id(11L)
                .itemId(7L)
                .requesterId(5L)
                .ownerId(3L)
                .message("明天下午自取")
                .status(ExchangeStatus.ACCEPTED)
                .createdAt(LocalDateTime.of(2026, 11, 20, 10, 30))
                .build();
        ExchangeTableModel model = new ExchangeTableModel(
                id -> id == 7L ? "台灯" : "物品#" + id,
                id -> id == 5L ? "李奕杭" : "王宇");
        model.setRecords(Arrays.asList(record));

        assertEquals(8, model.getColumnCount());
        assertEquals("物品", model.getColumnName(1));
        assertEquals(11L, model.getValueAt(0, 0));
        assertEquals("台灯", model.getValueAt(0, 1));
        assertEquals("李奕杭", model.getValueAt(0, 2));
        assertEquals("王宇", model.getValueAt(0, 3));
        assertEquals("交易中", model.getValueAt(0, 4));
        assertEquals("明天下午自取", model.getValueAt(0, 5));
        assertEquals("11-20 10:30", model.getValueAt(0, 6));
        assertEquals("", model.getValueAt(0, 7));
        assertEquals(11L, model.recordAt(0).getId());
    }

    @Test
    @DisplayName("ReviewTableModel 输出星级、评价人与时间")
    void reviewTableModel() {
        Review review = Review.builder()
                .id(3L)
                .recordId(11L)
                .raterId(5L)
                .targetId(3L)
                .score(4)
                .comment("沟通顺畅")
                .createdAt(LocalDateTime.of(2026, 11, 21, 9, 5))
                .build();
        ReviewTableModel model = new ReviewTableModel(id -> id == 5L ? "李奕杭" : "用户#" + id);
        model.setReviews(Arrays.asList(review));

        assertEquals(5, model.getColumnCount());
        assertEquals(11L, model.getValueAt(0, 0));
        assertEquals("★★★★☆", model.getValueAt(0, 1));
        assertEquals("李奕杭", model.getValueAt(0, 2));
        assertEquals("沟通顺畅", model.getValueAt(0, 3));
        assertEquals("2026-11-21 09:05", model.getValueAt(0, 4));
        assertEquals("★★★★☆", Review.stars(4));
        assertEquals("★★★★★", Review.stars(5));
        assertEquals(3L, model.reviewAt(0).getId());
    }

    @Test
    @DisplayName("UserTableModel 显示角色、信用分与封禁状态")
    void userTableModel() {
        User user = User.builder()
                .id(3L)
                .username("wangyu")
                .passwordHash("pbkdf2$1000$abc$def")
                .role(Role.ADMIN)
                .creditScore(92)
                .contact("13900000000")
                .banned(true)
                .createdAt(LocalDateTime.of(2026, 11, 1, 8, 0))
                .build();
        UserTableModel model = new UserTableModel();
        model.setUsers(Arrays.asList(user));

        assertEquals(6, model.getColumnCount());
        assertEquals(3L, model.getValueAt(0, 0));
        assertEquals("wangyu", model.getValueAt(0, 1));
        assertEquals("管理员", model.getValueAt(0, 2));
        assertEquals(92, model.getValueAt(0, 3));
        assertEquals("13900000000", model.getValueAt(0, 4));
        assertEquals("已封禁", model.getValueAt(0, 5));
        assertEquals(3L, model.userAt(0).getId());
    }

    @Test
    @DisplayName("ItemMessage 与 Category 的基本展示字段（领域层）")
    void domainDisplayFields() {
        ItemMessage message = ItemMessage.builder()
                .id(1L)
                .itemId(7L)
                .fromUserId(5L)
                .toUserId(3L)
                .content("还在吗")
                .createdAt(LocalDateTime.of(2026, 11, 20, 10, 0))
                .build();
        assertTrue(message.isSentBy(5L));
        assertTrue(message.involves(3L));

        Category category = Category.builder().id(2L).name("生活物资").sortOrder(40).build();
        assertEquals("生活物资", category.getName());
    }
}
