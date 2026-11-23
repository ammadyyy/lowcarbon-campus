package com.campus.lowcarbon.service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.campus.lowcarbon.common.DuplicateException;
import com.campus.lowcarbon.common.ValidationException;
import com.campus.lowcarbon.dao.ExchangeRecordDao;
import com.campus.lowcarbon.dao.ReviewDao;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Review;
import com.campus.lowcarbon.domain.User;

/**
 * 评价业务服务（迭代三）：流转完成后双方互评，并联动信用分。
 * <p>
 * 信用分增量由 {@link Review#creditDelta()} 统一计算，服务层只负责
 * "能不能评"（已完成、是参与方、每人一次）与"评完写回用户表"。
 * </p>
 */
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);

    private final ReviewDao reviewDao;
    private final ExchangeRecordDao recordDao;
    private final UserService userService;

    public ReviewService(ReviewDao reviewDao, ExchangeRecordDao recordDao, UserService userService) {
        if (reviewDao == null || recordDao == null || userService == null) {
            throw new IllegalArgumentException("ReviewService 依赖不能为空");
        }
        this.reviewDao = reviewDao;
        this.recordDao = recordDao;
        this.userService = userService;
    }

    /**
     * 提交评价。
     *
     * @param raterId  评价人（必须是该流转的参与方）
     * @param recordId 流转记录
     * @param score    1~5 分
     * @param comment  文字评价（可空）
     * @return 入库后的评价
     */
    public Review submit(long raterId, long recordId, int score, String comment) {
        User rater = userService.requireUser(raterId);
        rater.ensureActive();
        ExchangeRecord record = requireRecord(recordId);
        record.ensureInvolves(raterId);
        if (!record.getStatus().isReviewable()) {
            throw new ValidationException("只有已完成的流转才能评价，当前状态为「"
                    + record.getStatus().label() + "」");
        }
        if (reviewDao.existsByRecordAndRater(recordId, raterId)) {
            throw new DuplicateException("你已经评价过这条流转，不能重复评价");
        }
        long targetId = record.counterpartOf(raterId);
        Review review = Review.builder()
                .recordId(recordId)
                .raterId(raterId)
                .targetId(targetId)
                .score(score)
                .comment(comment)
                .build();
        Review saved = reviewDao.insert(review);
        User target = userService.adjustCredit(targetId, saved.creditDelta());
        log.info("评价提交：record={}, rater={}, target={}, score={}, 信用分={}",
                recordId, raterId, targetId, score, target.getCreditScore());
        return saved;
    }

    /** 某用户收到的评价（最新在前）。 */
    public List<Review> reviewsOf(long targetId) {
        return reviewDao.findByTarget(targetId);
    }

    /** 某条流转上的评价（双方各一条）。 */
    public List<Review> reviewsOfRecord(long recordId) {
        return reviewDao.findByRecord(recordId);
    }

    public double averageOf(long targetId) {
        return reviewDao.averageScoreByTarget(targetId);
    }

    public int countOf(long targetId) {
        return reviewDao.countByTarget(targetId);
    }

    /**
     * 待我评价的已完成流转：我参与、状态已完成、且我还没评过。
     * <p>界面上用于"待评价"清单，避免用户漏评。</p>
     */
    public List<ExchangeRecord> pendingFor(long userId) {
        List<ExchangeRecord> pending = new ArrayList<ExchangeRecord>();
        List<ExchangeRecord> candidates = new ArrayList<ExchangeRecord>();
        candidates.addAll(recordDao.findRequestedBy(userId));
        candidates.addAll(recordDao.findReceivedBy(userId));
        for (ExchangeRecord record : candidates) {
            if (record.getStatus() == ExchangeStatus.FINISHED
                    && !reviewDao.existsByRecordAndRater(record.getId(), userId)) {
                pending.add(record);
            }
        }
        return pending;
    }

    public ExchangeRecord requireRecord(long recordId) {
        return recordDao.findById(recordId).orElseThrow(() -> ExchangeRecord.notFound(recordId));
    }

    /** 该用户是否已经评价过这条流转（界面按钮置灰用）。 */
    public boolean hasReviewed(long recordId, long raterId) {
        return reviewDao.existsByRecordAndRater(recordId, raterId);
    }
}
