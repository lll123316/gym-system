package com.gym.dao;

import com.gym.model.CourseRoom;
import com.gym.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 教室/场地数据访问类 - 对应 course_room 表
 */
public class CourseRoomDAO {

    /**
     * 查询所有启用的教室/场地
     */
    public List<CourseRoom> findAll() throws SQLException {
        String sql = "SELECT * FROM course_room WHERE status = 1 ORDER BY id";
        List<CourseRoom> list = new ArrayList<>();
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
     * 查询所有教室/场地（含停用，后台管理用）
     */
    public List<CourseRoom> findAllWithOff() throws SQLException {
        String sql = "SELECT * FROM course_room ORDER BY id";
        List<CourseRoom> list = new ArrayList<>();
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
     * 根据ID查询场地
     */
    public CourseRoom findById(int id) throws SQLException {
        String sql = "SELECT * FROM course_room WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            rs = stmt.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return null;
    }

    /**
     * 新增场地
     */
    public boolean insert(CourseRoom r) throws SQLException {
        String sql = "INSERT INTO course_room (name, type, status, remark) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, r.getName());
            stmt.setString(2, r.getType());
            stmt.setInt(3, r.getStatus());
            stmt.setString(4, r.getRemark());
            boolean ok = stmt.executeUpdate() > 0;
            if (ok) {
                rs = stmt.getGeneratedKeys();
                if (rs.next()) r.setId(rs.getInt(1));
            }
            return ok;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 更新场地
     */
    public boolean update(CourseRoom r) throws SQLException {
        String sql = "UPDATE course_room SET name=?, type=?, status=?, remark=? WHERE id=?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, r.getName());
            stmt.setString(2, r.getType());
            stmt.setInt(3, r.getStatus());
            stmt.setString(4, r.getRemark());
            stmt.setInt(5, r.getId());
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 删除场地
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM course_room WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    private CourseRoom mapRow(ResultSet rs) throws SQLException {
        CourseRoom r = new CourseRoom();
        r.setId(rs.getInt("id"));
        r.setName(rs.getString("name"));
        r.setType(rs.getString("type"));
        r.setStatus(rs.getInt("status"));
        r.setRemark(rs.getString("remark"));
        return r;
    }
}
