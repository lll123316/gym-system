package com.gym.dao;

import com.gym.model.Member;
import com.gym.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 会员数据访问类 - 对应 member 表
 * 健身房会员：含持卡类型与到期日期
 */
public class MemberDAO {

    /**
     * 查询所有会员
     */
    public List<Member> findAll() throws SQLException {
        String sql = "SELECT * FROM member ORDER BY create_time DESC";
        List<Member> list = new ArrayList<>();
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
     * 根据ID查询会员
     */
    public Member findById(int id) throws SQLException {
        String sql = "SELECT * FROM member WHERE id = ?";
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
     * 搜索会员（编号、姓名或手机号）
     */
    public List<Member> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM member WHERE member_no LIKE ? OR name LIKE ? OR phone LIKE ? ORDER BY create_time DESC";
        List<Member> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            String like = "%" + keyword + "%";
            stmt.setString(1, like);
            stmt.setString(2, like);
            stmt.setString(3, like);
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
     * 新增会员
     */
    public boolean insert(Member member) throws SQLException {
        String sql = "INSERT INTO member (member_no, name, phone, card_type, expire_date, remaining_times, "
                + "coach_name, consultant_name, remark) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, member.getMemberNo());
            stmt.setString(2, member.getName());
            stmt.setString(3, member.getPhone());
            stmt.setString(4, member.getCardType());
            stmt.setString(5, member.getExpireDate());
            stmt.setInt(6, member.getRemainingTimes());
            stmt.setString(7, member.getCoachName() == null ? "" : member.getCoachName());
            stmt.setString(8, member.getConsultantName() == null ? "" : member.getConsultantName());
            stmt.setString(9, member.getRemark());
            boolean ok = stmt.executeUpdate() > 0;
            if (ok) {
                rs = stmt.getGeneratedKeys();
                if (rs.next()) member.setId(rs.getInt(1));
            }
            return ok;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 更新会员的持卡信息（办卡/续费后调用）
     */
    public boolean updateCardInfo(int id, String cardType, String expireDate, int remainingTimes) throws SQLException {
        String sql = "UPDATE member SET card_type = ?, expire_date = ?, remaining_times = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, cardType);
            stmt.setString(2, expireDate);
            stmt.setInt(3, remainingTimes);
            stmt.setInt(4, id);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 次卡/私教课包核销一次（仅当剩余次数大于0时）
     */
    public boolean decrementRemainingTimes(int id) throws SQLException {
        String sql = "UPDATE member SET remaining_times = remaining_times - 1 WHERE id = ? AND remaining_times > 0";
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

    /**
     * 根据姓名查询会员（课程预约只记录会员姓名，核销扣次时按姓名匹配，同名取最早建档的一条）
     */
    public Member findByName(String name) throws SQLException {
        String sql = "SELECT * FROM member WHERE name = ? ORDER BY id LIMIT 1";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, name);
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
     * 按姓名查询所有同名会员ID（用于判断姓名是否唯一对应一位会员）
     */
    public List<Integer> findIdsByName(String name) throws SQLException {
        String sql = "SELECT id FROM member WHERE name = ? ORDER BY id";
        List<Integer> ids = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, name);
            rs = stmt.executeQuery();
            while (rs.next()) ids.add(rs.getInt(1));
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return ids;
    }

    /**
     * 增加次卡/私教课包剩余次数（核销失败回补用）
     */
    public boolean incrementRemainingTimes(int id) throws SQLException {
        String sql = "UPDATE member SET remaining_times = remaining_times + 1 WHERE id = ?";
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

    /**
     * 统计今日新增会员数
     */
    public int countTodayNew() throws SQLException {
        String sql = "SELECT COUNT(*) FROM member WHERE DATE(create_time) = CURDATE()";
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
     * 更新会员基本信息（姓名/手机/编号/备注；持卡信息由办卡续费流程单独更新）
     */
    public boolean update(Member member) throws SQLException {
        String sql = "UPDATE member SET member_no = ?, name = ?, phone = ?, card_type = ?, expire_date = ?, "
                + "remaining_times = ?, coach_name = ?, consultant_name = ?, remark = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, member.getMemberNo());
            stmt.setString(2, member.getName());
            stmt.setString(3, member.getPhone());
            stmt.setString(4, member.getCardType());
            stmt.setString(5, member.getExpireDate());
            stmt.setInt(6, member.getRemainingTimes());
            stmt.setString(7, member.getCoachName() == null ? "" : member.getCoachName());
            stmt.setString(8, member.getConsultantName() == null ? "" : member.getConsultantName());
            stmt.setString(9, member.getRemark());
            stmt.setInt(10, member.getId());
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 删除会员
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM member WHERE id = ?";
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

    private Member mapRow(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setId(rs.getInt("id"));
        m.setMemberNo(rs.getString("member_no"));
        m.setName(rs.getString("name"));
        m.setPhone(rs.getString("phone"));
        m.setCardType(rs.getString("card_type"));
        m.setExpireDate(rs.getString("expire_date"));
        m.setRemainingTimes(rs.getInt("remaining_times"));
        m.setCoachName(rs.getString("coach_name"));
        m.setConsultantName(rs.getString("consultant_name"));
        m.setRemark(rs.getString("remark"));
        m.setCreateTime(rs.getString("create_time"));
        return m;
    }
}
