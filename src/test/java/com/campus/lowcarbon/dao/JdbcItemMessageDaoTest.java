package com.campus.lowcarbon.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemMessage;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.support.TestContext;

/** JdbcItemMessageDao 的数据存取测试：按物品正序、按收件人倒序、计数。 */
@DisplayName("JdbcItemMessageDao 留言持久化")
class JdbcItemMessageDaoTest {

    @TempDir
    Path directory;

    private TestContext context;
    private ItemMessageDao dao;
    private User owner;
    private User buyer;
    private Item item;

    @BeforeEach
    void setUp() {
        context = new TestContext(directory);
        dao = context.daoFactory().itemMessageDao();
        owner = context.newStudent("msg_owner");
        buyer = context.newStudent("msg_buyer");
        item = context.newItem(owner, "自行车", "120.00");
    }

    private ItemMessage send(User from, String content) {
        return dao.insert(ItemMessage.builder()
                .itemId(item.getId())
                .fromUserId(from.getId())
                .toUserId(owner.getId())
                .content(content)
                .build());
    }

    @Test
    @DisplayName("插入后可以按物品正序读回，也能按收件人倒序读回")
    void insertAndQuery() {
        ItemMessage first = send(buyer, "请问还在吗？");
        ItemMessage second = send(buyer, "我想约明天看车");
        assertNotNull(first.getCreatedAt());

        List<ItemMessage> byItem = dao.findByItem(item.getId());
        assertEquals(2, byItem.size());
        assertEquals("请问还在吗？", byItem.get(0).getContent());
        assertEquals("我想约明天看车", byItem.get(1).getContent());

        List<ItemMessage> inbox = dao.findInbox(owner.getId());
        assertEquals(2, inbox.size());
        assertEquals(second.getId(), inbox.get(0).getId());
        assertEquals(2, dao.countByItem(item.getId()));
        assertEquals(item.getId(), inbox.get(0).getItemId());
        assertEquals(buyer.getId(), inbox.get(0).getFromUserId());
    }

    @Test
    @DisplayName("没有留言时返回空列表，计数值为 0")
    void emptyResult() {
        assertEquals(0, dao.findByItem(item.getId()).size());
        assertEquals(0, dao.findInbox(owner.getId()).size());
        assertEquals(0, dao.countByItem(item.getId()));
    }
}
