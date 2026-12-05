package com.mycompany.holidaily.dao;

import com.mycompany.holidaily.model.Theme;
import com.mycompany.holidaily.util.DBUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ThemeDAO {

    // Only matches the month and day. NOT the year
    public List<Theme> findByMonthDay(int month, int day) throws SQLException {
        String sql = "SELECT id, name, holiday_date FROM themes "
                   + "WHERE MONTH(holiday_date) = ? AND DAY(holiday_date) = ? ORDER BY id";
        List<Theme> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, month);
            ps.setInt(2, day);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Theme(rs.getInt("id"), rs.getString("name"),
                                         rs.getDate("holiday_date").toString()));
                }
            }
        }
        return result;
    }

    // Picks random theme for the day
    public Theme findRandomForDate(java.time.LocalDate day) throws SQLException {
        String sql = "SELECT id, name, holiday_date FROM themes ORDER BY RAND(?) LIMIT 1";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, day.toEpochDay());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Theme(rs.getInt("id"), rs.getString("name"),
                            rs.getDate("holiday_date").toString());
                }
                return null;
            }
        }
    }

    public Theme findThemeForDate(java.time.LocalDate day) throws SQLException {
        List<Theme> onDay = findByMonthDay(day.getMonthValue(), day.getDayOfMonth());
        if (!onDay.isEmpty()) {
            return onDay.get(0);
        }
        return findRandomForDate(day);
    }
}
