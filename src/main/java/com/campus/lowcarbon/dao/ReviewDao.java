package com.campus.lowcarbon.dao;

import java.util.List;

import com.campus.lowcarbon.domain.Review;

/** 交易评价数据访问接口（迭代三）。 */
public interface ReviewDao {

    Review insert(Review review);

    /** 某条流转记录上的全部评价（双方各一条）。 */
    List<Review> findByRecord(long recordId);

    /** 别人给某用户的评价，最新在前。 */
    List<Review> findByTarget(long targetId);

    /** 某用户收到的评价数。 */
    int countByTarget(long targetId);

    /** 某用户的平均分；没有评价时返回 0。 */
    double averageScoreByTarget(long targetId);

    /** 该用户是否已评价过这条流转（数据库 UNIQUE 兜底，这里做友好提示）。 */
    boolean existsByRecordAndRater(long recordId, long raterId);
}
