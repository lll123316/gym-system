<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isELIgnored="true"%>
<%
    // 禁止浏览器缓存页面，保证每次刷新拿到最新布局
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
    String username = (String) request.getAttribute("username");
    if (username == null) {
        username = (String) session.getAttribute("username");
    }
    if (username == null || username.trim().isEmpty()) {
        // 未登录跳转登录页
        response.sendRedirect(request.getContextPath() + "/login");
        return;
    }
    String realName = (String) request.getAttribute("realName");
    if (realName == null) {
        realName = (String) session.getAttribute("realName");
    }
    if (realName == null || realName.trim().isEmpty()) {
        realName = username;
    }
    String role = (String) session.getAttribute("role");
    if (role == null || role.trim().isEmpty()) role = "staff";
    Boolean dbAvailableAttr = (Boolean) request.getAttribute("dbAvailable");
    boolean dbAvailable = dbAvailableAttr != null && dbAvailableAttr;
    // 静态资源版本号：每次渲染页面都不同，避免浏览器缓存旧版 JS/CSS
    String assetVersion = String.valueOf(System.currentTimeMillis());
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta http-equiv="Cache-Control" content="no-store, no-cache, must-revalidate">
    <meta http-equiv="Pragma" content="no-cache">
    <meta http-equiv="Expires" content="0">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>健身房管理系统</title>
    <!-- 样式文件：css/index.css -->
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/index.css?v=<%= assetVersion %>">
</head>
<body>
<script>
    // 当前登录身份（页面前端按角色显隐菜单与敏感按钮）
    window.CURRENT_ROLE = '<%= role %>';
    window.CURRENT_USER = '<%= realName.replace("'", "") %>';
</script>

<!-- 数据库连接提示 -->
<%@ include file="/WEB-INF/jspf/db-banner.jspf" %>

<!-- 顶部导航 -->
<%@ include file="/WEB-INF/jspf/topnav.jspf" %>

<div class="main-body">
    <!-- 左侧导航 -->
    <%@ include file="/WEB-INF/jspf/sidebar.jspf" %>

    <!-- 主内容区：每个页面一个 JSP 片段 -->
    <div class="content-area">
        <%@ include file="/WEB-INF/jspf/pages/overview.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/cashier.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/checkins.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/checkouts.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/schedule.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/members.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/staff.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/leads.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/revenue.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/reports.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/handover.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/shifts.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/manage.jspf" %>
        <%@ include file="/WEB-INF/jspf/pages/ops.jspf" %>
    </div>
</div>

<!-- 业务弹窗：每个弹窗一个 JSP 片段 -->
<%@ include file="/WEB-INF/jspf/modals/member-form.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/member-staff.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/renewal.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/card-action.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/walkin.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/booking.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/course-price.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/course-status.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/course-students.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/member-courses.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/member-records.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/course-batch-add.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/course-member-pick.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/course-add-student.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/product.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/package.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/package-detail.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/order-detail.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/order-staff.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/receipt.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/lead-form.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/lead-follow.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/coupon-form.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/user-form.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/stock-adjust.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/stock-records.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/staff-form.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/staff-shift.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/staff-batch.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/staff-daily.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/shift.jspf" %>
<%@ include file="/WEB-INF/jspf/modals/room.jspf" %>

<!-- 全局提示容器 -->
<%@ include file="/WEB-INF/jspf/toast.jspf" %>

<!-- 前端逻辑：按业务模块拆分，加载顺序由依赖关系决定 -->
<script src="<%= request.getContextPath() %>/js/core.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/dashboard.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/checkin.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/checkin-records.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/checkouts.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/cart.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/member-form.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/card-actions.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/member-page.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/renewal.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/walkin.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/bookings.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/revenue.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/overview.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/leads.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/reports.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/handover.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/admin.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/shifts.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/manage-products.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/manage-packages.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/manage-rooms.js?v=<%= assetVersion %>"></script>
<script src="<%= request.getContextPath() %>/js/init.js?v=<%= assetVersion %>"></script>
</body>
</html>
