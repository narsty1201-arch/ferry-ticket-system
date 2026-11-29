<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Ticket,com.ferry.util.QrPayload,java.util.List,java.text.SimpleDateFormat" %>
<%!
    private static String h(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
%>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    @SuppressWarnings("unchecked")
    List<Ticket> tickets = (List<Ticket>) request.getAttribute("tickets");
    if (tickets == null) tickets = new java.util.ArrayList<Ticket>();
    String msg = (String) request.getAttribute("msg");
    SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>我的船票 - 轮渡码头</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="mobile">
<div class="phone">
    <div class="phone-head"><span class="ico ico-ticket"></span>我的船票</div>
    <div class="phone-body">
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= h(msg) %></p><% } %>
        <% if (tickets.isEmpty()) { %>
        <div class="card muted"><span class="ico ico-info"></span> 暂无可使用的船票，先去
            <a href="<%= ctx %>/passenger/schedules">查询班次</a>购票吧。</div>
        <% } %>

        <% for (Ticket t : tickets) {
            String qr = QrPayload.display(t.getQrCode(), t.getOrderNo(), t.getId());
            String qrSrc = qr.isEmpty() ? "" : ctx + "/ticket/qr?t=" + java.net.URLEncoder.encode(qr, "UTF-8");
            String status = t.getStatus() == null ? "已出票" : t.getStatus();
        %>
        <article class="e-ticket">
            <div class="e-ticket-head">
                <span><%= h(t.getRouteName()) %> · <%= h(t.getShipName()) %></span>
                <b><%= h(status) %></b>
            </div>
            <div class="e-ticket-route">
                <span><%= h(t.getStartPort()) %></span><i>→</i><span><%= h(t.getEndPort()) %></span>
            </div>
            <div class="e-ticket-meta">
                <div><span>发船时间</span><b><%= t.getDepartTime() == null ? "-" : fmt.format(t.getDepartTime()) %></b></div>
                <div><span>座位</span><b><%= h(t.getSeatNo()) %></b></div>
                <div><span>乘客</span><b><%= h(t.getPassengerName()) %></b></div>
                <div><span>票价</span><b>￥<%= t.getPrice() %></b></div>
            </div>
            <div class="e-ticket-qr">
                <% if (!qrSrc.isEmpty()) { %>
                <img class="qr-img" src="<%= qrSrc %>" width="148" height="148"
                     alt="船票二维码 <%= h(qr) %>">
                <% } %>
                <div class="qr-text">
                    <span>检票二维码</span>
                    <b><%= h(qr) %></b>
                    <small>请在检票台扫描二维码，或报订单号。系统会校验乘客、班次和检票时间。</small>
                </div>
            </div>
            <div class="e-ticket-foot">
                订单号 <b><%= h(t.getOrderNo()) %></b>
                <a href="<%= ctx %>/passenger/orders">查看订单</a>
            </div>
        </article>
        <% } %>
    </div>
    <%@ include file="/WEB-INF/includes/passenger-tabbar.jspf" %>
</div>
</body>
</html>
