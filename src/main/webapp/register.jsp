<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%--
  健身房管理系统 - 管理员注册页面
  页面功能：新管理员注册，提供账号密码输入、确认密码、注册校验功能
  交互逻辑：后端Servlet校验并写入数据库，注册成功跳转登录页
--%>
<%
String error = (String) request.getAttribute("error");
String username = (String) request.getAttribute("username");
String realName = (String) request.getAttribute("realName");
if (username == null) username = "";
if (realName == null) realName = "";
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>健身房管理系统 - 管理员注册</title>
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
        .register-container {
            width: 420px;
            padding: 40px 35px;
            background-color: #ffffff;
            border: 2px solid #666666;
            border-radius: 12px;
            box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
        }
        .register-title {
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
        .btn-register {
            background-color: #52c41a;
            color: #ffffff;
            border: 2px solid #45a818;
        }
        .btn-reset {
            background-color: #ffffff;
            color: #666666;
            border: 2px solid #cccccc;
        }
        .btn-back {
            background-color: #ffffff;
            color: #4a90d9;
            border: 2px solid #4a90d9;
        }
        .error-msg {
            color: #e74c3c;
            font-size: 13px;
            margin-top: 12px;
            text-align: center;
            display: none;
        }
        .error-msg.show { display: block; }
        .login-link {
            text-align: center;
            margin-top: 18px;
            font-size: 13px;
            color: #888888;
        }
        .login-link a {
            color: #4a90d9;
            text-decoration: none;
            font-weight: 500;
        }
        .login-link a:hover { text-decoration: underline; }
    </style>
</head>
<body>
    <div class="register-container">
        <div class="register-title">健身房管理系统 - 管理员注册</div>
        <form action="${pageContext.request.contextPath}/register" method="post" onsubmit="return validateForm()">
            <div class="form-group">
                <label for="username">账号</label>
                <input type="text" id="username" name="username" placeholder="请输入账号" autocomplete="off" value="<%= username %>">
            </div>
            <div class="form-group">
                <label for="realName">姓名</label>
                <input type="text" id="realName" name="realName" placeholder="请输入管理员姓名" autocomplete="off" value="<%= realName %>">
            </div>
            <div class="form-group">
                <label for="password">密码</label>
                <input type="password" id="password" name="password" placeholder="请输入密码">
            </div>
            <div class="form-group">
                <label for="confirmPassword">确认密码</label>
                <input type="password" id="confirmPassword" name="confirmPassword" placeholder="请再次输入密码">
            </div>
            <div class="error-msg" id="errorMsg"><%= error != null ? error : "" %></div>
            <div class="btn-group">
                <button type="submit" class="btn btn-register">注册</button>
                <button type="reset" class="btn btn-reset" onclick="handleReset()">重置</button>
            </div>
        </form>
        <div class="login-link">
            已有账号？<a href="${pageContext.request.contextPath}/login">返回登录</a>
        </div>
    </div>
    <script>
        // 显示后端返回的错误信息
        var errorMsg = document.getElementById('errorMsg');
        if (errorMsg.textContent.trim() !== '') {
            errorMsg.classList.add('show');
        }

        function handleReset() {
            document.getElementById('username').value = '';
            document.getElementById('realName').value = '';
            document.getElementById('password').value = '';
            document.getElementById('confirmPassword').value = '';
            document.getElementById('errorMsg').classList.remove('show');
        }

        function validateForm() {
            var username = document.getElementById('username').value.trim();
            var realName = document.getElementById('realName').value.trim();
            var password = document.getElementById('password').value;
            var confirmPassword = document.getElementById('confirmPassword').value;

            if (username === '') {
                document.getElementById('errorMsg').textContent = '账号不能为空';
                document.getElementById('errorMsg').classList.add('show');
                return false;
            }
            if (realName === '') {
                document.getElementById('errorMsg').textContent = '姓名不能为空';
                document.getElementById('errorMsg').classList.add('show');
                return false;
            }
            if (password === '') {
                document.getElementById('errorMsg').textContent = '密码不能为空';
                document.getElementById('errorMsg').classList.add('show');
                return false;
            }
            if (password.length < 3) {
                document.getElementById('errorMsg').textContent = '密码长度不能少于3位';
                document.getElementById('errorMsg').classList.add('show');
                return false;
            }
            if (password !== confirmPassword) {
                document.getElementById('errorMsg').textContent = '两次输入的密码不一致';
                document.getElementById('errorMsg').classList.add('show');
                return false;
            }
            return true;
        }
    </script>
</body>
</html>
