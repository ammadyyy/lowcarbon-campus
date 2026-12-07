package com.campus.lowcarbon.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.campus.lowcarbon.common.DaoException;
import com.campus.lowcarbon.dao.BaseJdbcDao;
import com.campus.lowcarbon.dao.ConnectionProvider;
import com.campus.lowcarbon.dao.ExchangeRecordDao;
import com.campus.lowcarbon.domain.ExchangeRecord;
import com.campus.lowcarbon.domain.ExchangeStatus;

/**
 * 基于 JDBC + SQLite 的流转记录 DAO。
 * <p>状态字面量统一走 {@link ExchangeStatus#code()}，与建表脚本的 CHECK 约束保持一致。</p>
 * <p>迭代四重构：查询/统计/更新改用 {@link BaseJdbcDao} 的模板方法，
 * 删除了原先各自复制的 {@code query(sql, id)} 与手写 COUNT 流程。</p>
 */
public class JdbcExchangeRecordDao extends BaseJdbcDao implements ExchangeRecordDao {

    private static final String COLUMNS = "id, item_id, requester_id, owner_id, message, status, "
            + "created_at, finished_at";

    private static final String SQL_INSERT = "INSERT INTO exchange_records "
            + "(item_id, requester_id, owner_id, message, status, created_at, finished_at) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    public JdbcExchangeRecordDao(ConnectionProvider provider) {
        super(provider);
    }

    @Override
    public ExchangeRecord insert(ExchangeRecord record) {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                bind(statement, record.getItemId(), record.getRequesterId(), record.getOwnerId(),
                        record.getMessage(), record.getStatus().code(), record.getCreatedAt(),
                        record.getFinishedAt());
                statement.executeUpdate();
                return record.toBuilder().id(generatedKey(statement)).build();
            }
        });
    }

    @Override
    public Optional<ExchangeRecord> findById(long id) {
        return queryOne("SELECT " + COLUMNS + " FROM exchange_records WHERE id = ?",
                JdbcExchangeRecordDao::map, id);
    }

    @Override
    public List<ExchangeRecord> findByItem(long itemId) {
        return queryList("SELECT " + COLUMNS + " FROM exchange_records WHERE item_id = ? "
                + "ORDER BY id DESC", JdbcExchangeRecordDao::map, itemId);
    }

    @Override
    public List<ExchangeRecord> findRequestedBy(long requesterId) {
        return queryList("SELECT " + COLUMNS + " FROM exchange_records WHERE requester_id = ? "
                + "ORDER BY id DESC", JdbcExchangeRecordDao::map, requesterId);
    }

    @Override
    public List<ExchangeRecord> findReceivedBy(long ownerId) {
        return queryList("SELECT " + COLUMNS + " FROM exchange_records WHERE owner_id = ? "
                + "ORDER BY id DESC", JdbcExchangeRecordDao::map, ownerId);
    }

    @Override
    public List<ExchangeRecord> findOpenByItem(long itemId) {
        return queryList("SELECT " + COLUMNS + " FROM exchange_records WHERE item_id = ? "
                + "AND status IN ('PENDING', 'ACCEPTED') ORDER BY id DESC",
                JdbcExchangeRecordDao::map, itemId);
    }

    @Override
    public boolean existsOpen(long itemId, long requesterId) {
        return queryInt("SELECT COUNT(*) FROM exchange_records WHERE item_id = ? AND requester_id = ? "
                + "AND status IN ('PENDING', 'ACCEPTED')", itemId, requesterId) > 0;
    }

    @Override
    public boolean updateStatus(long recordId, ExchangeStatus status, LocalDateTime finishedAt) {
        if (recordId <= 0) {
            throw new DaoException("更新流转记录失败：缺少主键");
        }
        return update("UPDATE exchange_records SET status = ?, finished_at = ? WHERE id = ?",
                status.code(), finishedAt, recordId) > 0;
    }

    @Override
    public int countByStatus(ExchangeStatus status) {
        return queryInt("SELECT COUNT(*) FROM exchange_records WHERE status = ?", status.code());
    }

    @Override
    public List<ExchangeRecord> findAll() {
        return queryList("SELECT " + COLUMNS + " FROM exchange_records ORDER BY id DESC",
                JdbcExchangeRecordDao::map);
    }

    private static ExchangeRecord map(ResultSet rows) throws SQLException {
        String status = rows.getString("status");
        String finishedAt = rows.getString("finished_at");
        return ExchangeRecord.builder()
                .id(rows.getLong("id"))
                .itemId(rows.getLong("item_id"))
                .requesterId(rows.getLong("requester_id"))
                .ownerId(rows.getLong("owner_id"))
                .message(rows.getString("message"))
                .status(ExchangeStatus.fromCode(status.toUpperCase(Locale.ROOT)))
                .createdAt(fromDbTime(rows.getString("created_at")))
                .finishedAt(finishedAt == null ? null : fromDbTime(finishedAt))
                .build();
    }
}
