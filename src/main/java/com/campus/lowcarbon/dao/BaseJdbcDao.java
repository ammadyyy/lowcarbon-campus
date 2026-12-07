package com.campus.lowcarbon.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.campus.lowcarbon.common.DaoException;

/**
 * JDBC 数据访问模板类（模板方法模式）。
 * <p>
 * 子类只需实现"取连接之后做什么"，连接获取/关闭、异常包装、事务提交回滚
 * 等重复代码全部收敛到这里，这是消除"重复代码"坏味道的第一步重构。
 * </p>
 * <p>
 * 迭代四又向下推进了一层：{@link #queryList}、{@link #count}、{@link #update}
 * 把"准备语句 → 绑定参数 → 遍历结果集 → 关闭资源"四段样板代码也收进来了。
 * 三个 DAO 里原有的 {@code query(sql, id)} 私有方法都属于这种重复，重构后直接删除。
 * </p>
 */
public abstract class BaseJdbcDao {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final ConnectionProvider provider;

    protected BaseJdbcDao(ConnectionProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("ConnectionProvider 不能为空");
        }
        this.provider = provider;
    }

    protected ConnectionProvider provider() {
        return provider;
    }

    /** 模板方法：获取连接 → 执行 → 自动关闭连接 → 统一异常转换。 */
    protected <R> R withConnection(SqlFunction<R> work) {
        try (Connection connection = provider.getConnection()) {
            return work.apply(connection);
        } catch (SQLException ex) {
            throw new DaoException("数据库操作失败：" + ex.getMessage(), ex);
        }
    }

    /** 模板方法：在单个事务中执行，异常时回滚。 */
    protected <R> R inTransaction(SqlFunction<R> work) {
        try (Connection connection = provider.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                R result = work.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                rollbackQuietly(connection, ex);
                throw ex;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException ex) {
            throw new DaoException("事务执行失败：" + ex.getMessage(), ex);
        }
    }

    private static void rollbackQuietly(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            cause.addSuppressed(rollbackFailure);
        }
    }

    /** 读取自增主键。 */
    protected static long generatedKey(PreparedStatement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
        }
        throw new SQLException("插入记录后未获得自增主键");
    }

    /** 数据库中的时间以 ISO-8601 文本存储，便于直接阅读与导出。 */
    protected static String toDbTime(LocalDateTime time) {
        return time == null ? null : TIME_FORMAT.format(time);
    }

    /** 解析数据库中的时间文本。 */
    protected static LocalDateTime fromDbTime(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new DaoException("数据库中的时间格式非法：" + text, ex);
        }
    }

    /** LIKE 查询的参数转义，避免用户输入的 % 与 _ 变成通配符。 */
    protected static String likePattern(String keyword) {
        String escaped = keyword.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    /** 关闭语句时静默失败（用于 finally 中的清理）。 */
    protected static void closeQuietly(Statement statement) {
        if (statement != null) {
            try {
                statement.close();
            } catch (SQLException ignored) {
                // 清理阶段的异常不应覆盖主流程异常
            }
        }
    }

    // ------------------------------------------------------------------
    // 迭代四新增：把"准备语句 + 绑定参数 + 遍历结果 + 关闭资源"收敛成模板方法
    // ------------------------------------------------------------------

    /** 查询多行：子类只写 SQL 与行映射。 */
    protected <T> List<T> queryList(String sql, RowMapper<T> mapper, Object... params) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet rows = statement.executeQuery()) {
                    List<T> result = new ArrayList<T>();
                    while (rows.next()) {
                        result.add(mapper.map(rows));
                    }
                    return result;
                }
            }
        });
    }

    /** 查询单行。 */
    protected <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = queryList(sql, mapper, params);
        return rows.isEmpty() ? Optional.<T>empty() : Optional.of(rows.get(0));
    }

    /** 查询单个整数（COUNT 等）；没有结果时返回 0。 */
    protected int queryInt(String sql, Object... params) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? rows.getInt(1) : 0;
                }
            }
        });
    }

    /** 查询单个浮点数（AVG 等）；NULL 视为 0。 */
    protected double queryDouble(String sql, Object... params) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        return 0.0d;
                    }
                    double value = rows.getDouble(1);
                    return rows.wasNull() ? 0.0d : value;
                }
            }
        });
    }

    /** 执行 UPDATE / DELETE，返回受影响行数。 */
    protected int update(String sql, Object... params) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, params);
                return statement.executeUpdate();
            }
        });
    }

    /**
     * 统一参数绑定：支持常见 JDBC 类型，时间自动转 ISO 文本，布尔转 0/1。
     * <p>参数顺序与 SQL 占位符一一对应；null 用 setObject(index, null) 处理。</p>
     */
    protected static void bind(PreparedStatement statement, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            int index = i + 1;
            if (value == null) {
                statement.setObject(index, null);
            } else if (value instanceof LocalDateTime) {
                statement.setString(index, toDbTime((LocalDateTime) value));
            } else if (value instanceof Boolean) {
                statement.setInt(index, ((Boolean) value) ? 1 : 0);
            } else if (value instanceof Number || value instanceof String) {
                statement.setObject(index, value);
            } else if (value instanceof Enum) {
                statement.setString(index, ((Enum<?>) value).name());
            } else {
                statement.setString(index, String.valueOf(value));
            }
        }
    }
}
