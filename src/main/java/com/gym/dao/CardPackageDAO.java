package com.gym.dao;

import com.gym.model.CardPackage;
import com.gym.model.CardPackageItem;
import com.gym.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 会员卡套餐数据访问类 - 对应 card_package / card_package_item 表
 */
public class CardPackageDAO {

    /**
     * 查询所有上架套餐
     */
    public List<CardPackage> findAll() throws SQLException {
        String sql = "SELECT * FROM card_package WHERE status = 1 ORDER BY id";
        return queryList(sql);
    }

    /**
     * 查询所有套餐（包含下架，用于管理页面）
     */
    public List<CardPackage> findAllWithOff() throws SQLException {
        String sql = "SELECT * FROM card_package ORDER BY id";
        return queryList(sql);
    }

    /**
     * 根据ID查询套餐
     */
    public CardPackage findById(int id) throws SQLException {
        String sql = "SELECT * FROM card_package WHERE id = ?";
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
     * 按卡类型查找上架套餐（新增会员自动生成办卡流水用）：
     * 优先取次数完全匹配的套餐（如次卡 10 次 → 10次卡），否则取该卡类型第一个上架套餐
     */
    public CardPackage findForCard(String cardType, int times) throws SQLException {
        String sql = "SELECT * FROM card_package WHERE card_type = ? AND status = 1 ORDER BY id";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, cardType);
            rs = stmt.executeQuery();
            CardPackage first = null;
            while (rs.next()) {
                CardPackage p = mapRow(rs);
                if (first == null) first = p;
                if (p.getTimes() == times) return p;
            }
            return first;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 查询套餐明细
     */
    public List<CardPackageItem> findItemsByPackageId(int packageId) throws SQLException {
        String sql = "SELECT * FROM card_package_item WHERE package_id = ? ORDER BY id";
        List<CardPackageItem> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, packageId);
            rs = stmt.executeQuery();
            while (rs.next()) {
                CardPackageItem item = new CardPackageItem();
                item.setId(rs.getInt("id"));
                item.setPackageId(rs.getInt("package_id"));
                item.setItemName(rs.getString("item_name"));
                int pid = rs.getInt("product_id");
                item.setProductId(rs.wasNull() ? null : pid);
                item.setQty(rs.getInt("qty"));
                list.add(item);
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 新增套餐
     */
    public boolean insert(CardPackage mp) throws SQLException {
        String sql = "INSERT INTO card_package (name, card_type, price, valid_days, times, suitable_crowd, description, status) VALUES (?, ?, ?, ?, ?, ?, ?, 1)";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, mp.getName());
            stmt.setString(2, mp.getCardType());
            stmt.setDouble(3, mp.getPrice());
            stmt.setInt(4, mp.getValidDays());
            stmt.setInt(5, mp.getTimes());
            stmt.setString(6, mp.getSuitableCrowd());
            stmt.setString(7, mp.getDescription());
            boolean ok = stmt.executeUpdate() > 0;
            if (ok) {
                rs = stmt.getGeneratedKeys();
                if (rs.next()) mp.setId(rs.getInt(1));
            }
            return ok;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 更新套餐
     */
    public boolean update(CardPackage mp) throws SQLException {
        String sql = "UPDATE card_package SET name = ?, card_type = ?, price = ?, valid_days = ?, times = ?, suitable_crowd = ?, description = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, mp.getName());
            stmt.setString(2, mp.getCardType());
            stmt.setDouble(3, mp.getPrice());
            stmt.setInt(4, mp.getValidDays());
            stmt.setInt(5, mp.getTimes());
            stmt.setString(6, mp.getSuitableCrowd());
            stmt.setString(7, mp.getDescription());
            stmt.setInt(8, mp.getId());
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 切换套餐上下架状态
     */
    public boolean updateStatus(int id, int status) throws SQLException {
        String sql = "UPDATE card_package SET status = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, status == 1 ? 1 : 0);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 删除套餐
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM card_package WHERE id = ?";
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
     * 新增套餐明细
     */
    public boolean insertItem(CardPackageItem item) throws SQLException {
        String sql = "INSERT INTO card_package_item (package_id, item_name, product_id, qty) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, item.getPackageId());
            stmt.setString(2, item.getItemName());
            if (item.getProductId() != null) stmt.setInt(3, item.getProductId());
            else stmt.setNull(3, java.sql.Types.INTEGER);
            stmt.setInt(4, item.getQty());
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 清空套餐的所有明细
     */
    public boolean deleteItemsByPackageId(int packageId) throws SQLException {
        String sql = "DELETE FROM card_package_item WHERE package_id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setInt(1, packageId);
            stmt.executeUpdate();
            return true;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    private List<CardPackage> queryList(String sql) throws SQLException {
        List<CardPackage> list = new ArrayList<>();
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

    private CardPackage mapRow(ResultSet rs) throws SQLException {
        CardPackage p = new CardPackage();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setCardType(rs.getString("card_type"));
        p.setPrice(rs.getDouble("price"));
        p.setValidDays(rs.getInt("valid_days"));
        p.setTimes(rs.getInt("times"));
        p.setSuitableCrowd(rs.getString("suitable_crowd"));
        p.setDescription(rs.getString("description"));
        p.setStatus(rs.getInt("status"));
        return p;
    }
}
