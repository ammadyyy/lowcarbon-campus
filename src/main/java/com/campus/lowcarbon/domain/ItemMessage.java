package com.campus.lowcarbon.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import com.campus.lowcarbon.common.NotFoundException;
import com.campus.lowcarbon.common.ValidationException;

/**
 * 物品留言（迭代三）：供需沟通的最小单元。
 * <p>围绕某件物品公开留言，发起流转申请前先问清成色、交接地点等细节。</p>
 */
public final class ItemMessage {

    /** 留言内容最大长度。 */
    public static final int CONTENT_MAX = 200;

    private final long id;
    private final long itemId;
    private final long fromUserId;
    private final long toUserId;
    private final String content;
    private final LocalDateTime createdAt;

    private ItemMessage(Builder builder) {
        this.id = builder.id;
        this.itemId = builder.itemId;
        this.fromUserId = builder.fromUserId;
        this.toUserId = builder.toUserId;
        this.content = builder.content;
        this.createdAt = builder.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static NotFoundException notFound(long id) {
        return new NotFoundException("留言不存在：id=" + id);
    }

    public long getId() {
        return id;
    }

    public long getItemId() {
        return itemId;
    }

    public long getFromUserId() {
        return fromUserId;
    }

    public long getToUserId() {
        return toUserId;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 该留言是否由该用户发出。 */
    public boolean isSentBy(long userId) {
        return fromUserId == userId;
    }

    /** 该用户是否能看到这条留言（物品留言对双方可见）。 */
    public boolean involves(long userId) {
        return fromUserId == userId || toUserId == userId;
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .itemId(itemId)
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .content(content)
                .createdAt(createdAt);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ItemMessage)) {
            return false;
        }
        ItemMessage that = (ItemMessage) other;
        return id > 0 && id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ItemMessage{id=" + id + ", itemId=" + itemId + ", from=" + fromUserId
                + ", to=" + toUserId + '}';
    }

    /** 留言构造器（Builder 模式）。 */
    public static final class Builder {

        private long id;
        private long itemId;
        private long fromUserId;
        private long toUserId;
        private String content = "";
        private LocalDateTime createdAt = LocalDateTime.now();

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder fromUserId(long fromUserId) {
            this.fromUserId = fromUserId;
            return this;
        }

        public Builder toUserId(long toUserId) {
            this.toUserId = toUserId;
            return this;
        }

        public Builder content(String content) {
            this.content = content;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ItemMessage build() {
            if (itemId <= 0) {
                throw new ValidationException("留言必须关联物品");
            }
            if (fromUserId <= 0 || toUserId <= 0) {
                throw new ValidationException("留言必须包含发送者与接收者");
            }
            if (fromUserId == toUserId) {
                throw new ValidationException("不能给自己留言");
            }
            if (createdAt == null) {
                throw new ValidationException("留言时间不能为空");
            }
            String safeContent = content == null ? "" : content.trim();
            if (safeContent.isEmpty()) {
                throw new ValidationException("留言内容不能为空");
            }
            if (safeContent.length() > CONTENT_MAX) {
                throw new ValidationException("留言不能超过 " + CONTENT_MAX + " 字");
            }
            this.content = safeContent;
            return new ItemMessage(this);
        }
    }
}
