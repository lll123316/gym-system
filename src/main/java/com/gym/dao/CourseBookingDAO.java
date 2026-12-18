package com.gym.dao;

import com.gym.model.CourseBooking;
import com.gym.model.CourseCheckoutResult;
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
 * 课程/场地预约数据访问类 - 对应 course_booking 表
 * 支持按日期查询、时间冲突校验、状态流转（已预约/已核销/已取消）
 */
public class CourseBookingDAO {

    /**
     * 查询指定日期的所有课程（包含已取消，便于排期面板展示状态）
     */
    public List<CourseBooking> findByDate(String date) throws SQLException {
        String sql = "SELECT * FROM course_booking WHERE booking_date = ? ORDER BY start_time, room_id";
        List<CourseBooking> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, date);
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
     * 查询全部课程预约记录（按上课日期、开始时间倒序，用于会员选课查询）
     */
    public List<CourseBooking> findAll() throws SQLException {
        String sql = "SELECT * FROM course_booking ORDER BY booking_date DESC, start_time DESC, room_id";
        List<CourseBooking> list = new ArrayList<>();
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
     * 查询某位会员的课程预约记录（会员卡记录弹窗用）
     */
    public List<CourseBooking> findByMemberId(int memberId, int limit) throws SQLException {
        String sql = "SELECT * FROM course_booking WHERE member_id = ? "
                + "ORDER BY booking_date DESC, start_time DESC, id DESC LIMIT ?";
        List<CourseBooking> list = new ArrayList<>();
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
     * 按日期与关键字模糊查询课程预约（课程学员查询用）
     * date 为空时查询全部日期；keyword 模糊匹配课程名称、教练、场地、学员姓名
     */
    public List<CourseBooking> search(String date, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM course_booking WHERE 1=1");
        List<String> params = new ArrayList<>();
        if (date != null && !date.trim().isEmpty()) {
            sql.append(" AND booking_date = ?");
            params.add(date.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (course_name LIKE ? OR coach_name LIKE ? OR room_name LIKE ? OR member_name LIKE ?)");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY booking_date DESC, start_time, room_id, id");
        List<CourseBooking> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                stmt.setString(i + 1, params.get(i));
            }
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
     * 查询同一课程场次（同场地、课程、教练、日期、起止时间）下未取消的学员记录
     * 用于批量添加学员时判断哪些姓名已在该场次中
     */
    public List<CourseBooking> findBySession(int roomId, String courseName, String coachName, String date,
                                             String startTime, String endTime) throws SQLException {
        String sql = "SELECT * FROM course_booking WHERE room_id = ? AND course_name = ? AND coach_name = ? "
                + "AND booking_date = ? AND start_time = ? AND end_time = ? AND status <> '已取消' ORDER BY id";
        List<CourseBooking> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, roomId);
            stmt.setString(2, courseName == null ? "" : courseName);
            stmt.setString(3, coachName == null ? "" : coachName);
            stmt.setString(4, date == null ? "" : date);
            stmt.setString(5, startTime == null ? "" : startTime);
            stmt.setString(6, endTime == null ? "" : endTime);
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
     * 根据ID查询课程
     */
    public CourseBooking findById(int id) throws SQLException {
        String sql = "SELECT * FROM course_booking WHERE id = ?";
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
     * 查找与目标课程冲突的记录：
     * 1) 同一场地同一时段已有其他课程/场次；
     * 2) 同一教练同一时段已在其他场地/课程上课；
     * 同一课程场次（同场地、同课程、同教练、同起止时间）可继续添加学员，不算冲突；
     * 返回冲突说明文案，无冲突返回 null。
     */
    public String findConflict(int roomId, String roomName, String date, String startTime, String endTime,
                               String courseName, String coachName, int excludeId) throws SQLException {
        String sql = "SELECT room_id, room_name, course_name, coach_name, start_time, end_time FROM course_booking "
                + "WHERE booking_date = ? AND status <> '已取消' AND start_time < ? AND end_time > ? "
                + "AND (room_id = ? OR coach_name = ?) AND id <> ? "
                + "AND NOT (room_id = ? AND course_name = ? AND coach_name = ? AND start_time = ? AND end_time = ?) "
                + "ORDER BY id LIMIT 1";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, date);
            stmt.setString(2, endTime);
            stmt.setString(3, startTime);
            stmt.setInt(4, roomId);
            stmt.setString(5, coachName == null ? "" : coachName);
            stmt.setInt(6, excludeId);
            stmt.setInt(7, roomId);
            stmt.setString(8, courseName == null ? "" : courseName);
            stmt.setString(9, coachName == null ? "" : coachName);
            stmt.setString(10, startTime == null ? "" : startTime);
            stmt.setString(11, endTime == null ? "" : endTime);
            rs = stmt.executeQuery();
            if (rs.next()) {
                String exRoom = rs.getString("room_name");
                String exCourse = rs.getString("course_name");
                String exCoach = rs.getString("coach_name");
                String exStart = rs.getString("start_time");
                String exEnd = rs.getString("end_time");
                if (rs.getInt("room_id") == roomId) {
                    return "场地「" + (roomName == null ? "" : roomName) + "」在该时段已有课程「" + exCourse
                            + "」（教练 " + exCoach + "，" + exStart + "-" + exEnd + "），请调整时间或场地";
                }
                return "教练「" + (coachName == null ? "" : coachName) + "」在该时段已有课程「" + exCourse
                        + "」（" + exRoom + "，" + exStart + "-" + exEnd + "），请调整时间或更换教练";
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return null;
    }

    /**
     * 判断同一场地/同一教练、同一日期是否存在时间重叠的其他课程
     */
    public boolean hasConflict(int roomId, String date, String startTime, String endTime,
                               String courseName, String coachName) throws SQLException {
        // 传空场地名时仅返回判空结果，错误文案由调用方使用 findConflict 获取
        String msg = findConflict(roomId, "", date, startTime, endTime, courseName, coachName, 0);
        return msg != null;
    }

    /**
     * 修改同一课程场次（同场地、课程、教练、日期、起止时间）全部学员的课程金额
     * 返回更新条数，0 表示未找到对应记录
     */
    public int updateSessionAmount(int bookingId, double amount) throws SQLException {
        CourseBooking target = findById(bookingId);
        if (target == null) return 0;
        String sql = "UPDATE course_booking SET amount = ? WHERE room_id = ? AND course_name = ? AND coach_name = ? "
                + "AND booking_date = ? AND start_time = ? AND end_time = ? AND status <> '已取消'";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setDouble(1, amount);
            stmt.setInt(2, target.getRoomId());
            stmt.setString(3, target.getCourseName());
            stmt.setString(4, target.getCoachName());
            stmt.setString(5, target.getBookingDate());
            stmt.setString(6, target.getStartTime());
            stmt.setString(7, target.getEndTime());
            return stmt.executeUpdate();
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 新增课程预约
     */
    public boolean insert(CourseBooking booking) throws SQLException {
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            return insertWithConnection(conn, booking);
        } finally {
            DBUtil.closeAll(conn, null, null);
        }
    }

    private boolean insertWithConnection(Connection conn, CourseBooking booking) throws SQLException {
        String sql = "INSERT INTO course_booking (room_id, room_name, course_name, coach_name, booking_date, "
                + "start_time, end_time, member_name, member_id, amount, status, remark) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setInt(1, booking.getRoomId());
            stmt.setString(2, booking.getRoomName());
            stmt.setString(3, booking.getCourseName());
            stmt.setString(4, booking.getCoachName());
            stmt.setString(5, booking.getBookingDate());
            stmt.setString(6, booking.getStartTime());
            stmt.setString(7, booking.getEndTime());
            stmt.setString(8, booking.getMemberName());
            if (booking.getMemberId() > 0) {
                stmt.setInt(9, booking.getMemberId());
            } else {
                stmt.setNull(9, java.sql.Types.INTEGER);
            }
            stmt.setDouble(10, booking.getAmount());
            stmt.setString(11, booking.getStatus());
            stmt.setString(12, booking.getRemark());
            boolean ok = stmt.executeUpdate() > 0;
            if (ok) {
                rs = stmt.getGeneratedKeys();
                if (rs.next()) booking.setId(rs.getInt(1));
            }
            return ok;
        } finally {
            closeQuietly(rs, stmt);
        }
    }

    /**
     * 更新课程状态（已核销/已取消）
     */
    public boolean updateStatus(int id, String status) throws SQLException {
        String sql = "UPDATE course_booking SET status = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, status);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 同时更新课程状态与备注（手动改状态时填写备注）
     */
    public boolean updateStatusAndRemark(int id, String status, String remark) throws SQLException {
        String sql = "UPDATE course_booking SET status = ?, remark = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, status);
            stmt.setString(2, remark);
            stmt.setInt(3, id);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 事务性核销课程（已预约 → 已核销）：保留兼容入口，内部走统一状态流转逻辑
     */
    public CourseCheckoutResult completeBooking(int bookingId) throws SQLException {
        return completeBooking(bookingId, 0, null);
    }

    public CourseCheckoutResult completeBooking(int bookingId, int overrideMemberId) throws SQLException {
        return completeBooking(bookingId, overrideMemberId, null);
    }

    public CourseCheckoutResult completeBooking(int bookingId, int overrideMemberId, String remark) throws SQLException {
        return changeBookingStatus(bookingId, "已核销", overrideMemberId, false, remark);
    }

    /**
     * 新增课程预约并同步私教课包次数：
     * 关联会员为私教课包时立即扣减 1 次剩余次数（与插入预约同一事务）；次数不足则预约失败。
     */
    public CourseCheckoutResult addBookingWithDeduction(CourseBooking booking) throws SQLException {
        CourseCheckoutResult result = new CourseCheckoutResult();
        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            int memberId = booking.getMemberId();
            if (memberId > 0) {
                Member member = loadMemberForUpdate(conn, memberId);
                if (member == null) {
                    conn.rollback();
                    result.setError("所选会员不存在，请重新选择");
                    return result;
                }
                int after = adjustPrivateTimes(conn, member, -1);
                if (after == ADJUST_INSUFFICIENT) {
                    conn.rollback();
                    result.setError("会员「" + safeTrim(member.getName()) + "」的私教课包剩余次数为 0，无法预约，请先续费或充值次数");
                    return result;
                }
                if (after != ADJUST_NOT_PRIVATE) {
                    result.setDeducted(true);
                    result.setMemberName(member.getName());
                    result.setRemainingTimes(after);
                }
            }
            if (!insertWithConnection(conn, booking)) {
                conn.rollback();
                result.setError("预约保存失败，请稍后重试");
                return result;
            }
            conn.commit();
            result.setSuccess(true);
            return result;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            resetAutoCommit(conn);
            DBUtil.closeAll(conn, null, null);
        }
    }

    /**
     * 统一状态流转（事务）：
     * 1) 预约创建时已对私教课包扣次，核销不再扣次；
     * 2) 状态改为「已取消」时返还 1 次（已核销改为已取消同样返还）；
     * 3) 「已取消」恢复为其他状态（已预约/已核销）时重新扣减 1 次，次数不足不允许恢复；
     * 4) 其他状态之间切换（已预约 ↔ 已核销）不扣不返；
     * 5) remark 非 null 时同步写入备注。
     */
    public CourseCheckoutResult changeBookingStatus(int bookingId, String newStatus, int overrideMemberId,
                                                    boolean manual, String remark) throws SQLException {
        CourseCheckoutResult result = new CourseCheckoutResult();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            stmt = conn.prepareStatement("SELECT * FROM course_booking WHERE id = ? FOR UPDATE");
            stmt.setInt(1, bookingId);
            rs = stmt.executeQuery();
            CourseBooking booking = rs.next() ? mapRow(rs) : null;
            rs.close();
            stmt.close();
            stmt = null;
            if (booking == null) {
                conn.rollback();
                result.setError("课程记录不存在，请刷新后重试");
                return result;
            }
            String current = safeTrim(booking.getStatus());
            String target = safeTrim(newStatus);
            // 状态未变化：只同步备注（已核销重复点击等幂等场景直接成功）
            if (target.equals(current)) {
                if (remark != null) {
                    stmt = conn.prepareStatement("UPDATE course_booking SET remark = ? WHERE id = ?");
                    stmt.setString(1, remark);
                    stmt.setInt(2, bookingId);
                    stmt.executeUpdate();
                    stmt.close();
                    stmt = null;
                }
                conn.commit();
                result.setSuccess(true);
                return result;
            }
            if ("已取消".equals(current) && "已核销".equals(target) && !manual) {
                conn.rollback();
                result.setError("该课程已取消，不能核销");
                return result;
            }

            // 确定关联会员（用于私教课包扣次/返还）
            String memberName = safeTrim(booking.getMemberName());
            int memberId = booking.getMemberId();
            Member member = null;
            if (memberId > 0) {
                member = loadMemberForUpdate(conn, memberId);
            } else if (overrideMemberId > 0) {
                Member picked = loadMemberForUpdate(conn, overrideMemberId);
                if (picked == null || !safeTrim(picked.getName()).equals(memberName)) {
                    conn.rollback();
                    result.setError("所选会员与排课登记的会员不一致，请重新选择");
                    return result;
                }
                member = picked;
                memberId = picked.getId();
            } else if (!memberName.isEmpty()) {
                List<Member> sameName = findMembersByNameForUpdate(conn, memberName);
                if (sameName.size() == 1) {
                    member = sameName.get(0);
                    memberId = member.getId();
                } else if (sameName.size() > 1) {
                    boolean anyPrivate = false;
                    for (Member c : sameName) {
                        if ("私教课包".equals(safeTrim(c.getCardType()))) {
                            anyPrivate = true;
                            break;
                        }
                    }
                    if (anyPrivate && "已核销".equals(target)) {
                        conn.rollback();
                        result.setError("存在 " + sameName.size() + " 位同名会员「" + memberName
                                + "」，请选择本次核销的会员");
                        result.setCandidates(sameName);
                        return result;
                    }
                }
            }

            if (member != null) {
                boolean wasCancelled = "已取消".equals(current);
                boolean toCancelled = "已取消".equals(target);
                if (!wasCancelled && toCancelled) {
                    // 改为已取消：私教课包返还 1 次
                    int after = adjustPrivateTimes(conn, member, 1);
                    if (after != ADJUST_NOT_PRIVATE && after != ADJUST_INSUFFICIENT) {
                        result.setRefunded(true);
                        result.setMemberName(member.getName());
                        result.setRemainingTimes(after);
                    }
                } else if (wasCancelled && !toCancelled) {
                    // 从已取消恢复：私教课包重新扣减 1 次
                    int after = adjustPrivateTimes(conn, member, -1);
                    if (after == ADJUST_INSUFFICIENT) {
                        conn.rollback();
                        result.setError("会员「" + safeTrim(member.getName())
                                + "」的私教课包剩余次数不足，无法恢复该预约，请先续费或充值次数");
                        return result;
                    }
                    if (after != ADJUST_NOT_PRIVATE) {
                        result.setDeducted(true);
                        result.setMemberName(member.getName());
                        result.setRemainingTimes(after);
                    }
                }
            }

            // 回填会员ID（历史记录按姓名/手动选择解析到会员时）
            if (memberId > 0 && booking.getMemberId() != memberId) {
                stmt = conn.prepareStatement("UPDATE course_booking SET member_id = ? WHERE id = ?");
                stmt.setInt(1, memberId);
                stmt.setInt(2, bookingId);
                stmt.executeUpdate();
                stmt.close();
                stmt = null;
            }
            if (remark != null) {
                stmt = conn.prepareStatement("UPDATE course_booking SET status = ?, remark = ? WHERE id = ?");
                stmt.setString(1, target);
                stmt.setString(2, remark);
                stmt.setInt(3, bookingId);
            } else {
                stmt = conn.prepareStatement("UPDATE course_booking SET status = ? WHERE id = ?");
                stmt.setString(1, target);
                stmt.setInt(2, bookingId);
            }
            int updated = stmt.executeUpdate();
            stmt.close();
            stmt = null;
            if (updated == 0) {
                conn.rollback();
                result.setError("更新课程状态失败，请刷新后重试");
                return result;
            }
            conn.commit();
            result.setSuccess(true);
            return result;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            resetAutoCommit(conn);
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 自动核销：已过课程结束时间仍为「已预约」的记录改为「已核销」，返回更新条数
     */
    public int autoCompleteExpiredBookings() throws SQLException {
        String sql = "UPDATE course_booking SET status = '已核销' WHERE status = '已预约' "
                + "AND booking_date REGEXP '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' "
                + "AND end_time REGEXP '^[0-9]{1,2}:[0-9]{2}' "
                + "AND CONCAT(booking_date, ' ', SUBSTRING(end_time, 1, 5)) <= DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i')";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            return stmt.executeUpdate();
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    private static final int ADJUST_NOT_PRIVATE = -1000000;
    private static final int ADJUST_INSUFFICIENT = -1000001;

    /**
     * 调整私教课包剩余次数（delta：-1 扣减，+1 返还）。
     * 优先同步生效中的私教课包会员卡，再同步会员主表剩余次数；非私教课包返回 ADJUST_NOT_PRIVATE。
     */
    private int adjustPrivateTimes(Connection conn, Member member, int delta) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        int cardId = 0;
        int cardRemaining = 0;
        try {
            ps = conn.prepareStatement("SELECT id, remaining_times FROM member_card "
                    + "WHERE member_id = ? AND card_type = '私教课包' AND status = '生效' ORDER BY id DESC LIMIT 1 FOR UPDATE");
            ps.setInt(1, member.getId());
            rs = ps.executeQuery();
            if (rs.next()) {
                cardId = rs.getInt("id");
                cardRemaining = rs.getInt("remaining_times");
            }
        } finally {
            closeQuietly(rs, ps);
        }
        boolean memberPrivate = "私教课包".equals(safeTrim(member.getCardType()));
        if (cardId <= 0 && !memberPrivate) return ADJUST_NOT_PRIVATE;
        int current = cardId > 0 ? cardRemaining : member.getRemainingTimes();
        int next = current + delta;
        if (next < 0) return ADJUST_INSUFFICIENT;
        PreparedStatement up = null;
        try {
            if (cardId > 0) {
                up = conn.prepareStatement("UPDATE member_card SET remaining_times = ? WHERE id = ?");
                up.setInt(1, next);
                up.setInt(2, cardId);
                up.executeUpdate();
                up.close();
                up = null;
            }
            up = conn.prepareStatement("UPDATE member SET remaining_times = ? WHERE id = ?");
            up.setInt(1, next);
            up.setInt(2, member.getId());
            up.executeUpdate();
        } finally {
            if (up != null) {
                try { up.close(); } catch (SQLException ignore) {}
            }
        }
        member.setRemainingTimes(next);
        return next;
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignore) {}
        }
    }

    private static void resetAutoCommit(Connection conn) {
        if (conn != null) {
            try { conn.setAutoCommit(true); } catch (SQLException ignore) {}
        }
    }

    private Member loadMemberForUpdate(Connection conn, int memberId) throws SQLException {
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement("SELECT id, member_no, name, phone, card_type, expire_date, remaining_times "
                    + "FROM member WHERE id = ? FOR UPDATE");
            ps.setInt(1, memberId);
            rs = ps.executeQuery();
            return rs.next() ? mapMember(rs) : null;
        } finally {
            closeQuietly(rs, ps);
        }
    }

    private List<Member> findMembersByNameForUpdate(Connection conn, String name) throws SQLException {
        List<Member> list = new ArrayList<>();
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = conn.prepareStatement("SELECT id, member_no, name, phone, card_type, expire_date, remaining_times "
                    + "FROM member WHERE name = ? ORDER BY id FOR UPDATE");
            ps.setString(1, name);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapMember(rs));
        } finally {
            closeQuietly(rs, ps);
        }
        return list;
    }

    private Member mapMember(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setId(rs.getInt("id"));
        m.setMemberNo(rs.getString("member_no"));
        m.setName(rs.getString("name"));
        m.setPhone(rs.getString("phone"));
        m.setCardType(rs.getString("card_type"));
        m.setExpireDate(rs.getString("expire_date"));
        m.setRemainingTimes(rs.getInt("remaining_times"));
        return m;
    }

    private static void closeQuietly(ResultSet rs, PreparedStatement ps) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignore) {
            }
        }
        if (ps != null) {
            try {
                ps.close();
            } catch (SQLException ignore) {
            }
        }
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * 删除课程预约
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM course_booking WHERE id = ?";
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
     * 统计今日待核销课程数
     */
    public int countPendingToday() throws SQLException {
        String sql = "SELECT COUNT(*) FROM course_booking WHERE booking_date = DATE_FORMAT(CURDATE(), '%Y-%m-%d') AND status = '已预约'";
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
     * 统计某场地关联的课程排期记录数（删除场地前校验用）
     */
    public int countByRoom(int roomId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM course_booking WHERE room_id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, roomId);
            rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return 0;
    }

    private CourseBooking mapRow(ResultSet rs) throws SQLException {
        CourseBooking b = new CourseBooking();
        b.setId(rs.getInt("id"));
        b.setRoomId(rs.getInt("room_id"));
        b.setRoomName(rs.getString("room_name"));
        b.setCourseName(rs.getString("course_name"));
        b.setCoachName(rs.getString("coach_name"));
        b.setBookingDate(rs.getString("booking_date"));
        b.setStartTime(rs.getString("start_time"));
        b.setEndTime(rs.getString("end_time"));
        b.setMemberName(rs.getString("member_name"));
        int mid = rs.getInt("member_id");
        b.setMemberId(rs.wasNull() ? 0 : mid);
        b.setAmount(rs.getDouble("amount"));
        b.setStatus(rs.getString("status"));
        b.setRemark(rs.getString("remark"));
        b.setCreateTime(rs.getString("create_time"));
        return b;
    }
}
