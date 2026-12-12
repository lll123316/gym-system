package com.gym.servlet;

import com.gym.util.DBUtil;
import com.gym.util.PasswordUtil;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 登录Servlet
 * 功能：接收登录表单提交，从数据库 sys_user 表校验账号密码，跳转主页面
 * 所有用户数据均从数据库读取
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        String realName = "";
        String role = "staff";
        boolean isValid = false;

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            if (conn != null) {
                String sql = "SELECT id, password, real_name, role, status FROM sys_user WHERE username = ?";
                stmt = conn.prepareStatement(sql);
                stmt.setString(1, username);
                rs = stmt.executeQuery();
                if (rs.next()) {
                    int status = rs.getInt("status");
                    if (status != 1) {
                        isValid = false;
                    } else {
                        String storedPwd = rs.getString("password");
                        // 兼容两种存储：明文（历史数据）与加盐哈希（新写入）
                        isValid = PasswordUtil.verify(password, storedPwd);
                        if (isValid) {
                            realName = rs.getString("real_name");
                            role = rs.getString("role");
                            if (realName == null || realName.trim().isEmpty()) {
                                realName = username;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            DBUtil.closeAll(conn, stmt, rs);
        }

        if (isValid) {
            request.getSession().setAttribute("username", username);
            request.getSession().setAttribute("realName", realName);
            request.getSession().setAttribute("role", role);
            response.sendRedirect(request.getContextPath() + "/index");
        } else {
            request.setAttribute("error", "账号或密码错误，请重新输入");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
        }
    }
}
