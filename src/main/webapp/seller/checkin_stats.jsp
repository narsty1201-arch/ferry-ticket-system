<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.util.Page,com.ferry.util.HtmlUtil,java.util.List,java.util.Map" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Page<Map<String, Object>> pageData = (Page<Map<String, Object>>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 10);
    List<Map<String,Object>> stats = pageData.getItems();
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "checkin?action=stats&page=";
    String keyword = (String) request.getAttribute("keyword"); if (keyword == null) keyword = "";
    String startDate = (String) request.getAttribute("startDate"); if (startDate == null) startDate = "";
    String endDate = (String) request.getAttribute("endDate"); if (endDate == null) endDate = "";
    String dateError = (String) request.getAttribute("dateError");
    String scopeLabel = (String) request.getAttribute("scopeLabel");
    if (scopeLabel == null) scopeLabel = "全站所有班次";
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>检票统计 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<%
    boolean isAdmin = "admin".equals(session.getAttribute("role"));
    String shell = isAdmin ? "admin" : "desk";
    String ctx = request.getContextPath();
%>
<body class="<%= shell %>">
<%@ include file="/WEB-INF/includes/staff-topbar.jspf" %>
<div class="<%= shell %>-layout">
    <%@ include file="/WEB-INF/includes/staff-nav.jspf" %>
    <main class="<%= shell %>-main">
        <div class="page-kicker"><span class="ico ico-chart ico-sm"></span>检票管理</div>
        <h2>检票统计 <span class="muted" style="font-size:14px">共 <%= pageData.getTotal() %> 个班次</span></h2>
        <p class="muted">统计范围：<b><%= HtmlUtil.escape(scopeLabel) %></b>。已售与已检票均按有效船票计算，
            检票率为“已检票 ÷ 已售”，未检票为两者差额。</p>
        <% if (dateError != null) { %><p class="msg err"><%= HtmlUtil.escape(dateError) %></p><% } %>
        <form class="form-row" method="get" action="checkin">
            <input type="hidden" name="action" value="stats">
            <div><label>关键字（航线 / 港口 / 船舶 / 班次ID）</label>
                <input name="keyword" value="<%= HtmlUtil.escape(keyword) %>" placeholder="如 东港或 128"></div>
            <div><label>发船开始日期</label><input type="date" name="startDate" value="<%= HtmlUtil.escape(startDate) %>"></div>
            <div><label>发船结束日期（含当天）</label><input type="date" name="endDate" value="<%= HtmlUtil.escape(endDate) %>"></div>
            <div><button type="submit" class="btn-sm btn-add">查询</button></div>
            <div><a class="btn-sm btn-secondary" href="checkin?action=stats">重置</a></div>
        </form>
        <table class="data-table">
            <tr><th>班次ID</th><th>航线 / 船舶</th><th>发船时间</th><th>已售</th>
                <th>已检票</th><th>未检票</th><th>检票率</th></tr>
            <% for (Map<String,Object> s : stats) {
                double rate = 0; try { rate = Double.parseDouble(String.valueOf(s.get("rate"))); } catch (Exception ignored) {}
                int sold = 0, checked = 0;
                try { sold = Integer.parseInt(String.valueOf(s.get("sold"))); } catch (Exception ignored) {}
                try { checked = Integer.parseInt(String.valueOf(s.get("checked"))); } catch (Exception ignored) {}
            %>
            <tr>
                <td><%= HtmlUtil.escape(s.get("schedule_id")) %></td>
                <td><%= HtmlUtil.escape(s.get("route_name")) %><br>
                    <span class="muted"><%= HtmlUtil.escape(s.get("ship_name")) %></span></td>
                <td><%= HtmlUtil.escape(s.get("depart_time")) %></td>
                <td><%= sold %></td>
                <td><%= checked %></td>
                <td><%= Math.max(0, sold - checked) %></td>
                <td><span class="rate-bar"><i style="width:<%= rate %>%"></i></span> <%= HtmlUtil.escape(s.get("rate")) %>%</td>
            </tr>
            <% } %>
            <% if (stats.isEmpty()) { %><tr><td colspan="7" style="text-align:center;color:#9ca3af">没有符合条件的班次</td></tr><% } %>
        </table>
        <%@ include file="/WEB-INF/pagination.jspf" %>
    </main>
</div>
</body>
</html>
