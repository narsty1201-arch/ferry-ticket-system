<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.util.HtmlUtil" %>
<%
    String error = (String) request.getAttribute("error");
    String username = (String) request.getAttribute("username");
    if (username == null) username = "";
    boolean registered = "1".equals(request.getParameter("registered"));
    boolean disabled = "disabled".equals(request.getParameter("reason"));
    boolean passwordChanged = "password".equals(request.getParameter("reason"));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 - 轮渡码头客运管理系统</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body class="login-page">
<div class="login-card">
    <div class="login-brand"><span class="brand-mark"><span class="ico ico-ferry"></span></span></div>
    <h1>轮渡码头客运管理系统</h1>
    <p class="subtitle">登录后进入对应的工作台</p>
    <% if (registered) { %><div class="msg ok"><span class="ico ico-check-circle ico-sm"></span><span>注册成功，请登录</span></div><% } %>
    <% if (disabled) { %><div class="msg err">账号已被停用，请联系管理员</div><% } %>
    <% if (passwordChanged) { %><div class="msg err">密码已变更，请使用新密码重新登录</div><% } %>
    <% if (error != null) { %><div class="msg err"><%= HtmlUtil.escape(error) %></div><% } %>
    <form action="${pageContext.request.contextPath}/login" method="post">
        <%@ include file="/WEB-INF/includes/csrf.jspf" %>
        <label>用户名<input type="text" name="username" value="<%= HtmlUtil.escape(username) %>" required autofocus></label>
        <label>密码<input type="password" name="password" required></label>
        <label class="remember-row"><input type="checkbox" name="remember" value="1"><span>7 天内自动登录</span></label>
        <button type="submit" class="btn-primary btn-block">登 录</button>
    </form>
    <p class="footer-link">还没有账号？<a href="register.jsp">乘客注册</a></p>
    <div class="hint">
        <b>演示账号</b>（密码均为 123456）<br>
        管理员：admin　售票员：seller1　乘客：pass1
    </div>
</div>
</body>
</html>
