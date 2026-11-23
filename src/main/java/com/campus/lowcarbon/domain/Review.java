package com.campus.lowcarbon.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import com.campus.lowcarbon.common.NotFoundException;
import com.campus.lowcarbon.common.ValidationException;

/**
 * 交易评价（迭代三）：流转完成后，双方对彼此的评价。
 * <p>score 为 1~5 分，直接驱动对方信用分变化，因此构造期做强校验。</p>
 */
public final class Review {

    /** 评价分数下限。 */
    public static final int MIN_SCORE = 1;
    /** 评价分数上限。 */
    public static final int MAX_SCORE = 5;
    /** 评价内容最大长度。 */
    public static final int COMMENT_MAX = 200;

    private final long id;
    private final long recordId;
    private final long raterId;
    private final long targetId;
    private final int score;
    private final String comment;
    private final LocalDateTime createdAt;

    private Review(Builder builder) {
        this.id = builder.id;
        this.recordId = builder.recordId;
        this.raterId = builder.raterId;
        this.targetId = builder.targetId;
        this.score = builder.score;
        this.comment = builder.comment;
        this.createdAt = builder.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static NotFoundException notFound(long id) {
        return new NotFoundException("评价不存在：id=" + id);
    }

    /**
     * 评分折算成的信用分增量：5 分 +4、4 分 +2、3 分 0、2 分 -2、1 分 -4。
     * <p>规则集中在实体里，服务和测试都调用同一处，避免两处口径不一致。</p>
     */
    public int creditDelta() {
        return (score - 3) * 2;
    }

    /** 把 1-5 分渲染成 ★★★★☆，界面与演示脚本共用同一套符号。 */
    public static String stars(int score) {
        StringBuilder text = new StringBuilder(MAX_SCORE);
        for (int i = 1; i <= MAX_SCORE; i++) {
            text.append(i <= score ? '★' : '☆');
        }
        return text.toString();
    }

    public long getId() {
        return id;
    }

    public long getRecordId() {
        return recordId;
    }

    public long getRaterId() {
        return raterId;
    }

    public long getTargetId() {
        return targetId;
    }

    public int getScore() {
        return score;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 列表展示用的一句话摘要。 */
    public String summary() {
        return recordId + " 号流转 " + score + " 星" + (comment.isEmpty() ? "" : "：" + comment);
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .recordId(recordId)
                .raterId(raterId)
                .targetId(targetId)
                .score(score)
                .comment(comment)
                .createdAt(createdAt);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Review)) {
            return false;
        }
        Review that = (Review) other;
        return id > 0 && id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Review{id=" + id + ", recordId=" + recordId + ", raterId=" + raterId
                + ", targetId=" + targetId + ", score=" + score + '}';
    }

    /** 评价构造器（Builder 模式）。 */
    public static final class Builder {

        private long id;
        private long recordId;
        private long raterId;
        private long targetId;
        private int score = 5;
        private String comment = "";
        private LocalDateTime createdAt = LocalDateTime.now();

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder recordId(long recordId) {
            this.recordId = recordId;
            return this;
        }

        public Builder raterId(long raterId) {
            this.raterId = raterId;
            return this;
        }

        public Builder targetId(long targetId) {
            this.targetId = targetId;
            return this;
        }

        public Builder score(int score) {
            this.score = score;
            return this;
        }

        public Builder comment(String comment) {
            this.comment = comment;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Review build() {
            if (recordId <= 0) {
                throw new ValidationException("评价必须关联流转记录");
            }
            if (raterId <= 0 || targetId <= 0) {
                throw new ValidationException("评价必须包含评价人与被评价人");
            }
            if (raterId == targetId) {
                throw new ValidationException("不能评价自己");
            }
            if (score < MIN_SCORE || score > MAX_SCORE) {
                throw new ValidationException("评分必须在 " + MIN_SCORE + "~" + MAX_SCORE + " 之间");
            }
            if (createdAt == null) {
                throw new ValidationException("评价时间不能为空");
            }
            String safeComment = comment == null ? "" : comment.trim();
            if (safeComment.length() > COMMENT_MAX) {
                throw new ValidationException("评价内容不能超过 " + COMMENT_MAX + " 字");
            }
            this.comment = safeComment;
            return new Review(this);
        }
    }
}
