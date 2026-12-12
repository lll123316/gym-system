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
 * 注册Servlet
 * 功能：接收注册表单提交，检查账号是否已存在，向 sys_user 表插入新用户
 */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("error", "系统已关闭自助注册，请联系店长在「后台管理 → 员工账号」中创建账号");
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("error", "系统已关闭自助注册，请联系店长在「后台管理 → 员工账号」中创建账号");
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }
}
