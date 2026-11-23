package com.campus.lowcarbon.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.support.TestContext;

/** JdbcExchangeRecordDao 的数据存取测试：插入、查询、状态更新与计数。 */
@DisplayName("JdbcExchangeRecordDao 流转记录持久化")
class JdbcExchangeRecordDaoTest {

    @TempDir
    Path directory;

    private TestContext context;
    private ExchangeRecordDao dao;
    private User owner;
    private User buyer;
    private Item item;

    @BeforeEach
    void setUp() {
        context = new TestContext(directory);
        dao = context.daoFactory().exchangeRecordDao();
        owner = context.newStudent("dao_owner");
        buyer = context.newStudent("dao_buyer");
        item = context.newItem(owner, "台灯", "15.00");
    }

    private ExchangeRecord newRecord(long requesterId, String message) {
        return dao.insert(ExchangeRecord.builder()
                .itemId(item.getId())
                .requesterId(requesterId)
                .ownerId(owner.getId())
                .message(message)
                .build());
    }

    @Test
    @DisplayName("插入后可以按编号读回，初始状态为待确认且没有完成时间")
    void insertAndFindById() {
        ExchangeRecord saved = newRecord(buyer.getId(), "想要台灯");
        assertTrue(saved.getId() > 0);

        ExchangeRecord loaded = dao.findById(saved.getId()).orElseThrow(IllegalStateException::new);
        assertEquals(item.getId(), loaded.getItemId());
        assertEquals(buyer.getId(), loaded.getRequesterId());
        assertEquals(owner.getId(), loaded.getOwnerId());
        assertEquals("想要台灯", loaded.getMessage());
        assertEquals(ExchangeStatus.PENDING, loaded.getStatus());
        assertNotNull(loaded.getCreatedAt());
        assertNull(loaded.getFinishedAt());
        assertFalse(dao.findById(9999).isPresent());
    }

    @Test
    @DisplayName("按物品、按申请方、按发布者分别能查到记录，且按编号倒序")
    void queries() {
        newRecord(buyer.getId(), "第一条");
        newRecord(buyer.getId(), "第二条");

        List<ExchangeRecord> byItem = dao.findByItem(item.getId());
        assertEquals(2, byItem.size());
        assertTrue(byItem.get(0).getId() > byItem.get(1).getId());

        assertEquals(2, dao.findRequestedBy(buyer.getId()).size());
        assertEquals(2, dao.findReceivedBy(owner.getId()).size());
        assertTrue(dao.findRequestedBy(owner.getId()).isEmpty());
    }

    @Test
    @DisplayName("existsOpen 只把待确认与交易中视为进行中")
    void existsOpen() {
        ExchangeRecord record = newRecord(buyer.getId(), "申请");
        assertTrue(dao.existsOpen(item.getId(), buyer.getId()));
        assertFalse(dao.existsOpen(item.getId(), owner.getId()));

        dao.updateStatus(record.getId(), ExchangeStatus.REJECTED, null);
        assertFalse(dao.existsOpen(item.getId(), buyer.getId()));
    }

    @Test
    @DisplayName("更新状态会同时写入完成时间，并按状态计数")
    void updateStatusAndCount() {
        ExchangeRecord first = newRecord(buyer.getId(), "一");
        ExchangeRecord second = newRecord(buyer.getId(), "二");
        dao.updateStatus(first.getId(), ExchangeStatus.ACCEPTED, null);
        LocalDateTime finishedAt = LocalDateTime.now();
        dao.updateStatus(second.getId(), ExchangeStatus.FINISHED, finishedAt);

        assertEquals(0, dao.countByStatus(ExchangeStatus.PENDING));
        assertEquals(1, dao.countByStatus(ExchangeStatus.ACCEPTED));
        assertEquals(1, dao.countByStatus(ExchangeStatus.FINISHED));
        ExchangeRecord finished = dao.findById(second.getId()).orElseThrow(IllegalStateException::new);
        assertEquals(ExchangeStatus.FINISHED, finished.getStatus());
        assertNotNull(finished.getFinishedAt());
    }

    @Test
    @DisplayName("findOpenByItem 只返回进行中的记录")
    void findOpenByItem() {
        ExchangeRecord record = newRecord(buyer.getId(), "进行中");
        newRecord(buyer.getId(), "保留");
        dao.updateStatus(record.getId(), ExchangeStatus.CANCELED, null);
        assertEquals(1, dao.findOpenByItem(item.getId()).size());
    }
}
