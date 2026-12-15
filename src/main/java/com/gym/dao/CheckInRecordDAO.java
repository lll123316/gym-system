package com.gym.dao;

import com.gym.model.CheckInRecord;
import com.gym.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 入场核销记录数据访问类 - 对应 check_in_record 表
 */
public class CheckInRecordDAO {

    /**
     * 新增入场核销记录
     */
    public boolean insert(CheckInRecord record) throws SQLException {
        String sql = "INSERT INTO check_in_record (member_id, member_name, member_no, phone, entry_type, card_type, "
                + "remaining_times, amount, pay_method, operator, remark) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            if (record.getMemberId() != null) stmt.setInt(1, record.getMemberId());
            else stmt.setNull(1, java.sql.Types.INTEGER);
            stmt.setString(2, record.getMemberName());
            stmt.setString(3, record.getMemberNo());
            stmt.setString(4, record.getPhone());
            stmt.setString(5, record.getEntryType());
            stmt.setString(6, record.getCardType());
            stmt.setInt(7, record.getRemainingTimes());
            stmt.setDouble(8, record.getAmount());
            stmt.setString(9, record.getPayMethod());
            stmt.setString(10, record.getOperator());
            stmt.setString(11, record.getRemark());
            boolean ok = stmt.executeUpdate() > 0;
            if (ok) {
                rs = stmt.getGeneratedKeys();
                if (rs.next()) record.setId(rs.getInt(1));
            }
            return ok;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 统计今日入场人数
     */
    public int countToday() throws SQLException {
        String sql = "SELECT COUNT(*) FROM check_in_record WHERE DATE(check_in_time) = CURDATE()";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return 0;
    }

    /**
     * 统计今日散客入场人数（散客门票）
     */
    public int countTodayWalkIns() throws SQLException {
        String sql = "SELECT COUNT(*) FROM check_in_record "
                + "WHERE DATE(check_in_time) = CURDATE() AND entry_type = '散客门票'";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return 0;
    }

    /**
     * 查询今日最近入场记录（默认20条）
     */
    public List<CheckInRecord> findToday() throws SQLException {
        String sql = "SELECT * FROM check_in_record WHERE DATE(check_in_time) = CURDATE() "
                + "ORDER BY check_in_time DESC, id DESC LIMIT 20";
        List<CheckInRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 按条件查询入场记录
     *
     * @param startDate 开始日期（yyyy-MM-dd，可为空）
     * @param endDate   结束日期（yyyy-MM-dd，可为空）
     * @param keyword   姓名 / 手机号 / 会员编号 / 操作员 / 备注关键字（可为空）
     * @param entryType 入场类型（会员核销 / 散客门票，可为空）
     * @param limit     最大返回条数
     */
    public List<CheckInRecord> findByFilter(String startDate, String endDate, String keyword,
                                            String entryType, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM check_in_record WHERE 1 = 1");
        List<String> params = new ArrayList<>();

        if (startDate != null && !startDate.isEmpty()) {
            sql.append(" AND DATE(check_in_time) >= ?");
            params.add(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            sql.append(" AND DATE(check_in_time) <= ?");
            params.add(endDate);
        }
        if (entryType != null && !entryType.isEmpty()) {
            sql.append(" AND entry_type = ?");
            params.add(entryType);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (member_name LIKE ? OR phone LIKE ? OR member_no LIKE ?")
               .append(" OR operator LIKE ? OR remark LIKE ?)");
            String like = "%" + keyword + "%";
            for (int i = 0; i < 5; i++) params.add(like);
        }
        sql.append(" ORDER BY check_in_time DESC, id DESC");
        if (limit > 0) sql.append(" LIMIT ?");

        List<CheckInRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql.toString());
            int index = 1;
            for (String param : params) {
                stmt.setString(index++, param);
            }
            if (limit > 0) stmt.setInt(index, limit);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 判断会员今日是否有尚未退场的入场记录（次卡/私教课包避免重复扣次）
     */
    public boolean existsPendingTodayByMember(int memberId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM check_in_record WHERE member_id = ? "
                + "AND check_out_time IS NULL AND DATE(check_in_time) = CURDATE()";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, memberId);
            rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return false;
    }

    /**
     * 查询某会员的入场核销记录（会员卡记录用）
     */
    public List<CheckInRecord> findByMemberId(int memberId, int limit) throws SQLException {
        String sql = "SELECT * FROM check_in_record WHERE member_id = ? "
                + "ORDER BY check_in_time DESC, id DESC LIMIT ?";
        List<CheckInRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, memberId);
            stmt.setInt(2, limit);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 按主键查询单条入场记录
     */
    public CheckInRecord findById(int id) throws SQLException {
        String sql = "SELECT * FROM check_in_record WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            rs = stmt.executeQuery();
            if (rs.next()) return mapRow(rs);
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return null;
    }

    /**
     * 办理退场：写入退场时间与退场操作员（仅对尚未退场的记录生效）
     */
    public boolean checkout(int recordId, String operator) throws SQLException {
        String sql = "UPDATE check_in_record SET check_out_time = NOW(), check_out_operator = ? "
                + "WHERE id = ? AND check_out_time IS NULL";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, operator == null ? "" : operator);
            stmt.setInt(2, recordId);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 查询今日仍在场（已入场未退场）的记录
     */
    public List<CheckInRecord> findPendingToday() throws SQLException {
        String sql = "SELECT * FROM check_in_record WHERE check_out_time IS NULL "
                + "AND DATE(check_in_time) = CURDATE() ORDER BY check_in_time DESC, id DESC";
        List<CheckInRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 按条件查询退场记录（按退场日期过滤）
     *
     * @param startDate 退场开始日期（yyyy-MM-dd，可为空）
     * @param endDate   退场结束日期（yyyy-MM-dd，可为空）
     * @param keyword   姓名 / 手机号 / 会员编号 / 操作员 / 退场操作员 / 备注关键字（可为空）
     * @param entryType 入场类型（会员核销 / 散客门票，可为空）
     * @param limit     最大返回条数
     */
    public List<CheckInRecord> findCheckedOut(String startDate, String endDate, String keyword,
                                              String entryType, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM check_in_record WHERE check_out_time IS NOT NULL");
        List<String> params = new ArrayList<>();

        if (startDate != null && !startDate.isEmpty()) {
            sql.append(" AND DATE(check_out_time) >= ?");
            params.add(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            sql.append(" AND DATE(check_out_time) <= ?");
            params.add(endDate);
        }
        if (entryType != null && !entryType.isEmpty()) {
            sql.append(" AND entry_type = ?");
            params.add(entryType);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (member_name LIKE ? OR phone LIKE ? OR member_no LIKE ?")
               .append(" OR operator LIKE ? OR check_out_operator LIKE ? OR remark LIKE ?)");
            String like = "%" + keyword + "%";
            for (int i = 0; i < 6; i++) params.add(like);
        }
        sql.append(" ORDER BY check_out_time DESC, id DESC");
        if (limit > 0) sql.append(" LIMIT ?");

        List<CheckInRecord> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql.toString());
            int index = 1;
            for (String param : params) {
                stmt.setString(index++, param);
            }
            if (limit > 0) stmt.setInt(index, limit);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    private CheckInRecord mapRow(ResultSet rs) throws SQLException {
        CheckInRecord c = new CheckInRecord();
        c.setId(rs.getInt("id"));
        int mid = rs.getInt("member_id");
        c.setMemberId(rs.wasNull() ? null : mid);
        c.setMemberName(rs.getString("member_name"));
        c.setMemberNo(rs.getString("member_no"));
        c.setPhone(rs.getString("phone"));
        c.setEntryType(rs.getString("entry_type"));
        c.setCardType(rs.getString("card_type"));
        c.setRemainingTimes(rs.getInt("remaining_times"));
        c.setAmount(rs.getDouble("amount"));
        c.setPayMethod(rs.getString("pay_method"));
        c.setOperator(rs.getString("operator"));
        c.setCheckInTime(rs.getString("check_in_time"));
        c.setCheckOutTime(rs.getString("check_out_time"));
        c.setCheckOutOperator(rs.getString("check_out_operator"));
        c.setRemark(rs.getString("remark"));
        return c;
    }
}
