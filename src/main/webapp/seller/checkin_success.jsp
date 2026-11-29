<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.util.HtmlUtil,java.util.List,java.util.Map" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> details = (List<Map<String,Object>>) request.getAttribute("details");
    if (details == null) details = new java.util.ArrayList<Map<String,Object>>();
    boolean isAdmin = "admin".equals(session.getAttribute("role"));
    String shell = isAdmin ? "admin" : "desk";
    String checkinPath = isAdmin ? "/admin/checkin" : "/seller/checkin";
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>检票成功 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="<%= shell %>">
<%@ include file="/WEB-INF/includes/staff-topbar.jspf" %>
<div class="<%= shell %>-layout">
    <%@ include file="/WEB-INF/includes/staff-nav.jspf" %>
    <main class="<%= shell %>-main">
        <div class="ticket">
            <div class="top"><span class="ico ico-check-circle"></span><h2>检票成功 · 准予登船</h2></div>
            <div class="body">
                <% if (!details.isEmpty()) {
                    Map<String,Object> first = details.get(0); %>
                <div class="row"><span>订单号</span><span><%= HtmlUtil.escape(first.get("order_no")) %></span></div>
                <div class="row"><span>航线</span><span><%= HtmlUtil.escape(first.get("start_port")) %> → <%= HtmlUtil.escape(first.get("end_port")) %></span></div>
                <div class="row"><span>班次</span><span><%= HtmlUtil.escape(first.get("route_name")) %> <%= HtmlUtil.escape(first.get("depart_time")) %></span></div>
                <% } %>
                <div class="ticket-check-list">
                    <% for (Map<String,Object> d : details) { %>
                    <div class="ticket-check-item">
                        <div class="row"><span>乘客</span><span><%= HtmlUtil.escape(d.get("passenger_name")) %></span></div>
                        <div class="row"><span>身份证</span><span><%= HtmlUtil.escape(d.get("id_card")) %></span></div>
                        <div class="row"><span>座位</span><span><%= HtmlUtil.escape(d.get("seat_no")) %></span></div>
                        <div class="row"><span>票状态</span><span><%= HtmlUtil.escape(d.get("ticket_status")) %></span></div>
                        <div class="row"><span>检票时间</span><span><%= HtmlUtil.escape(d.get("check_time")) %></span></div>
                        <div class="row"><span>检票员</span><span><%= HtmlUtil.escape(d.get("seller_name")) %></span></div>
                    </div>
                    <% } %>
                </div>
                <div class="act">
                    <a href="<%= request.getContextPath() %><%= checkinPath %>"><span class="ico ico-check ico-sm"></span>继续检票下一位</a>
                </div>
            </div>
        </div>
    </main>
</div>
</body>
</html>
