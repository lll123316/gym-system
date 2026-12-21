package com.gym.dao;

import com.gym.model.ItemSalesStat;
import com.gym.model.RevenueStat;
import com.gym.model.SaleOrder;
import com.gym.model.SaleOrderItem;
import com.gym.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * 销售订单数据访问类 - 对应 sale_order / sale_order_item 表
 * 下单使用事务保证订单与明细一致
 */
public class SaleOrderDAO {

    /**
     * 创建订单及明细（事务）
     */
    public boolean create(SaleOrder order, List<SaleOrderItem> items) throws SQLException {
        String orderSql = "INSERT INTO sale_order (order_no, order_type, member_id, member_name, total_amount, "
                + "pay_method, status, operator, remark, staff_name, staff_position) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String itemSql = "INSERT INTO sale_order_item (order_id, item_type, item_id, item_name, price, qty, subtotal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement orderStmt = null;
        PreparedStatement itemStmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            orderStmt = conn.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS);
            orderStmt.setString(1, order.getOrderNo());
            orderStmt.setString(2, order.getOrderType());
            if (order.getMemberId() != null) orderStmt.setInt(3, order.getMemberId());
            else orderStmt.setNull(3, Types.INTEGER);
            orderStmt.setString(4, order.getMemberName());
            orderStmt.setDouble(5, order.getTotalAmount());
            orderStmt.setString(6, order.getPayMethod());
            orderStmt.setString(7, order.getStatus());
            orderStmt.setString(8, order.getOperator());
            orderStmt.setString(9, order.getRemark());
            orderStmt.setString(10, order.getStaffName() == null ? "" : order.getStaffName());
            orderStmt.setString(11, order.getStaffPosition() == null ? "" : order.getStaffPosition());
            if (orderStmt.executeUpdate() <= 0) {
                conn.rollback();
                return false;
            }
            rs = orderStmt.getGeneratedKeys();
            if (rs.next()) order.setId(rs.getInt(1));

            itemStmt = conn.prepareStatement(itemSql);
            for (SaleOrderItem item : items) {
                itemStmt.setInt(1, order.getId());
                itemStmt.setString(2, item.getItemType());
                if (item.getItemId() != null) itemStmt.setInt(3, item.getItemId());
                else itemStmt.setNull(3, Types.INTEGER);
                itemStmt.setString(4, item.getItemName());
                itemStmt.setDouble(5, item.getPrice());
                itemStmt.setInt(6, item.getQty());
                itemStmt.setDouble(7, item.getSubtotal());
                itemStmt.addBatch();
            }
            itemStmt.executeBatch();
            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignore) { }
            }
            throw e;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignore) { }
            }
            DBUtil.closeAll(null, itemStmt, null);
            DBUtil.closeAll(conn, orderStmt, rs);
        }
    }

    /**
     * 查询某会员的订单流水（会员卡记录用）
     */
    public List<SaleOrder> findByMemberId(int memberId, int limit) throws SQLException {
        String sql = "SELECT o.*, (SELECT GROUP_CONCAT(CONCAT(i.item_name, '×', i.qty) SEPARATOR '、') "
                + "FROM sale_order_item i WHERE i.order_id = o.id) AS item_summary "
                + "FROM sale_order o WHERE o.member_id = ? ORDER BY o.create_time DESC, o.id DESC LIMIT ?";
        List<SaleOrder> list = new ArrayList<>();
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
                list.add(mapOrder(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 查询最近订单（营收页面默认列表）
     */
    public List<SaleOrder> findRecent(int limit) throws SQLException {
        String sql = "SELECT o.*, (SELECT GROUP_CONCAT(CONCAT(i.item_name, '×', i.qty) SEPARATOR '、') "
                + "FROM sale_order_item i WHERE i.order_id = o.id) AS item_summary "
                + "FROM sale_order o ORDER BY o.create_time DESC, o.id DESC LIMIT ?";
        List<SaleOrder> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, limit);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapOrder(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 按订单号/会员/类型/支付方式搜索订单
     */
    public List<SaleOrder> search(String keyword, int limit) throws SQLException {
        String sql = "SELECT o.*, (SELECT GROUP_CONCAT(CONCAT(i.item_name, '×', i.qty) SEPARATOR '、') "
                + "FROM sale_order_item i WHERE i.order_id = o.id) AS item_summary "
                + "FROM sale_order o WHERE o.order_no LIKE ? OR o.member_name LIKE ? OR o.order_type LIKE ? "
                + "OR o.pay_method LIKE ? OR o.operator LIKE ? OR o.staff_name LIKE ? OR o.staff_position LIKE ? "
                + "ORDER BY o.create_time DESC, o.id DESC LIMIT ?";
        List<SaleOrder> list = new ArrayList<>();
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
            stmt.setString(4, like);
            stmt.setString(5, like);
            stmt.setString(6, like);
            stmt.setString(7, like);
            stmt.setInt(8, limit);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapOrder(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 查询订单明细
     */
    public List<SaleOrderItem> findItemsByOrderId(int orderId) throws SQLException {
        String sql = "SELECT * FROM sale_order_item WHERE order_id = ? ORDER BY id";
        List<SaleOrderItem> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, orderId);
            rs = stmt.executeQuery();
            while (rs.next()) {
                SaleOrderItem item = new SaleOrderItem();
                item.setId(rs.getInt("id"));
                item.setOrderId(rs.getInt("order_id"));
                item.setItemType(rs.getString("item_type"));
                int itemId = rs.getInt("item_id");
                item.setItemId(rs.wasNull() ? null : itemId);
                item.setItemName(rs.getString("item_name"));
                item.setPrice(rs.getDouble("price"));
                item.setQty(rs.getInt("qty"));
                item.setSubtotal(rs.getDouble("subtotal"));
                list.add(item);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 根据ID查询订单
     */
    public SaleOrder findById(int orderId) throws SQLException {
        String sql = "SELECT o.*, (SELECT GROUP_CONCAT(CONCAT(i.item_name, '×', i.qty) SEPARATOR '、') "
                + "FROM sale_order_item i WHERE i.order_id = o.id) AS item_summary "
                + "FROM sale_order o WHERE o.id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, orderId);
            rs = stmt.executeQuery();
            if (rs.next()) {
                return mapOrder(rs);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return null;
    }

    /**
     * 退款 / 撤销订单：将状态改为「已退款」，仅允许对「已支付」订单操作
     */
    public boolean refund(int orderId) throws SQLException {
        String sql = "UPDATE sale_order SET status = '已退款' WHERE id = ? AND status = '已支付'";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, orderId);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 设置办卡订单关联的教练 / 会籍（staffName 为空时清除关联）
     */
    public boolean updateStaff(int orderId, String staffName, String staffPosition) throws SQLException {
        String sql = "UPDATE sale_order SET staff_name = ?, staff_position = ? WHERE id = ? AND order_type = '办卡'";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, staffName == null ? "" : staffName);
            stmt.setString(2, staffPosition == null ? "" : staffPosition);
            stmt.setInt(3, orderId);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 统计今日营业额
     */
    public double sumTodayRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) FROM sale_order WHERE DATE(create_time) = CURDATE() AND status = '已支付'";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return 0;
    }

    /**
     * 统计时间区间内已支付订单的数量与金额（startDate 含，endDate 不含）
     */
    public RevenueStat sumPaidOrders(String startDate, String endDate) throws SQLException {
        String sql = "SELECT COUNT(*) AS order_count, COALESCE(SUM(total_amount), 0) AS total_amount "
                + "FROM sale_order WHERE status = '已支付' AND create_time >= ? AND create_time < ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, startDate);
            stmt.setString(2, endDate);
            rs = stmt.executeQuery();
            if (rs.next()) {
                return new RevenueStat(null, rs.getInt("order_count"), rs.getDouble("total_amount"));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return new RevenueStat(null, 0, 0);
    }

    /**
     * 按订单类型统计时间区间内已支付订单（startDate 含，endDate 不含）
     */
    public List<RevenueStat> sumPaidByType(String startDate, String endDate) throws SQLException {
        String sql = "SELECT order_type AS stat_label, COUNT(*) AS order_count, "
                + "COALESCE(SUM(total_amount), 0) AS total_amount "
                + "FROM sale_order WHERE status = '已支付' AND create_time >= ? AND create_time < ? "
                + "GROUP BY order_type ORDER BY total_amount DESC, stat_label";
        return queryStats(sql, startDate, endDate);
    }

    /**
     * 按支付方式统计时间区间内已支付订单（startDate 含，endDate 不含）
     */
    public List<RevenueStat> sumPaidByPayMethod(String startDate, String endDate) throws SQLException {
        String sql = "SELECT pay_method AS stat_label, COUNT(*) AS order_count, "
                + "COALESCE(SUM(total_amount), 0) AS total_amount "
                + "FROM sale_order WHERE status = '已支付' AND create_time >= ? AND create_time < ? "
                + "GROUP BY pay_method ORDER BY total_amount DESC, stat_label";
        return queryStats(sql, startDate, endDate);
    }

    /**
     * 按天统计时间区间内已支付订单（startDate 含，endDate 不含）
     */
    public List<RevenueStat> sumPaidByDay(String startDate, String endDate) throws SQLException {
        String sql = "SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS stat_label, COUNT(*) AS order_count, "
                + "COALESCE(SUM(total_amount), 0) AS total_amount "
                + "FROM sale_order WHERE status = '已支付' AND create_time >= ? AND create_time < ? "
                + "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY stat_label";
        return queryStats(sql, startDate, endDate);
    }

    /**
     * 查询全部已售单品（按明细类型 + 名称分组），用于营收页「商品 / 套餐销售统计」的下拉筛选
     */
    public List<ItemSalesStat> findSoldItems() throws SQLException {
        String sql = "SELECT i.item_type, i.item_name, COALESCE(SUM(i.qty), 0) AS qty, "
                + "COALESCE(SUM(i.subtotal), 0) AS total_amount "
                + "FROM sale_order_item i INNER JOIN sale_order o ON o.id = i.order_id "
                + "WHERE o.status = '已支付' "
                + "GROUP BY i.item_type, i.item_name ORDER BY i.item_type, i.item_name";
        List<ItemSalesStat> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            rs = stmt.executeQuery();
            while (rs.next()) {
                ItemSalesStat stat = new ItemSalesStat();
                stat.setItemType(rs.getString("item_type"));
                stat.setItemName(rs.getString("item_name"));
                stat.setQty(rs.getInt("qty"));
                stat.setTotalAmount(rs.getDouble("total_amount"));
                list.add(stat);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 按单品统计指定日期（date=yyyy-MM-dd）与月份（month=yyyy-MM）的销量、销售额
     * rangeStart 含、rangeEnd 不含，需覆盖 date 与 month 两个区间；itemType/itemName 为空时统计全部单品
     */
    public List<ItemSalesStat> sumItemSales(String date, String month, String rangeStart, String rangeEnd,
            String itemType, String itemName) throws SQLException {
        boolean filterItem = !itemType.isEmpty() && !itemName.isEmpty();
        StringBuilder sql = new StringBuilder(
                "SELECT i.item_type, i.item_name, "
                + "COALESCE(SUM(CASE WHEN DATE(o.create_time) = ? THEN i.qty ELSE 0 END), 0) AS day_qty, "
                + "COALESCE(SUM(CASE WHEN DATE(o.create_time) = ? THEN i.subtotal ELSE 0 END), 0) AS day_amount, "
                + "COALESCE(SUM(CASE WHEN DATE_FORMAT(o.create_time, '%Y-%m') = ? THEN i.qty ELSE 0 END), 0) AS month_qty, "
                + "COALESCE(SUM(CASE WHEN DATE_FORMAT(o.create_time, '%Y-%m') = ? THEN i.subtotal ELSE 0 END), 0) AS month_amount "
                + "FROM sale_order_item i INNER JOIN sale_order o ON o.id = i.order_id "
                + "WHERE o.status = '已支付' AND o.create_time >= ? AND o.create_time < ?");
        if (filterItem) {
            sql.append(" AND i.item_type = ? AND i.item_name = ?");
        }
        sql.append(" GROUP BY i.item_type, i.item_name ORDER BY month_amount DESC, day_amount DESC, i.item_name");
        List<ItemSalesStat> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql.toString());
            stmt.setString(1, date);
            stmt.setString(2, date);
            stmt.setString(3, month);
            stmt.setString(4, month);
            stmt.setString(5, rangeStart);
            stmt.setString(6, rangeEnd);
            if (filterItem) {
                stmt.setString(7, itemType);
                stmt.setString(8, itemName);
            }
            rs = stmt.executeQuery();
            while (rs.next()) {
                ItemSalesStat stat = new ItemSalesStat();
                stat.setItemType(rs.getString("item_type"));
                stat.setItemName(rs.getString("item_name"));
                stat.setDayQty(rs.getInt("day_qty"));
                stat.setDayAmount(rs.getDouble("day_amount"));
                stat.setMonthQty(rs.getInt("month_qty"));
                stat.setMonthAmount(rs.getDouble("month_amount"));
                list.add(stat);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 按天统计某单品在时间区间内的销量与销售额（startDate 含，endDate 不含）
     */
    public List<ItemSalesStat> sumItemSalesByDay(String startDate, String endDate,
            String itemType, String itemName) throws SQLException {
        String sql = "SELECT DATE_FORMAT(o.create_time, '%Y-%m-%d') AS stat_label, "
                + "COALESCE(SUM(i.qty), 0) AS qty, COALESCE(SUM(i.subtotal), 0) AS total_amount "
                + "FROM sale_order_item i INNER JOIN sale_order o ON o.id = i.order_id "
                + "WHERE o.status = '已支付' AND o.create_time >= ? AND o.create_time < ? "
                + "AND i.item_type = ? AND i.item_name = ? "
                + "GROUP BY DATE_FORMAT(o.create_time, '%Y-%m-%d') ORDER BY stat_label";
        List<ItemSalesStat> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, startDate);
            stmt.setString(2, endDate);
            stmt.setString(3, itemType);
            stmt.setString(4, itemName);
            rs = stmt.executeQuery();
            while (rs.next()) {
                ItemSalesStat stat = new ItemSalesStat();
                stat.setItemType(itemType);
                stat.setItemName(itemName);
                stat.setLabel(rs.getString("stat_label"));
                stat.setQty(rs.getInt("qty"));
                stat.setTotalAmount(rs.getDouble("total_amount"));
                list.add(stat);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    private List<RevenueStat> queryStats(String sql, String startDate, String endDate) throws SQLException {
        List<RevenueStat> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, startDate);
            stmt.setString(2, endDate);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new RevenueStat(rs.getString("stat_label"), rs.getInt("order_count"),
                        rs.getDouble("total_amount")));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    private SaleOrder mapOrder(ResultSet rs) throws SQLException {
        SaleOrder o = new SaleOrder();
        o.setId(rs.getInt("id"));
        o.setOrderNo(rs.getString("order_no"));
        o.setOrderType(rs.getString("order_type"));
        int memberId = rs.getInt("member_id");
        o.setMemberId(rs.wasNull() ? null : memberId);
        o.setMemberName(rs.getString("member_name"));
        o.setTotalAmount(rs.getDouble("total_amount"));
        o.setPayMethod(rs.getString("pay_method"));
        o.setStatus(rs.getString("status"));
        o.setOperator(rs.getString("operator"));
        o.setStaffName(rs.getString("staff_name"));
        o.setStaffPosition(rs.getString("staff_position"));
        o.setRemark(rs.getString("remark"));
        o.setCreateTime(rs.getString("create_time"));
        o.setItemSummary(rs.getString("item_summary"));
        return o;
    }
}
