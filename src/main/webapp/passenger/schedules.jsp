<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Schedule,com.ferry.util.HtmlUtil,java.util.List,java.text.SimpleDateFormat" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    @SuppressWarnings("unchecked")
    List<Schedule> list = (List<Schedule>) request.getAttribute("schedules");
    if (list == null) list = new java.util.ArrayList<Schedule>();
    @SuppressWarnings("unchecked")
    List<String> ports = (List<String>) request.getAttribute("ports");
    if (ports == null) ports = new java.util.ArrayList<String>();
    SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");
    String msg = (String) request.getAttribute("msg");
    String startPort = (String) request.getAttribute("startPort");
    String endPort = (String) request.getAttribute("endPort");
    String travelDate = (String) request.getAttribute("travelDate");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>查询班次 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="mobile">
<div class="phone">
    <div class="phone-head"><span class="ico ico-search"></span>可购票班次 · 共 <%= list.size() %> 个</div>
    <div class="phone-body">
        <h2>你好，<%= HtmlUtil.escape(session.getAttribute("userName")) %></h2>
        <p class="muted">按出发港、到达港或日期查找班次，再选择座位。</p>
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg err"><%= HtmlUtil.escape(msg) %></p><% } %>
        <form class="form-row" method="get" action="<%= ctx %>/passenger/schedules">
            <div>
                <label for="startPort">出发港</label>
                <select id="startPort" name="startPort">
                    <option value="">全部出发港</option>
                    <% for (String port : ports) { %>
                    <option value="<%= HtmlUtil.escape(port) %>" <%= port.equals(startPort) ? "selected" : "" %>><%= HtmlUtil.escape(port) %></option>
                    <% } %>
                </select>
            </div>
            <div>
                <label for="endPort">到达港</label>
                <select id="endPort" name="endPort">
                    <option value="">全部到达港</option>
                    <% for (String port : ports) { %>
                    <option value="<%= HtmlUtil.escape(port) %>" <%= port.equals(endPort) ? "selected" : "" %>><%= HtmlUtil.escape(port) %></option>
                    <% } %>
                </select>
            </div>
            <div>
                <label for="travelDate">出发日期</label>
                <input type="date" id="travelDate" name="travelDate" value="<%= HtmlUtil.escape(travelDate) %>">
            </div>
            <div>
                <button class="btn" type="submit">查询</button>
                <a class="btn btn-secondary" href="<%= ctx %>/passenger/schedules">重置</a>
            </div>
        </form>
        <% if (list.isEmpty()) { %>
        <div class="card muted"><span class="ico ico-info"></span> 暂无可购票班次，或没有符合筛选条件的班次</div>
        <% } %>
        <% for (Schedule s : list) { %>
        <div class="card schedule-card">
            <div class="route-name"><%= HtmlUtil.escape(s.getRouteName()) %></div>
            <div class="muted"><%= HtmlUtil.escape(s.getStartPort()) %> → <%= HtmlUtil.escape(s.getEndPort()) %>　<%= HtmlUtil.escape(s.getShipName()) %></div>
            <div class="facts">
                <span>发船 <b><%= fmt.format(s.getDepartTime()) %></b></span>
                <span>票价 <b class="price">￥<%= HtmlUtil.escape(s.getPrice()) %></b></span>
            </div>
            <div class="remain">剩余座位 <%= s.getRemainSeats() %>/<%= s.getTotalSeats() %></div>
            <a href="${pageContext.request.contextPath}/book?action=seats&scheduleId=<%= s.getId() %>">
                <div class="big-btn"><span class="ico ico-seat"></span>选择座位</div>
            </a>
        </div>
        <% } %>
        <div class="big-btn ghost" onclick="location.href='${pageContext.request.contextPath}/passenger/home'"><span class="ico ico-back"></span>返回首页</div>
    </div>
    <%@ include file="/WEB-INF/includes/passenger-tabbar.jspf" %>
</div>
</body>
</html>
