package com.campus.lowcarbon.dao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;

/** 流转记录数据访问接口（迭代三）。 */
public interface ExchangeRecordDao {

    ExchangeRecord insert(ExchangeRecord record);

    Optional<ExchangeRecord> findById(long id);

    /** 某件物品的全部流转申请，最新在前。 */
    List<ExchangeRecord> findByItem(long itemId);

    /** 我发起过的申请，最新在前。 */
    List<ExchangeRecord> findRequestedBy(long requesterId);

    /** 别人对我物品发起的申请（我作为发布者），最新在前。 */
    List<ExchangeRecord> findReceivedBy(long ownerId);

    /** 某件物品上仍进行中（待确认/交易中）的申请。 */
    List<ExchangeRecord> findOpenByItem(long itemId);

    /** 某用户与某物品之间是否已有进行中的申请（防止重复申请）。 */
    boolean existsOpen(long itemId, long requesterId);

    /** 仅更新状态与完成时间。 */
    boolean updateStatus(long recordId, ExchangeStatus status, LocalDateTime finishedAt);

    /** 按状态统计条数（工作台用）。 */
    int countByStatus(ExchangeStatus status);

    /** 全站流转记录（迭代四 CSV 导出用），最新在前。 */
    List<ExchangeRecord> findAll();
}
