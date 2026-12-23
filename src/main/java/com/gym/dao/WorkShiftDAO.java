package com.gym.dao;

import com.gym.model.WorkShift;
import com.gym.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 班次数据访问层
 * 提供班次表的CRUD操作
 */
public class WorkShiftDAO {

    /**
     * 查询所有班次记录（按日期倒序）
     */
    public List<WorkShift> findAll() {
        List<WorkShift> list = new ArrayList<>();
        String sql = "SELECT * FROM work_shift ORDER BY shift_date DESC, start_time ASC";
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            while (rs.next()) {
                list.add(resultSetToWorkShift(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 搜索班次（按姓名、职位、状态模糊查询）
     */
    public List<WorkShift> search(String keyword) {
        List<WorkShift> list = new ArrayList<>();
        String sql = "SELECT * FROM work_shift WHERE staff_name LIKE ? OR position LIKE ? OR status LIKE ? OR remark LIKE ? ORDER BY shift_date DESC, start_time ASC";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            String like = "%" + keyword + "%";
            pstmt.setString(1, like);
            pstmt.setString(2, like);
            pstmt.setString(3, like);
            pstmt.setString(4, like);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(resultSetToWorkShift(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.closeAll(conn, pstmt, rs);
        }
        return list;
    }

    /**
     * 查询员工排班中出现过的教练 / 会籍（去重，按岗位 + 姓名排序）
     * 仅返回岗位为「教练」「会籍」的员工，不会包含保洁、前台、店长等其他岗位
     * keyword 为空时返回全部；否则按姓名或岗位模糊匹配
     */
    public List<WorkShift> findStaff(String keyword) {
        List<WorkShift> list = new ArrayList<>();
        String sql = "SELECT DISTINCT staff_name, position FROM work_shift "
                + "WHERE position IN ('教练', '会籍') "
                + "AND (? = '' OR staff_name LIKE ? OR position LIKE ?) "
                + "ORDER BY FIELD(position, '教练', '会籍'), staff_name";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            String kw = keyword == null ? "" : keyword.trim();
            pstmt.setString(1, kw);
            pstmt.setString(2, "%" + kw + "%");
            pstmt.setString(3, "%" + kw + "%");
            rs = pstmt.executeQuery();
            while (rs.next()) {
                WorkShift ws = new WorkShift();
                ws.setStaffName(rs.getString("staff_name"));
                ws.setPosition(rs.getString("position"));
                list.add(ws);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.closeAll(conn, pstmt, rs);
        }
        return list;
    }

    /**
     * 校验员工在排班表中是否存在，且岗位为「教练」或「会籍」
     */
    public boolean staffExists(String staffName, String position) {
        if (staffName == null || staffName.trim().isEmpty() || position == null || position.trim().isEmpty()) return false;
        String sql = "SELECT 1 FROM work_shift WHERE staff_name = ? AND position = ? AND position IN ('教练', '会籍') LIMIT 1";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, staffName.trim());
            pstmt.setString(2, position.trim());
            rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.closeAll(conn, pstmt, rs);
        }
    }

    /**
     * 根据日期查询班次
     */
    public List<WorkShift> findByDate(String date) {
        List<WorkShift> list = new ArrayList<>();
        String sql = "SELECT * FROM work_shift WHERE shift_date = ? ORDER BY start_time ASC";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, date);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(resultSetToWorkShift(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.closeAll(conn, pstmt, rs);
        }
        return list;
    }

    /**
     * 新增班次
     */
    public boolean insert(WorkShift ws) {
        String sql = "INSERT INTO work_shift (staff_name, position, shift_date, start_time, end_time, status, remark) VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, ws.getStaffName());
            pstmt.setString(2, ws.getPosition());
            pstmt.setString(3, ws.getShiftDate());
            pstmt.setString(4, ws.getStartTime());
            pstmt.setString(5, ws.getEndTime());
            pstmt.setString(6, ws.getStatus());
            pstmt.setString(7, ws.getRemark());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.closeAll(conn, pstmt, null);
        }
    }

    /**
     * 更新班次
     */
    public boolean update(WorkShift ws) {
        String sql = "UPDATE work_shift SET staff_name=?, position=?, shift_date=?, start_time=?, end_time=?, status=?, remark=? WHERE id=?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, ws.getStaffName());
            pstmt.setString(2, ws.getPosition());
            pstmt.setString(3, ws.getShiftDate());
            pstmt.setString(4, ws.getStartTime());
            pstmt.setString(5, ws.getEndTime());
            pstmt.setString(6, ws.getStatus());
            pstmt.setString(7, ws.getRemark());
            pstmt.setInt(8, ws.getId());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.closeAll(conn, pstmt, null);
        }
    }

    /**
     * 删除班次
     */
    public boolean delete(int id) {
        String sql = "DELETE FROM work_shift WHERE id=?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.closeAll(conn, pstmt, null);
        }
    }

    /**
     * 将ResultSet转换为WorkShift对象
     */
    private WorkShift resultSetToWorkShift(ResultSet rs) throws SQLException {
        WorkShift ws = new WorkShift();
        ws.setId(rs.getInt("id"));
        ws.setStaffName(rs.getString("staff_name"));
        ws.setPosition(rs.getString("position") != null ? rs.getString("position") : "");
        ws.setShiftDate(rs.getDate("shift_date") != null ? rs.getDate("shift_date").toString() : "");
        ws.setStartTime(rs.getTime("start_time") != null ? rs.getTime("start_time").toString().substring(0, 5) : "");
        ws.setEndTime(rs.getTime("end_time") != null ? rs.getTime("end_time").toString().substring(0, 5) : "");
        ws.setStatus(rs.getString("status") != null ? rs.getString("status") : "在岗");
        ws.setRemark(rs.getString("remark") != null ? rs.getString("remark") : "");
        Timestamp ts = rs.getTimestamp("create_time");
        ws.setCreateTime(ts != null ? ts.toString().substring(0, 19) : "");
        return ws;
    }
}
