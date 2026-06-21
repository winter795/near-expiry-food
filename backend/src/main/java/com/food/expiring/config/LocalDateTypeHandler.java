package com.food.expiring.config;

import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;
import org.apache.ibatis.type.TypeHandler;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 自定义 LocalDate 类型处理器
 * 支持从数据库读取 DD/M/yyyy、yyyy-MM-dd 等多种格式的日期字符串
 */
@MappedTypes(LocalDate.class)
public class LocalDateTypeHandler implements TypeHandler<LocalDate> {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DMY_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy");

    @Override
    public void setParameter(PreparedStatement ps, int i, LocalDate parameter, JdbcType jdbcType) throws SQLException {
        if (parameter == null) {
            ps.setNull(i, java.sql.Types.DATE);
        } else {
            ps.setString(i, parameter.format(ISO_FORMATTER));
        }
    }

    @Override
    public LocalDate getResult(ResultSet rs, String columnName) throws SQLException {
        String value = rs.getString(columnName);
        return parseDate(value);
    }

    @Override
    public LocalDate getResult(ResultSet rs, int columnIndex) throws SQLException {
        String value = rs.getString(columnIndex);
        return parseDate(value);
    }

    @Override
    public LocalDate getResult(CallableStatement cs, int columnIndex) throws SQLException {
        String value = cs.getString(columnIndex);
        return parseDate(value);
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            // 先尝试 ISO 格式 yyyy-MM-dd
            return LocalDate.parse(value, ISO_FORMATTER);
        } catch (Exception e) {
            try {
                // 尝试 DD/M/yyyy 格式
                return LocalDate.parse(value, DMY_FORMATTER);
            } catch (Exception e2) {
                // 无法解析，返回 null
                return null;
            }
        }
    }
}
