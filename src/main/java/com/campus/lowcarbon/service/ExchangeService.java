package com.campus.lowcarbon.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.campus.lowcarbon.common.AuthException;
import com.campus.lowcarbon.common.DuplicateException;
import com.campus.lowcarbon.common.NotFoundException;
import com.campus.lowcarbon.common.ValidationException;
import com.campus.lowcarbon.dao.ExchangeRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemStatus;
import com.campus.lowcarbon.domain.User;

/**
 * 流转业务服务（迭代三）：发起申请、接受、拒绝、取消、完成。
 * <p>
 * 一条流转会同时影响两张表（exchange_records 与 items.status），
 * 因此"接受"与"完成"都在同一业务方法里成对更新，状态机校验交给两个领域对象，
 * 避免界面层直接改状态导致数据不一致。
 * </p>
 */
public class ExchangeService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeService.class);

    private final UserDao userDao;
    private final ItemDao itemDao;
    private final ExchangeRecordDao recordDao;

    public ExchangeService(UserDao userDao, ItemDao itemDao, ExchangeRecordDao recordDao) {
        if (userDao == null || itemDao == null || recordDao == null) {
            throw new IllegalArgumentException("ExchangeService 依赖不能为空");
        }
        this.userDao = userDao;
        this.itemDao = itemDao;
        this.recordDao = recordDao;
    }

    /**
     * 对别人的物品发起流转申请。
     *
     * @param requesterId 申请人
     * @param itemId      物品
     * @param message     申请留言（可空）
     */
    public ExchangeRecord request(long requesterId, long itemId, String message) {
        User requester = requireActiveUser(requesterId);
        Item item = requireAvailableItem(itemId);
        if (item.getOwnerId() == requesterId) {
            throw new ValidationException("不能对自己的物品发起流转申请");
        }
        if (recordDao.existsOpen(itemId, requesterId)) {
            throw new DuplicateException("你已经申请过这件物品，请等待对方确认");
        }
        ExchangeRecord record = ExchangeRecord.builder()
                .itemId(item.getId())
                .requesterId(requester.getId())
                .ownerId(item.getOwnerId())
                .message(message)
                .status(ExchangeStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
        ExchangeRecord saved = recordDao.insert(record);
        log.info("发起流转申请：record={}, item={}, requester={}", saved.getId(), itemId, requesterId);
        return saved;
    }

    /**
     * 发布者接受申请：本方流程置"交易中"，物品由"在架"变"交易中"，
     * 同一物品上其它待确认的申请自动拒绝。
     */
    public ExchangeRecord accept(long actorId, long recordId) {
        ExchangeRecord record = requireRecord(recordId);
        record.ensureOwner(actorId);
        requireActiveUser(actorId);
        Item item = requireItem(record.getItemId());
        if (item.getStatus() != ItemStatus.ON_SALE) {
            throw new ValidationException("物品当前状态为「" + item.getStatus().label() + "」，无法接受申请");
        }
        ExchangeRecord accepted = record.changeStatus(ExchangeStatus.ACCEPTED);
        if (!recordDao.updateStatus(accepted.getId(), accepted.getStatus(), accepted.getFinishedAt())) {
            throw ExchangeRecord.notFound(recordId);
        }
        if (!itemDao.updateStatus(item.getId(), ItemStatus.LOCKED)) {
            throw Item.notFound(item.getId());
        }
        rejectCompeting(record);
        log.info("接受流转申请：record={}, item={}, owner={}", recordId, item.getId(), actorId);
        return accepted;
    }

    /** 发布者拒绝申请（物品保持原状）。 */
    public ExchangeRecord reject(long actorId, long recordId) {
        ExchangeRecord record = requireRecord(recordId);
        record.ensureOwner(actorId);
        ExchangeRecord rejected = record.changeStatus(ExchangeStatus.REJECTED);
        if (!recordDao.updateStatus(rejected.getId(), rejected.getStatus(), rejected.getFinishedAt())) {
            throw ExchangeRecord.notFound(recordId);
        }
        log.info("拒绝流转申请：record={}, owner={}", recordId, actorId);
        return rejected;
    }

    /**
     * 取消：待确认由申请方撤回；交易中双方均可取消。
     * <p>交易中被取消时物品回到"在架"，避免物品被永久锁死。</p>
     */
    public ExchangeRecord cancel(long actorId, long recordId) {
        ExchangeRecord record = requireRecord(recordId);
        record.ensureInvolves(actorId);
        if (record.getStatus() == ExchangeStatus.PENDING) {
            record.ensureRequester(actorId);
        }
        ExchangeRecord canceled = record.changeStatus(ExchangeStatus.CANCELED);
        if (!recordDao.updateStatus(canceled.getId(), canceled.getStatus(), canceled.getFinishedAt())) {
            throw ExchangeRecord.notFound(recordId);
        }
        if (record.getStatus() == ExchangeStatus.ACCEPTED) {
            itemDao.updateStatus(record.getItemId(), ItemStatus.ON_SALE);
        }
        log.info("取消流转申请：record={}, actor={}, from={}", recordId, actorId, record.getStatus());
        return canceled;
    }

    /**
     * 确认完成：流转置"已完成"并写入完成时间，物品由"交易中"变"已完成"。
     * <p>完成的物品不再出现在检索结果中，也不可再编辑。</p>
     */
    public ExchangeRecord finish(long actorId, long recordId) {
        ExchangeRecord record = requireRecord(recordId);
        record.ensureInvolves(actorId);
        Item item = requireItem(record.getItemId());
        if (item.getStatus() != ItemStatus.LOCKED) {
            throw new ValidationException("只有交易中的物品才能确认完成，当前状态为「"
                    + item.getStatus().label() + "」");
        }
        ExchangeRecord finished = record.changeStatus(ExchangeStatus.FINISHED);
        if (!recordDao.updateStatus(finished.getId(), finished.getStatus(), finished.getFinishedAt())) {
            throw ExchangeRecord.notFound(recordId);
        }
        if (!itemDao.updateStatus(item.getId(), ItemStatus.COMPLETED)) {
            throw Item.notFound(item.getId());
        }
        log.info("流转完成：record={}, item={}, actor={}", recordId, item.getId(), actorId);
        return finished;
    }

    /** 我收到的申请（我是发布者）。 */
    public List<ExchangeRecord> listReceived(long ownerId) {
        return recordDao.findReceivedBy(ownerId);
    }

    /** 我发起的申请。 */
    public List<ExchangeRecord> listRequested(long requesterId) {
        return recordDao.findRequestedBy(requesterId);
    }

    /** 某件物品的全部申请（仅发布者可看）。 */
    public List<ExchangeRecord> listByItem(long actorId, long itemId) {
        Item item = requireItem(itemId);
        if (item.getOwnerId() != actorId) {
            throw new AuthException("只有物品发布者才能查看该物品的申请记录");
        }
        return recordDao.findByItem(itemId);
    }

    /** 待我处理的申请数（发布者工作台红点）。 */
    public int pendingForOwner(long ownerId) {
        int count = 0;
        for (ExchangeRecord record : recordDao.findReceivedBy(ownerId)) {
            if (record.getStatus() == ExchangeStatus.PENDING) {
                count++;
            }
        }
        return count;
    }

    /** 按主键取流转记录，不存在抛业务异常。 */
    public ExchangeRecord requireRecord(long recordId) {
        return recordDao.findById(recordId).orElseThrow(() -> ExchangeRecord.notFound(recordId));
    }

    private void rejectCompeting(ExchangeRecord accepted) {
        for (ExchangeRecord other : recordDao.findOpenByItem(accepted.getItemId())) {
            if (other.getId() != accepted.getId() && other.getStatus() == ExchangeStatus.PENDING) {
                recordDao.updateStatus(other.getId(), ExchangeStatus.REJECTED, null);
                log.info("自动拒绝同一物品的其它申请：record={}", other.getId());
            }
        }
    }

    private Item requireItem(long itemId) {
        return itemDao.findById(itemId).orElseThrow(() -> Item.notFound(itemId));
    }

    /** 只有"在架"的物品可以被申请。 */
    private Item requireAvailableItem(long itemId) {
        Item item = requireItem(itemId);
        if (item.getStatus() != ItemStatus.ON_SALE) {
            throw new ValidationException("该物品当前不可申请，状态为「" + item.getStatus().label() + "」");
        }
        return item;
    }

    private User requireActiveUser(long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("用户不存在：id=" + userId));
        user.ensureActive();
        return user;
    }
}
