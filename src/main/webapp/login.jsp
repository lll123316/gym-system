<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%-- 
  健身房管理系统 - 管理员登录页面（Java版）
  页面功能：管理员登录验证，提供账号密码输入、登录校验、重置功能
  边框实现：登录卡片2px灰色实线圆角外边框，输入框1px浅灰色边框
  交互逻辑：后端Servlet校验两组预设账号密码，登录成功跳转index
--%>
<%
response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
response.setHeader("Pragma", "no-cache");
response.setDateHeader("Expires", 0);
String error = (String) request.getAttribute("error");
String success = (String) request.getAttribute("success");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta http-equiv="Cache-Control" content="no-store, no-cache, must-revalidate">
    <meta http-equiv="Pragma" content="no-cache">
    <meta http-equiv="Expires" content="0">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>健身房管理系统 - 管理员登录</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: "Microsoft YaHei", "PingFang SC", Arial, sans-serif;
            background-color: #f0f2f5;
            height: 100vh;
            display: flex;
            justify-content: center;
            align-items: center;
        }
        .login-container {
            width: 420px;
            padding: 40px 35px;
            background-color: #ffffff;
            border: 2px solid #666666;
            border-radius: 12px;
            box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
        }
        .login-title {
            text-align: center;
            font-size: 22px;
            font-weight: bold;
            color: #333333;
            margin-bottom: 30px;
            letter-spacing: 2px;
        }
        .form-group { margin-bottom: 20px; }
        .form-group label {
            display: block;
            font-size: 14px;
            color: #555555;
            margin-bottom: 6px;
            font-weight: 500;
        }
        .form-group input {
            width: 100%;
            height: 42px;
            padding: 0 12px;
            font-size: 15px;
            color: #333333;
            border: 1px solid #cccccc;
            border-radius: 6px;
            outline: none;
        }
        .form-group input:focus { border-color: #4a90d9; }
        .btn-group { display: flex; gap: 15px; margin-top: 30px; }
        .btn {
            flex: 1;
            height: 44px;
            font-size: 16px;
            font-weight: 500;
            border-radius: 6px;
            cursor: pointer;
            transition: opacity 0.2s;
        }
        .btn:hover { opacity: 0.9; }
        .btn-login {
            background-color: #4a90d9;
            color: #ffffff;
            border: 2px solid #3a7bc8;
        }
        .btn-reset {
            background-color: #ffffff;
            color: #666666;
            border: 2px solid #cccccc;
        }
        .error-msg {
            color: #e74c3c;
            font-size: 13px;
            margin-top: 12px;
            text-align: center;
            display: none;
        }
        .error-msg.show { display: block; }
        .success-msg {
            color: #27ae60;
            font-size: 13px;
            margin-top: 12px;
            text-align: center;
            display: none;
        }
        .success-msg.show { display: block; }
        .register-link {
            text-align: center;
            margin-top: 18px;
            font-size: 13px;
            color: #888888;
        }
        .register-link a {
            color: #4a90d9;
            text-decoration: none;
            font-weight: 500;
        }
        .register-link a:hover { text-decoration: underline; }
    </style>
</head>
<body>
    <div class="login-container">
        <div class="login-title">健身房管理系统 - 管理员登录</div>
        <form action="${pageContext.request.contextPath}/login" method="post">
            <div class="form-group">
                <label for="username">账号</label>
                <input type="text" id="username" name="username" placeholder="请输入账号" autocomplete="off">
            </div>
            <div class="form-group">
                <label for="password">密码</label>
                <input type="password" id="password" name="password" placeholder="请输入密码">
            </div>
            <div class="error-msg" id="errorMsg"><%= error != null ? error : "" %></div>
            <div class="success-msg" id="successMsg"><%= success != null ? success : "" %></div>
            <div class="btn-group">
                <button type="submit" class="btn btn-login">登录</button>
                <button type="reset" class="btn btn-reset" onclick="handleReset()">重置</button>
            </div>
        </form>
    </div>
    <script>
        // 显示后端返回的错误信息
        var errorMsg = document.getElementById('errorMsg');
        if (errorMsg.textContent.trim() !== '') {
            errorMsg.classList.add('show');
        }

        // 显示后端返回的成功信息
        var successMsg = document.getElementById('successMsg');
        if (successMsg.textContent.trim() !== '') {
            successMsg.classList.add('show');
        }

        function handleReset() {
            document.getElementById('username').value = '';
            document.getElementById('password').value = '';
            document.getElementById('errorMsg').classList.remove('show');
            document.getElementById('successMsg').classList.remove('show');
        }
    </script>
</body>
</html>
