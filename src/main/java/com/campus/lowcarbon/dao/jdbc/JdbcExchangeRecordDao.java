package com.campus.lowcarbon.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
                statement.setLong(1, record.getItemId());
                statement.setLong(2, record.getRequesterId());
                statement.setLong(3, record.getOwnerId());
                statement.setString(4, record.getMessage());
                statement.setString(5, record.getStatus().code());
                statement.setString(6, toDbTime(record.getCreatedAt()));
                statement.setString(7, record.getFinishedAt() == null
                        ? null : toDbTime(record.getFinishedAt()));
                statement.executeUpdate();
                long id = generatedKey(statement);
                return record.toBuilder().id(id).build();
            }
        });
    }

    @Override
    public Optional<ExchangeRecord> findById(long id) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT " + COLUMNS + " FROM exchange_records WHERE id = ?")) {
                statement.setLong(1, id);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? Optional.of(map(rows)) : Optional.<ExchangeRecord>empty();
                }
            }
        });
    }

    @Override
    public List<ExchangeRecord> findByItem(long itemId) {
        return query("SELECT " + COLUMNS + " FROM exchange_records WHERE item_id = ? "
                + "ORDER BY id DESC", itemId);
    }

    @Override
    public List<ExchangeRecord> findRequestedBy(long requesterId) {
        return query("SELECT " + COLUMNS + " FROM exchange_records WHERE requester_id = ? "
                + "ORDER BY id DESC", requesterId);
    }

    @Override
    public List<ExchangeRecord> findReceivedBy(long ownerId) {
        return query("SELECT " + COLUMNS + " FROM exchange_records WHERE owner_id = ? "
                + "ORDER BY id DESC", ownerId);
    }

    @Override
    public List<ExchangeRecord> findOpenByItem(long itemId) {
        return query("SELECT " + COLUMNS + " FROM exchange_records WHERE item_id = ? "
                + "AND status IN ('PENDING', 'ACCEPTED') ORDER BY id DESC", itemId);
    }

    @Override
    public boolean existsOpen(long itemId, long requesterId) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM exchange_records WHERE item_id = ? AND requester_id = ? "
                            + "AND status IN ('PENDING', 'ACCEPTED')")) {
                statement.setLong(1, itemId);
                statement.setLong(2, requesterId);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() && rows.getInt(1) > 0;
                }
            }
        });
    }

    @Override
    public boolean updateStatus(long recordId, ExchangeStatus status, LocalDateTime finishedAt) {
        if (recordId <= 0) {
            throw new DaoException("更新流转记录失败：缺少主键");
        }
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE exchange_records SET status = ?, finished_at = ? WHERE id = ?")) {
                statement.setString(1, status.code());
                statement.setString(2, finishedAt == null ? null : toDbTime(finishedAt));
                statement.setLong(3, recordId);
                return statement.executeUpdate() > 0;
            }
        });
    }

    @Override
    public int countByStatus(ExchangeStatus status) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM exchange_records WHERE status = ?")) {
                statement.setString(1, status.code());
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? rows.getInt(1) : 0;
                }
            }
        });
    }

    private List<ExchangeRecord> query(String sql, long parameter) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, parameter);
                try (ResultSet rows = statement.executeQuery()) {
                    List<ExchangeRecord> records = new ArrayList<ExchangeRecord>();
                    while (rows.next()) {
                        records.add(map(rows));
                    }
                    return records;
                }
            }
        });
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
