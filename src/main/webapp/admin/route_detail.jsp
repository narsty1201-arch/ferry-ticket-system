<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Route,com.ferry.entity.Schedule,com.ferry.util.HtmlUtil,com.ferry.util.Page,java.util.List,java.text.SimpleDateFormat" %>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    Route route = (Route) request.getAttribute("route");
    if (route == null) {
        response.sendRedirect(request.getContextPath() + "/admin/route");
        return;
    }
    Page<Schedule> pageData = (Page<Schedule>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 10);
    List<Schedule> schedules = pageData.getItems();
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "route?action=detail&id=" + route.getId() + "&page=";
    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>航线详情 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-route ico-sm"></span>基础资料</div>
        <h2><%= HtmlUtil.escape(route.getRouteName()) %></h2>
        <p class="muted">
            <%= HtmlUtil.escape(route.getStartPort()) %> →
            <%= HtmlUtil.escape(route.getEndPort()) %> ·
            预计 <%= route.getDurationMin() %> 分钟 ·
            <%= "active".equals(route.getStatus()) ? "启用" : "停开" %>
        </p>
        <div class="card-grid">
            <div class="card"><b>航线编号</b><p><%= route.getId() %></p></div>
            <div class="card"><b>出发港</b><p><%= HtmlUtil.escape(route.getStartPort()) %></p></div>
            <div class="card"><b>到达港</b><p><%= HtmlUtil.escape(route.getEndPort()) %></p></div>
            <div class="card"><b>航线说明</b><p><%= HtmlUtil.escape(route.getDescription()) %></p></div>
        </div>
        <div class="sec">
            <h3>该航线班次 <span class="muted" style="font-size:13px">共 <%= pageData.getTotal() %> 个</span></h3>
            <table class="data-table">
                <thead><tr><th>班次ID</th><th>发船</th><th>到达</th><th>船舶</th>
                    <th>票价</th><th>已售 / 总座位</th><th>剩余</th><th>状态</th></tr></thead>
                <tbody>
                <% if (schedules.isEmpty()) { %>
                <tr><td colspan="8" class="muted">该航线暂无班次</td></tr>
                <% } %>
                <% for (Schedule schedule : schedules) { %>
                <tr><td><%= schedule.getId() %></td>
                    <td><%= schedule.getDepartTime() == null ? "" : fmt.format(schedule.getDepartTime()) %></td>
                    <td><%= schedule.getArriveTime() == null ? "" : fmt.format(schedule.getArriveTime()) %></td>
                    <td><%= HtmlUtil.escape(schedule.getShipName()) %></td>
                    <td>￥<%= HtmlUtil.escape(schedule.getPrice()) %></td>
                    <td><%= schedule.getSoldSeats() %> / <%= schedule.getTotalSeats() %></td>
                    <td><%= schedule.getRemainSeats() %></td>
                    <td><%= HtmlUtil.escape(schedule.getStatus()) %></td></tr>
                <% } %>
                </tbody>
            </table>
            <%@ include file="/WEB-INF/pagination.jspf" %>
        </div>
        <p><a class="btn-sm btn-secondary" href="route">返回航线列表</a></p>
    </main>
</div>
</body>
</html>
