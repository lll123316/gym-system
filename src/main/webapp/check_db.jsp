<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.sql.*, com.gym.util.DBUtil" %>
<%--
  ============================================================
  健身房管理系统 - 数据库连接检查页面
  ============================================================
  页面功能：检查数据库连接状态、显示数据库配置信息、
           测试各表是否可正常访问、提供建表SQL执行入口
  
  访问地址：http://localhost:8080/gym/check_db.jsp
  ============================================================
--%>
<%
    // ============================================================
    // 后端Java代码：执行数据库连接检查
    // ============================================================
    
    // 1. 读取数据库配置信息（从db.properties）
    String dbUrl = "";
    String dbUser = "";
    String dbPassword = "";
    String dbDriver = "";
    try {
        java.io.InputStream is = DBUtil.class.getClassLoader().getResourceAsStream("db.properties");
        if (is != null) {
            java.util.Properties props = new java.util.Properties();
            props.load(is);
            is.close();
            dbUrl = props.getProperty("jdbc.url", "未配置");
            dbUser = props.getProperty("jdbc.username", "未配置");
            dbPassword = props.getProperty("jdbc.password", "未配置");
            dbDriver = props.getProperty("jdbc.driver", "未配置");
        }
    } catch (Exception e) {
        // 读取配置失败，保持空值
    }
    
    // 2. 测试数据库连接
    boolean connOk = false;
    String connError = "";
    Connection testConn = null;
    try {
        testConn = DBUtil.getConnection();
        connOk = (testConn != null && !testConn.isClosed());
    } catch (Exception e) {
        connError = e.getMessage();
    } finally {
        DBUtil.closeConnection(testConn);
    }
    
    // 3. 如果连接成功，检查各表是否存在
    String[] tableNames = {"sys_user", "member", "product", "card_package", "card_package_item", "course_room", "course_booking", "check_in_record", "sale_order", "sale_order_item", "work_shift"};
    String[] tableComments = {"系统用户表", "会员表", "商品表", "会员卡套餐表", "套餐赠送明细表", "教室/场地表", "课程预约表", "入场核销记录表", "销售订单表", "订单明细表", "员工排班表"};
    boolean[] tableExists = new boolean[tableNames.length];
    int[] tableRecords = new int[tableNames.length];
    String[] tableErrors = new String[tableNames.length];
    
    if (connOk) {
        Connection checkConn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            checkConn = DBUtil.getConnection();
            stmt = checkConn.createStatement();
            
            for (int i = 0; i < tableNames.length; i++) {
                try {
                    // 检查表是否存在
                    rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM " + tableNames[i]);
                    if (rs.next()) {
                        tableExists[i] = true;
                        tableRecords[i] = rs.getInt("cnt");
                    }
                    rs.close();
                } catch (Exception e) {
                    tableExists[i] = false;
                    tableErrors[i] = e.getMessage();
                }
            }
        } catch (Exception e) {
            // 查询失败
        } finally {
            if (rs != null) try { rs.close(); } catch (Exception e) {}
            if (stmt != null) try { stmt.close(); } catch (Exception e) {}
            DBUtil.closeConnection(checkConn);
        }
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>健身房数据库连接检查</title>
    <style>
        /* ========== 全局样式 ========== */
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: "Microsoft YaHei", "PingFang SC", Arial, sans-serif;
            background-color: #f0f2f5;
            color: #333333;
            padding: 30px 20px;
        }
        
        /* ========== 容器 ========== */
        .container {
            max-width: 900px;
            margin: 0 auto;
        }
        
        /* ========== 标题卡片 ========== */
        .header-card {
            background-color: #ffffff;
            border: 2px solid #555555;
            border-radius: 10px;
            padding: 25px 30px;
            margin-bottom: 20px;
            box-shadow: 0 2px 12px rgba(0,0,0,0.08);
        }
        .header-card h1 {
            font-size: 24px;
            color: #222222;
            margin-bottom: 6px;
        }
        .header-card p {
            font-size: 14px;
            color: #666666;
        }
        
        /* ========== 连接状态卡片 ========== */
        .status-card {
            background-color: #ffffff;
            border-radius: 10px;
            padding: 25px 30px;
            margin-bottom: 20px;
            box-shadow: 0 2px 12px rgba(0,0,0,0.08);
            border-left: 6px solid #cccccc;
        }
        .status-card.success {
            border-left-color: #27ae60;
        }
        .status-card.error {
            border-left-color: #e74c3c;
        }
        .status-card .status-icon {
            font-size: 48px;
            margin-bottom: 10px;
        }
        .status-card .status-title {
            font-size: 20px;
            font-weight: bold;
            margin-bottom: 8px;
        }
        .status-card .status-title.success { color: #27ae60; }
        .status-card .status-title.error { color: #e74c3c; }
        .status-card .status-detail {
            font-size: 14px;
            color: #666666;
            line-height: 1.8;
        }
        .status-card .status-detail .label {
            display: inline-block;
            width: 100px;
            color: #888888;
        }
        .status-card .status-detail .value {
            color: #333333;
            font-weight: 500;
        }
        .status-card .status-detail .value.url {
            font-family: "Consolas", monospace;
            font-size: 12px;
            word-break: break-all;
            color: #4a90d9;
        }
        .status-card .error-msg {
            margin-top: 10px;
            padding: 12px 16px;
            background-color: #fde8e8;
            border: 1px solid #f5c6cb;
            border-radius: 6px;
            color: #e74c3c;
            font-size: 13px;
            font-family: "Consolas", monospace;
            word-break: break-all;
        }
        
        /* ========== 表状态表格 ========== */
        .table-card {
            background-color: #ffffff;
            border-radius: 10px;
            padding: 25px 30px;
            margin-bottom: 20px;
            box-shadow: 0 2px 12px rgba(0,0,0,0.08);
        }
        .table-card h2 {
            font-size: 18px;
            color: #222222;
            margin-bottom: 15px;
            padding-bottom: 10px;
            border-bottom: 2px solid #eeeeee;
        }
        .table-card h2 .count {
            font-size: 14px;
            color: #888888;
            font-weight: normal;
        }
        .table-grid {
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
            gap: 12px;
        }
        .table-item {
            padding: 14px 16px;
            border: 1px solid #e0e0e0;
            border-radius: 8px;
            transition: all 0.2s;
        }
        .table-item:hover {
            box-shadow: 0 2px 8px rgba(0,0,0,0.08);
        }
        .table-item .table-name {
            font-size: 15px;
            font-weight: bold;
            font-family: "Consolas", monospace;
            margin-bottom: 4px;
        }
        .table-item .table-comment {
            font-size: 12px;
            color: #888888;
            margin-bottom: 6px;
        }
        .table-item .table-status {
            font-size: 12px;
        }
        .table-item .table-status .badge {
            display: inline-block;
            padding: 2px 10px;
            border-radius: 10px;
            font-size: 11px;
            font-weight: bold;
        }
        .table-item .table-status .badge.ok {
            background-color: #e8f8e8;
            color: #27ae60;
        }
        .table-item .table-status .badge.fail {
            background-color: #fde8e8;
            color: #e74c3c;
        }
        .table-item .table-status .badge.records {
            background-color: #e8f4fd;
            color: #4a90d9;
            margin-left: 4px;
        }
        
        /* ========== 操作按钮 ========== */
        .action-card {
            background-color: #ffffff;
            border-radius: 10px;
            padding: 25px 30px;
            margin-bottom: 20px;
            box-shadow: 0 2px 12px rgba(0,0,0,0.08);
        }
        .action-card h2 {
            font-size: 18px;
            color: #222222;
            margin-bottom: 15px;
        }
        .action-card .btn-group {
            display: flex;
            flex-wrap: wrap;
            gap: 10px;
        }
        .action-card .btn {
            padding: 10px 24px;
            font-size: 14px;
            font-weight: 500;
            border-radius: 6px;
            cursor: pointer;
            transition: all 0.2s;
            border: 2px solid;
            text-decoration: none;
            display: inline-block;
        }
        .action-card .btn:hover {
            opacity: 0.85;
            transform: translateY(-1px);
        }
        .action-card .btn-primary {
            background-color: #4a90d9;
            color: #ffffff;
            border-color: #3a7bc8;
        }
        .action-card .btn-success {
            background-color: #27ae60;
            color: #ffffff;
            border-color: #1e8449;
        }
        .action-card .btn-warning {
            background-color: #e67e22;
            color: #ffffff;
            border-color: #d35400;
        }
        .action-card .btn-info {
            background-color: #3498db;
            color: #ffffff;
            border-color: #2980b9;
        }
        .action-card .btn-secondary {
            background-color: #ffffff;
            color: #555555;
            border-color: #cccccc;
        }
        
        /* ========== 提示信息 ========== */
        .tip-card {
            background-color: #fff8e1;
            border: 1px solid #ffe082;
            border-radius: 8px;
            padding: 16px 20px;
            margin-bottom: 20px;
            font-size: 13px;
            color: #856404;
            line-height: 1.8;
        }
        .tip-card strong {
            color: #e67e22;
        }
        
        /* ========== 页脚 ========== */
        .footer {
            text-align: center;
            font-size: 12px;
            color: #aaaaaa;
            margin-top: 30px;
            padding-top: 20px;
            border-top: 1px solid #dddddd;
        }
        
        /* ========== 响应式 ========== */
        @media (max-width: 600px) {
            body { padding: 15px 10px; }
            .header-card, .status-card, .table-card, .action-card { padding: 18px; }
            .table-grid { grid-template-columns: 1fr; }
            .action-card .btn-group { flex-direction: column; }
            .action-card .btn { text-align: center; }
        }
    </style>
</head>
<body>
    <div class="container">
        
        <!-- ============================================================
             标题区域
             ============================================================ -->
        <div class="header-card">
            <h1>🔌 健身房数据库连接检查工具</h1>
            <p>检查数据库连接状态、查看各表是否正常、快速执行建表操作</p>
        </div>
        
        <!-- ============================================================
             连接状态卡片
             ============================================================ -->
        <div class="status-card <%= connOk ? "success" : "error" %>">
            <div class="status-icon"><%= connOk ? "✅" : "❌" %></div>
            <div class="status-title <%= connOk ? "success" : "error" %>">
                <%= connOk ? "数据库连接成功！" : "数据库连接失败！" %>
            </div>
            <div class="status-detail">
                <div><span class="label">数据库地址：</span><span class="value url"><%= dbUrl %></span></div>
                <div><span class="label">用户名：</span><span class="value"><%= dbUser %></span></div>
                <div><span class="label">密码：</span><span class="value"><%= dbPassword.isEmpty() ? "（空）" : "******" %></span></div>
                <div><span class="label">驱动：</span><span class="value"><%= dbDriver %></span></div>
            </div>
            <% if (!connOk && !connError.isEmpty()) { %>
                <div class="error-msg">
                    <strong>错误信息：</strong><br>
                    <%= connError %>
                </div>
            <% } %>
        </div>
        
        <!-- ============================================================
             表状态检查
             ============================================================ -->
        <div class="table-card">
            <h2>📊 数据库表状态 <span class="count">（共 <%= tableNames.length %> 张表）</span></h2>
            <% if (connOk) { %>
                <div class="table-grid">
                    <% for (int i = 0; i < tableNames.length; i++) { %>
                        <div class="table-item">
                            <div class="table-name"><%= tableNames[i] %></div>
                            <div class="table-comment"><%= tableComments[i] %></div>
                            <div class="table-status">
                                <% if (tableExists[i]) { %>
                                    <span class="badge ok">✅ 已建表</span>
                                    <span class="badge records">📝 <%= tableRecords[i] %> 条记录</span>
                                <% } else { %>
                                    <span class="badge fail">❌ 未建表</span>
                                <% } %>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } else { %>
                <p style="color: #999999; text-align: center; padding: 20px;">
                    数据库连接失败，无法检查表状态。<br>
                    请先确保MySQL服务已启动，且 db.properties 配置正确。
                </p>
            <% } %>
        </div>
        
        <!-- ============================================================
             操作按钮
             ============================================================ -->
        <div class="action-card">
            <h2>⚡ 快捷操作</h2>
            <div class="btn-group">
                <a href="javascript:void(0)" onclick="refreshPage()" class="btn btn-primary">🔄 重新检查</a>
                <a href="<%= request.getContextPath() %>/" class="btn btn-success">🏠 返回首页</a>
                <a href="<%= request.getContextPath() %>/login" class="btn btn-info">🔑 登录页面</a>
                <a href="javascript:void(0)" onclick="showHelp()" class="btn btn-warning">❓ 连接帮助</a>
            </div>
        </div>
        
        <!-- ============================================================
             帮助信息
             ============================================================ -->
        <div class="tip-card" id="helpBox" style="display: none;">
            <strong>📖 数据库连接问题排查步骤：</strong><br>
            1️⃣ 检查MySQL服务是否已启动（任务管理器 → 服务 → MySQL）<br>
            2️⃣ 检查 <code>src/main/resources/db.properties</code> 中的配置是否正确<br>
            &nbsp;&nbsp;&nbsp;- URL中的数据库名（ktv）是否存在<br>
            &nbsp;&nbsp;&nbsp;- 用户名（202421314214）和密码是否正确<br>
            3️⃣ 如果还没建表，请先执行 <code>sql/schema.sql</code> 建表<br>
            4️⃣ 防火墙是否阻止了3306端口<br>
            5️⃣ MySQL是否允许远程连接（本地连接一般没问题）
        </div>
        
        <!-- ============================================================
             页脚
             ============================================================ -->
        <div class="footer">
            健身房管理系统 &copy; 2026 &nbsp;|&nbsp; 
            <a href="<%= request.getContextPath() %>/check_db.jsp" style="color: #4a90d9; text-decoration: none;">刷新检查</a>
        </div>
        
    </div>
    
    <script>
        // ============================================================
        // 刷新当前页面（重新检查数据库连接）
        // ============================================================
        function refreshPage() {
            window.location.reload();
        }
        
        // ============================================================
        // 显示/隐藏帮助信息
        // ============================================================
        function showHelp() {
            var box = document.getElementById('helpBox');
            if (box.style.display === 'none' || box.style.display === '') {
                box.style.display = 'block';
            } else {
                box.style.display = 'none';
            }
        }
        
        // ============================================================
        // 页面加载完成后自动显示帮助（如果连接失败）
        // ============================================================
        window.onload = function() {
            var statusCard = document.querySelector('.status-card');
            if (statusCard && statusCard.classList.contains('error')) {
                // 连接失败时自动显示帮助
                document.getElementById('helpBox').style.display = 'block';
            }
        };
    </script>
</body>
</html>
