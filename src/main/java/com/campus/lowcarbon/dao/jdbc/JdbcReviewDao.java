package com.campus.lowcarbon.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.campus.lowcarbon.dao.BaseJdbcDao;
import com.campus.lowcarbon.dao.ConnectionProvider;
import com.campus.lowcarbon.dao.ReviewDao;
import com.campus.lowcarbon.domain.Review;

/** 基于 JDBC + SQLite 的评价 DAO。 */
public class JdbcReviewDao extends BaseJdbcDao implements ReviewDao {

    private static final String COLUMNS = "id, record_id, rater_id, target_id, score, comment, created_at";

    private static final String SQL_INSERT = "INSERT INTO reviews "
            + "(record_id, rater_id, target_id, score, comment, created_at) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

    public JdbcReviewDao(ConnectionProvider provider) {
        super(provider);
    }

    @Override
    public Review insert(Review review) {
        return withConnection(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, review.getRecordId());
                statement.setLong(2, review.getRaterId());
                statement.setLong(3, review.getTargetId());
                statement.setInt(4, review.getScore());
                statement.setString(5, review.getComment());
                statement.setString(6, toDbTime(review.getCreatedAt()));
                statement.executeUpdate();
                return review.toBuilder().id(generatedKey(statement)).build();
            }
        });
    }

    @Override
    public List<Review> findByRecord(long recordId) {
        return query("SELECT " + COLUMNS + " FROM reviews WHERE record_id = ? ORDER BY id", recordId);
    }

    @Override
    public List<Review> findByTarget(long targetId) {
        return query("SELECT " + COLUMNS + " FROM reviews WHERE target_id = ? ORDER BY id DESC", targetId);
    }

    @Override
    public int countByTarget(long targetId) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM reviews WHERE target_id = ?")) {
                statement.setLong(1, targetId);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? rows.getInt(1) : 0;
                }
            }
        });
    }

    @Override
    public double averageScoreByTarget(long targetId) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT AVG(score) FROM reviews WHERE target_id = ?")) {
                statement.setLong(1, targetId);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        return 0.0d;
                    }
                    double average = rows.getDouble(1);
                    return rows.wasNull() ? 0.0d : average;
                }
            }
        });
    }

    @Override
    public boolean existsByRecordAndRater(long recordId, long raterId) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM reviews WHERE record_id = ? AND rater_id = ?")) {
                statement.setLong(1, recordId);
                statement.setLong(2, raterId);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() && rows.getInt(1) > 0;
                }
            }
        });
    }

    private List<Review> query(String sql, long parameter) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, parameter);
                try (ResultSet rows = statement.executeQuery()) {
                    List<Review> reviews = new ArrayList<Review>();
                    while (rows.next()) {
                        reviews.add(map(rows));
                    }
                    return reviews;
                }
            }
        });
    }

    private static Review map(ResultSet rows) throws SQLException {
        return Review.builder()
                .id(rows.getLong("id"))
                .recordId(rows.getLong("record_id"))
                .raterId(rows.getLong("rater_id"))
                .targetId(rows.getLong("target_id"))
                .score(rows.getInt("score"))
                .comment(rows.getString("comment"))
                .createdAt(fromDbTime(rows.getString("created_at")))
                .build();
    }
}
