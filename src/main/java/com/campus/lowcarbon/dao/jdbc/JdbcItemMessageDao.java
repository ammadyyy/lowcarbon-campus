package com.campus.lowcarbon.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import com.campus.lowcarbon.dao.BaseJdbcDao;
import com.campus.lowcarbon.dao.ConnectionProvider;
import com.campus.lowcarbon.dao.ItemMessageDao;
import com.campus.lowcarbon.domain.ItemMessage;

/**
 * 基于 JDBC + SQLite 的物品留言 DAO。
 * <p>迭代四重构：查询与计数改走模板方法，去掉重复的 query/COUNT 样板。</p>
 */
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
                bind(statement, message.getItemId(), message.getFromUserId(), message.getToUserId(),
                        message.getContent(), message.getCreatedAt());
                statement.executeUpdate();
                return message.toBuilder().id(generatedKey(statement)).build();
            }
        });
    }

    @Override
    public List<ItemMessage> findByItem(long itemId) {
        return queryList("SELECT " + COLUMNS + " FROM item_messages WHERE item_id = ? ORDER BY id",
                JdbcItemMessageDao::map, itemId);
    }

    @Override
    public List<ItemMessage> findInbox(long userId) {
        return queryList("SELECT " + COLUMNS + " FROM item_messages WHERE to_user_id = ? ORDER BY id DESC",
                JdbcItemMessageDao::map, userId);
    }

    @Override
    public int countByItem(long itemId) {
        return queryInt("SELECT COUNT(*) FROM item_messages WHERE item_id = ?", itemId);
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
