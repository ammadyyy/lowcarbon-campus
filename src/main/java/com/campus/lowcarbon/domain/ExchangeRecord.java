package com.campus.lowcarbon.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import com.campus.lowcarbon.common.NotFoundException;
import com.campus.lowcarbon.common.PermissionException;
import com.campus.lowcarbon.common.ValidationException;

/**
 * 流转记录（迭代三）：一次"申请 → 接受 → 完成"的完整凭证。
 * <p>
 * 不可变对象；状态迁移必须经过 {@link #changeStatus(ExchangeStatus)}，
 * 由 {@link ExchangeStatus#canTransitionTo(ExchangeStatus)} 守住院线，
 * 避免界面层直接改数据库把状态改成非法值。
 * </p>
 */
public final class ExchangeRecord {

    /** 申请留言最大长度。 */
    public static final int MESSAGE_MAX = 200;

    private final long id;
    private final long itemId;
    private final long requesterId;
    private final long ownerId;
    private final String message;
    private final ExchangeStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime finishedAt;

    private ExchangeRecord(Builder builder) {
        this.id = builder.id;
        this.itemId = builder.itemId;
        this.requesterId = builder.requesterId;
        this.ownerId = builder.ownerId;
        this.message = builder.message;
        this.status = builder.status;
        this.createdAt = builder.createdAt;
        this.finishedAt = builder.finishedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static NotFoundException notFound(long id) {
        return new NotFoundException("流转记录不存在：id=" + id);
    }

    public long getId() {
        return id;
    }

    public long getItemId() {
        return itemId;
    }

    public long getRequesterId() {
        return requesterId;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public String getMessage() {
        return message;
    }

    public ExchangeStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    /** 该用户是否参与了这条流转（申请方或发布者）。 */
    public boolean involves(long userId) {
        return requesterId == userId || ownerId == userId;
    }

    /** 是否由该用户发起申请。 */
    public boolean isRequestedBy(long userId) {
        return requesterId == userId;
    }

    /** 是否是该物品的发布者。 */
    public boolean isOwnedBy(long userId) {
        return ownerId == userId;
    }

    /** 除该用户外的另一方。 */
    public long counterpartOf(long userId) {
        if (userId == requesterId) {
            return ownerId;
        }
        if (userId == ownerId) {
            return requesterId;
        }
        throw new PermissionException("与当前流转无关的用户不能操作该记录");
    }

    /** 只有参与方才能查看/操作。 */
    public ExchangeRecord ensureInvolves(long userId) {
        if (!involves(userId)) {
            throw new PermissionException("只能操作与自己相关的流转记录");
        }
        return this;
    }

    /** 只有发布者才能接受/拒绝/确认完成。 */
    public ExchangeRecord ensureOwner(long userId) {
        if (!isOwnedBy(userId)) {
            throw new PermissionException("只有物品发布者才能处理该申请");
        }
        return this;
    }

    /** 只有申请方才能撤回申请。 */
    public ExchangeRecord ensureRequester(long userId) {
        if (!isRequestedBy(userId)) {
            throw new PermissionException("只有申请方才能撤回该申请");
        }
        return this;
    }

    /**
     * 状态迁移：非法迁移直接抛业务异常。
     *
     * @throws ValidationException 当前状态不允许迁移到目标状态
     */
    public ExchangeRecord changeStatus(ExchangeStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new ValidationException("流转状态不能从「" + status.label()
                    + "」变更为「" + (target == null ? "空" : target.label()) + "」");
        }
        Builder builder = toBuilder().status(target);
        if (target == ExchangeStatus.FINISHED) {
            builder.finishedAt(LocalDateTime.now());
        }
        return builder.build();
    }

    /** 列表展示用的一句话摘要。 */
    public String summary() {
        return "#" + id + " 物品#" + itemId + " 申请人#" + requesterId
                + " [" + status.label() + "]";
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .itemId(itemId)
                .requesterId(requesterId)
                .ownerId(ownerId)
                .message(message)
                .status(status)
                .createdAt(createdAt)
                .finishedAt(finishedAt);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ExchangeRecord)) {
            return false;
        }
        ExchangeRecord that = (ExchangeRecord) other;
        return id > 0 && id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ExchangeRecord{id=" + id + ", itemId=" + itemId + ", requesterId=" + requesterId
                + ", ownerId=" + ownerId + ", status=" + status + '}';
    }

    /** 流转记录构造器（Builder 模式）。 */
    public static final class Builder {

        private long id;
        private long itemId;
        private long requesterId;
        private long ownerId;
        private String message = "";
        private ExchangeStatus status = ExchangeStatus.PENDING;
        private LocalDateTime createdAt = LocalDateTime.now();
        private LocalDateTime finishedAt;

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder itemId(long itemId) {
            this.itemId = itemId;
            return this;
        }

        public Builder requesterId(long requesterId) {
            this.requesterId = requesterId;
            return this;
        }

        public Builder ownerId(long ownerId) {
            this.ownerId = ownerId;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder status(ExchangeStatus status) {
            this.status = status;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder finishedAt(LocalDateTime finishedAt) {
            this.finishedAt = finishedAt;
            return this;
        }

        public ExchangeRecord build() {
            if (itemId <= 0) {
                throw new ValidationException("流转记录必须关联物品");
            }
            if (requesterId <= 0 || ownerId <= 0) {
                throw new ValidationException("流转记录必须包含申请方与发布者");
            }
            if (requesterId == ownerId) {
                throw new ValidationException("不能对自己的物品发起流转申请");
            }
            if (status == null) {
                throw new ValidationException("流转状态不能为空");
            }
            if (createdAt == null) {
                throw new ValidationException("流转创建时间不能为空");
            }
            String safeMessage = message == null ? "" : message.trim();
            if (safeMessage.length() > MESSAGE_MAX) {
                throw new ValidationException("申请留言不能超过 " + MESSAGE_MAX + " 字");
            }
            this.message = safeMessage;
            return new ExchangeRecord(this);
        }
    }
}
