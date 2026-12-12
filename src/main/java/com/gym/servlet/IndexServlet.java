package com.gym.servlet;

import com.gym.service.DataService;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 主页面Servlet - 加载场地数据、商品数据到页面
 * 优先从数据库获取
 */
@WebServlet("/index")
public class IndexServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 检查数据库状态，供页面展示
        DataService.checkDbConnection();
        request.setAttribute("dbAvailable", DataService.isDbAvailable());

        // 获取当前登录用户：账号用于权限标识，姓名用于页面展示
        String username = (String) request.getSession().getAttribute("username");
        String realName = (String) request.getSession().getAttribute("realName");
        if (username == null || username.trim().isEmpty()) {
            // 未登录直接回登录页（正常应由 AuthFilter 拦截，此处兜底）
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (realName == null || realName.trim().isEmpty()) {
            realName = username;
        }
        request.setAttribute("username", username);
        request.setAttribute("realName", realName);

        // 转发到index.jsp
        request.getRequestDispatcher("/index.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
