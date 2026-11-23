package com.campus.lowcarbon.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.Review;
import com.campus.lowcarbon.domain.User;
import com.campus.lowcarbon.support.TestContext;

/** JdbcReviewDao 的数据存取测试：重复评价约束、按被评价人聚合评分。 */
@DisplayName("JdbcReviewDao 评价持久化")
class JdbcReviewDaoTest {

    @TempDir
    Path directory;

    private TestContext context;
    private ReviewDao dao;
    private User owner;
    private User buyer;

    @BeforeEach
    void setUp() {
        context = new TestContext(directory);
        dao = context.daoFactory().reviewDao();
        owner = context.newStudent("review_owner");
        buyer = context.newStudent("review_buyer");
    }

    /** 造一条已完成流转，返回其编号（评价表对 record_id 有外键）。 */
    private long finishedRecord(String title) {
        Item item = context.newItem(owner, title, "10.00");
        ExchangeRecord request = context.exchangeService().request(buyer.getId(), item.getId(), "想要");
        context.exchangeService().accept(owner.getId(), request.getId());
        return context.exchangeService().finish(owner.getId(), request.getId()).getId();
    }

    @Test
    @DisplayName("插入后可读回，且能按流转记录与被评价人查询")
    void insertAndQuery() {
        long recordId = finishedRecord("键鼠套装");
        Review saved = dao.insert(Review.builder()
                .recordId(recordId)
                .raterId(buyer.getId())
                .targetId(owner.getId())
                .score(4)
                .comment("成色与描述一致")
                .build());
        assertTrue(saved.getId() > 0);

        Review loaded = dao.findByRecord(recordId).get(0);
        assertEquals(recordId, loaded.getRecordId());
        assertEquals(4, loaded.getScore());
        assertEquals("成色与描述一致", loaded.getComment());
        assertNotNull(loaded.getCreatedAt());

        assertEquals(1, dao.findByRecord(recordId).size());
        assertEquals(1, dao.findByTarget(owner.getId()).size());
        assertEquals(1, dao.countByTarget(owner.getId()));
        assertTrue(dao.existsByRecordAndRater(recordId, buyer.getId()));
        assertFalse(dao.existsByRecordAndRater(recordId, owner.getId()));
    }

    @Test
    @DisplayName("同一被评价人的多条评分可以求平均，没有评价时平均分为 0")
    void averageScore() {
        assertEquals(0.0, dao.averageScoreByTarget(owner.getId()), 0.001);

        long first = finishedRecord("台灯");
        long second = finishedRecord("水杯");
        dao.insert(Review.builder().recordId(first).raterId(buyer.getId()).targetId(owner.getId())
                .score(5).comment("好").build());
        dao.insert(Review.builder().recordId(second).raterId(buyer.getId()).targetId(owner.getId())
                .score(2).comment("一般").build());

        assertEquals(3.5, dao.averageScoreByTarget(owner.getId()), 0.001);
        assertEquals(2, dao.countByTarget(owner.getId()));
        List<Review> reviews = dao.findByRecord(second);
        assertEquals(1, reviews.size());
        assertEquals(2, reviews.get(0).getScore());
    }

    @Test
    @DisplayName("同一条流转的同一评价人只能有一条评价（数据库唯一约束兜底）")
    void uniqueRecordAndRater() {
        long recordId = finishedRecord("耳机");
        dao.insert(Review.builder().recordId(recordId).raterId(buyer.getId()).targetId(owner.getId())
                .score(5).comment("好").build());
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> dao.insert(Review.builder().recordId(recordId).raterId(buyer.getId())
                        .targetId(owner.getId()).score(1).comment("重复").build()));
    }
}
