package com.gym.dao;

import com.gym.model.Product;
import com.gym.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 商品数据访问类 - 对应 product 表
 */
public class ProductDAO {

    /**
     * 查询所有上架商品（高频商品优先）
     */
    public List<Product> findAll() throws SQLException {
        String sql = "SELECT * FROM product WHERE status = 1 ORDER BY hot DESC, id";
        return queryList(sql, null);
    }

    /**
     * 查询所有商品（包含下架，用于管理页面）
     */
    public List<Product> findAllWithOff() throws SQLException {
        String sql = "SELECT * FROM product ORDER BY hot DESC, id";
        return queryList(sql, null);
    }

    /**
     * 根据分类查询上架商品
     */
    public List<Product> findByCategory(String category) throws SQLException {
        String sql = "SELECT * FROM product WHERE category = ? AND status = 1 ORDER BY id";
        return queryList(sql, category);
    }

    /**
     * 根据ID查询商品
     */
    public Product findById(int id) throws SQLException {
        String sql = "SELECT * FROM product WHERE id = ?";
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
     * 新增商品
     */
    public boolean insert(Product item) throws SQLException {
        String sql = "INSERT INTO product (name, price, unit, category, hot, status) VALUES (?, ?, ?, ?, ?, 1)";
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, item.getName());
            stmt.setDouble(2, item.getPrice());
            stmt.setString(3, item.getUnit());
            stmt.setString(4, item.getCategory());
            stmt.setInt(5, item.getHot());
            boolean ok = stmt.executeUpdate() > 0;
            if (ok) {
                rs = stmt.getGeneratedKeys();
                if (rs.next()) item.setId(rs.getInt(1));
            }
            return ok;
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
    }

    /**
     * 更新商品
     */
    public boolean update(Product item) throws SQLException {
        String sql = "UPDATE product SET name = ?, price = ?, unit = ?, category = ?, hot = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, item.getName());
            stmt.setDouble(2, item.getPrice());
            stmt.setString(3, item.getUnit());
            stmt.setString(4, item.getCategory());
            stmt.setInt(5, item.getHot());
            stmt.setInt(6, item.getId());
            return stmt.executeUpdate() > 0;
        } finally {
            DBUtil.closeAll(conn, stmt, null);
        }
    }

    /**
     * 切换商品上下架状态
     */
    public boolean updateStatus(int id, int status) throws SQLException {
        String sql = "UPDATE product SET status = ? WHERE id = ?";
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
     * 删除商品
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM product WHERE id = ?";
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

    private List<Product> queryList(String sql, String param) throws SQLException {
        List<Product> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            stmt = conn.prepareStatement(sql);
            if (param != null) stmt.setString(1, param);
            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }
        return list;
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setPrice(rs.getDouble("price"));
        p.setUnit(rs.getString("unit"));
        p.setCategory(rs.getString("category"));
        p.setHot(rs.getInt("hot"));
        p.setStatus(rs.getInt("status"));
        return p;
    }
}
