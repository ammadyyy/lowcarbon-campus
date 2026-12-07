package com.campus.lowcarbon.dao;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 结果集行映射器（迭代四重构新增）。
 * <p>
 * 把"一行 ResultSet → 一个领域对象"的转换从 DAO 的查询流程里抽出来，
 * 既让 {@link BaseJdbcDao#queryList} 可以复用同一套查询模板，
 * 也让映射逻辑可以脱离数据库单独测试（给一个 mock 的 ResultSet 即可）。
 * </p>
 *
 * @param <T> 映射得到的类型
 */
@FunctionalInterface
public interface RowMapper<T> {

    T map(ResultSet rows) throws SQLException;
}
