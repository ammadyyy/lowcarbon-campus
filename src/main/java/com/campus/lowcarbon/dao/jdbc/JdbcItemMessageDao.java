package com.campus.lowcarbon.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.campus.lowcarbon.dao.BaseJdbcDao;
import com.campus.lowcarbon.dao.ConnectionProvider;
import com.campus.lowcarbon.dao.ItemMessageDao;
import com.campus.lowcarbon.domain.ItemMessage;

/** 基于 JDBC + SQLite 的物品留言 DAO。 */
public class JdbcItemMessageDao extends BaseJdbcDao implements ItemMessageDao {

    private static final String COLUMNS = "id, item_id, from_user_id, to_user_id, content, created_at";

    private static final String SQL_INSERT = "INSERT INTO item_messages "
            + "(item_id, from_user_id, to_user_id, content, created_at) VALUES (?, ?, ?, ?, ?)";

    public JdbcItemMessageDao(ConnectionProvider provider) {
        super(provider);
    }

    @Override
    public ItemMessage insert(ItemMessage message) {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, message.getItemId());
                statement.setLong(2, message.getFromUserId());
                statement.setLong(3, message.getToUserId());
                statement.setString(4, message.getContent());
                statement.setString(5, toDbTime(message.getCreatedAt()));
                statement.executeUpdate();
                return message.toBuilder().id(generatedKey(statement)).build();
            }
        });
    }

    @Override
    public List<ItemMessage> findByItem(long itemId) {
        return query("SELECT " + COLUMNS + " FROM item_messages WHERE item_id = ? ORDER BY id", itemId);
    }

    @Override
    public List<ItemMessage> findInbox(long userId) {
        return query("SELECT " + COLUMNS + " FROM item_messages WHERE to_user_id = ? ORDER BY id DESC",
                userId);
    }

    @Override
    public int countByItem(long itemId) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM item_messages WHERE item_id = ?")) {
                statement.setLong(1, itemId);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? rows.getInt(1) : 0;
                }
            }
        });
    }

    private List<ItemMessage> query(String sql, long parameter) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, parameter);
                try (ResultSet rows = statement.executeQuery()) {
                    List<ItemMessage> messages = new ArrayList<ItemMessage>();
                    while (rows.next()) {
                        messages.add(map(rows));
                    }
                    return messages;
                }
            }
        });
    }

    private static ItemMessage map(ResultSet rows) throws SQLException {
        return ItemMessage.builder()
                .id(rows.getLong("id"))
                .itemId(rows.getLong("item_id"))
                .fromUserId(rows.getLong("from_user_id"))
                .toUserId(rows.getLong("to_user_id"))
                .content(rows.getString("content"))
                .createdAt(fromDbTime(rows.getString("created_at")))
                .build();
    }
}
