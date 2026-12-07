package com.campus.lowcarbon.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
                bind(statement, review.getRecordId(), review.getRaterId(), review.getTargetId(),
                        review.getScore(), review.getComment(), review.getCreatedAt());
                statement.executeUpdate();
                return review.toBuilder().id(generatedKey(statement)).build();
            }
        });
    }

    @Override
    public List<Review> findByRecord(long recordId) {
        return queryList("SELECT " + COLUMNS + " FROM reviews WHERE record_id = ? ORDER BY id",
                JdbcReviewDao::map, recordId);
    }

    @Override
    public List<Review> findByTarget(long targetId) {
        return queryList("SELECT " + COLUMNS + " FROM reviews WHERE target_id = ? ORDER BY id DESC",
                JdbcReviewDao::map, targetId);
    }

    @Override
    public int countByTarget(long targetId) {
        return queryInt("SELECT COUNT(*) FROM reviews WHERE target_id = ?", targetId);
    }

    @Override
    public double averageScoreByTarget(long targetId) {
        return queryDouble("SELECT AVG(score) FROM reviews WHERE target_id = ?", targetId);
    }

    @Override
    public boolean existsByRecordAndRater(long recordId, long raterId) {
        return queryInt("SELECT COUNT(*) FROM reviews WHERE record_id = ? AND rater_id = ?",
                recordId, raterId) > 0;
    }

    /** 行映射：评价不涉及其它实体，直接从结果集构造。 */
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
