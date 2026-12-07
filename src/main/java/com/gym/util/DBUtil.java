package com.gym.util;

import org.apache.commons.dbcp2.BasicDataSource;

import java.io.InputStream;
import java.sql.*;
import java.util.Properties;

/**
 * 数据库连接工具类
 * 使用DBCP连接池管理MySQL数据库连接
 * 读取db.properties配置文件初始化连接池
 */
public class DBUtil {

    private static BasicDataSource dataSource;
    private static Properties props = new Properties();

    static {
        try {
            // 加载配置文件
            InputStream is = DBUtil.class.getClassLoader().getResourceAsStream("db.properties");
            if (is == null) {
                throw new RuntimeException("db.properties 配置文件未找到！");
            }
            props.load(is);
            is.close();

            // 初始化DBCP连接池
            dataSource = new BasicDataSource();
            dataSource.setDriverClassName(props.getProperty("jdbc.driver"));
            dataSource.setUrl(props.getProperty("jdbc.url"));
            dataSource.setUsername(props.getProperty("jdbc.username"));
            dataSource.setPassword(props.getProperty("jdbc.password"));

            // 连接池配置
            dataSource.setInitialSize(Integer.parseInt(props.getProperty("jdbc.initialSize", "5")));
            dataSource.setMaxTotal(Integer.parseInt(props.getProperty("jdbc.maxTotal", "20")));
            dataSource.setMaxIdle(Integer.parseInt(props.getProperty("jdbc.maxIdle", "10")));
            dataSource.setMinIdle(Integer.parseInt(props.getProperty("jdbc.minIdle", "5")));
            dataSource.setMaxWaitMillis(Long.parseLong(props.getProperty("jdbc.maxWaitMillis", "3000")));

            System.out.println("【健身房管理系统】数据库连接池初始化成功！");
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("数据库连接池初始化失败！", e);
        }
    }

    /**
     * 获取数据库连接
     */
    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * 关闭数据库连接（归还到连接池）
     */
    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 关闭ResultSet
     */
    public static void closeResultSet(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 关闭Statement
     */
    public static void closeStatement(Statement stmt) {
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 关闭所有数据库资源
     */
    public static void closeAll(Connection conn, Statement stmt, ResultSet rs) {
        closeResultSet(rs);
        closeStatement(stmt);
        closeConnection(conn);
    }

    /**
     * 测试数据库连接是否正常
     */
    public static boolean testConnection() {
        Connection conn = null;
        try {
            conn = getConnection();
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            closeConnection(conn);
        }
    }
}
