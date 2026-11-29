<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.util.Page,com.ferry.util.HtmlUtil,java.util.List,java.util.Map" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Page<Map<String, Object>> pageData = (Page<Map<String, Object>>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 15);
    List<Map<String,Object>> records = pageData.getItems();
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "checkin?action=records&page=";
    String keyword = (String) request.getAttribute("keyword"); if (keyword == null) keyword = "";
    String status = (String) request.getAttribute("status"); if (status == null) status = "all";
    String startDate = (String) request.getAttribute("startDate"); if (startDate == null) startDate = "";
    String endDate = (String) request.getAttribute("endDate"); if (endDate == null) endDate = "";
    String dateError = (String) request.getAttribute("dateError");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>检票记录 - 轮渡码头</title>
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
        <div class="page-kicker"><span class="ico ico-clipboard ico-sm"></span>检票管理</div>
        <h2>检票记录 <span class="muted" style="font-size:14px">共 <%= pageData.getTotal() %> 条</span></h2>
        <% if (dateError != null) { %><p class="msg err"><%= HtmlUtil.escape(dateError) %></p><% } %>
        <form class="form-row" method="get" action="checkin">
            <input type="hidden" name="action" value="records">
            <div><label>结果</label>
                <select name="status">
                    <option value="all" <%= "all".equals(status) ? "selected" : "" %>>全部</option>
                    <option value="成功" <%= "成功".equals(status) ? "selected" : "" %>>成功</option>
                    <option value="失败" <%= "失败".equals(status) ? "selected" : "" %>>失败</option>
                </select>
            </div>
            <div><label>关键字（订单号 / 乘客 / 证件 / 航线 / 检票员）</label>
                <input name="keyword" value="<%= HtmlUtil.escape(keyword) %>" placeholder="如 FD2026..."></div>
            <div><label>检票开始日期</label><input type="date" name="startDate" value="<%= HtmlUtil.escape(startDate) %>"></div>
            <div><label>检票结束日期（含当天）</label><input type="date" name="endDate" value="<%= HtmlUtil.escape(endDate) %>"></div>
            <div><button type="submit" class="btn-sm btn-add">查询</button></div>
            <div><a class="btn-sm btn-secondary" href="checkin?action=records">重置</a></div>
        </form>
        <p class="muted"><%= isAdmin ? "身份证号已脱敏展示。" : "仅显示本人经办的检票记录，身份证号已脱敏展示。" %></p>
        <table class="data-table">
            <tr><th>序号</th><th>订单号</th><th>乘客</th><th>身份证（脱敏）</th><th>座位</th><th>航线 / 船舶</th><th>发船</th><th>检票时间</th><th>检票员</th><th>状态</th></tr>
            <% for (int i = 0; i < records.size(); i++) { Map<String,Object> r = records.get(i); %>
            <tr>
                <td><%= i+1 %></td>
                <td><%= HtmlUtil.escape(r.get("order_no")) %></td>
                <td><%= HtmlUtil.escape(r.get("passenger_name")) %></td>
                <td><%= HtmlUtil.escape(r.get("id_card")) %></td>
                <td><%= HtmlUtil.escape(r.get("seat_no")) %></td>
                <td><%= HtmlUtil.escape(r.get("route_name")) %><br>
                    <span class="muted"><%= HtmlUtil.escape(r.get("ship_name")) %></span></td>
                <td><%= HtmlUtil.escape(r.get("depart_time")) %></td>
                <td><%= HtmlUtil.escape(r.get("check_time")) %></td>
                <td><%= HtmlUtil.escape(r.get("seller_name")) %></td>
                <td><%= HtmlUtil.escape(r.get("status")) %>
                    <% if (!String.valueOf(r.get("fail_reason")).isEmpty()) { %>
                    <br><span class="muted"><%= HtmlUtil.escape(r.get("fail_reason")) %></span>
                    <% } %></td>
            </tr>
            <% } %>
            <% if (records.isEmpty()) { %><tr><td colspan="10" style="text-align:center;color:#9ca3af">暂无检票记录</td></tr><% } %>
        </table>
        <%@ include file="/WEB-INF/pagination.jspf" %>
    </main>
</div>
</body>
</html>
