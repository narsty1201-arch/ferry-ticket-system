<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Order,com.ferry.entity.Ticket,com.ferry.util.HtmlUtil,com.ferry.util.PrivacyUtil,com.ferry.util.QrPayload,java.util.List,java.text.SimpleDateFormat" %>
<%!
    private static String h(Object value) {
        return HtmlUtil.escape(value);
    }

    private static String statusClass(String status) {
        if ("待检票".equals(status)) return "status-pending";
        if ("已检票".equals(status)) return "status-checked";
        if ("已退票".equals(status)) return "status-refunded";
        if ("已过期".equals(status)) return "status-expired";
        if ("已取消".equals(status)) return "status-cancelled";
        return "status-other";
    }
%>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    Order order = (Order) request.getAttribute("order");
    @SuppressWarnings("unchecked")
    List<Ticket> tickets = (List<Ticket>) request.getAttribute("tickets");
    if (order == null || tickets == null) {
        response.sendRedirect(request.getContextPath() + "/seller/orders");
        return;
    }
    String ctx = request.getContextPath();
    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>出票打印 - 轮渡码头</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="desk ticket-print-page">
<main class="print-wrap">
    <div class="print-toolbar">
        <div>
            <a class="btn-sm btn-secondary" href="<%= ctx %>/seller/orders">返回销售订单</a>
            <a class="btn-sm btn-secondary" href="<%= ctx %>/seller/checkin">去检票</a>
        </div>
        <button type="button" class="btn-sm btn-add" onclick="window.print()">打印全部船票</button>
    </div>
    <div class="print-heading">
        <h2>轮渡码头客运船票</h2>
        <p>订单号 <b><%= h(order.getOrderNo()) %></b>　共 <%= tickets.size() %> 张</p>
    </div>
    <% for (Ticket t : tickets) {
        String status = t.getDisplayStatus() == null ? "已出票" : t.getDisplayStatus();
        boolean canCheckIn = "待检票".equals(status);
        String qr = canCheckIn ? QrPayload.display(t.getQrCode(), t.getOrderNo(), t.getId()) : "";
        String qrSrc = qr.isEmpty() ? "" : ctx + "/ticket/qr?t=" + java.net.URLEncoder.encode(qr, "UTF-8");
    %>
    <article class="e-ticket">
        <div class="e-ticket-head">
            <span><%= h(t.getRouteName()) %> · <%= h(t.getShipName()) %></span>
            <b class="<%= statusClass(status) %>"><%= h(status) %></b>
        </div>
        <div class="e-ticket-route">
            <span><%= h(t.getStartPort()) %></span><i>→</i><span><%= h(t.getEndPort()) %></span>
        </div>
        <div class="e-ticket-meta">
            <div><span>发船时间</span><b><%= t.getDepartTime() == null ? "-" : fmt.format(t.getDepartTime()) %></b></div>
            <div><span>座位</span><b><%= h(t.getSeatNo()) %></b></div>
            <div><span>乘客</span><b><%= h(t.getPassengerName()) %></b></div>
            <div><span>票价</span><b>￥<%= h(t.getPrice()) %></b></div>
        </div>
        <div class="e-ticket-meta">
            <div><span>船票ID</span><b><%= t.getId() %></b></div>
            <div><span>证件</span><b><%= h(PrivacyUtil.maskIdCard(t.getIdCard())) %></b></div>
            <div><span>订单</span><b><%= h(t.getOrderNo()) %></b></div>
            <div><span>打印时间</span><b><%= fmt.format(new java.util.Date()) %></b></div>
        </div>
        <% if (canCheckIn && !qrSrc.isEmpty()) { %>
        <div class="e-ticket-qr">
            <img class="qr-img" src="<%= qrSrc %>" width="148" height="148"
                 alt="船票二维码 <%= h(qr) %>">
            <div class="qr-text">
                <span>检票二维码</span>
                <b><%= h(qr) %></b>
                <small>请在发船前 60 分钟至发船后 10 分钟内到检票台使用。每张票只能成功检票一次。</small>
            </div>
        </div>
        <% } else { %>
        <div class="e-ticket-state-note">
            <span>当前状态</span>
            <b><%= h(status) %></b>
            <small><%= canCheckIn ? "该票可正常检票。" : "该票已检票或已失效，二维码不再展示。" %></small>
        </div>
        <% } %>
        <div class="e-ticket-foot">
            <span class="e-ticket-order">票号 <b><%= h(t.getQrCode()) %></b></span>
            <span>请携带有效身份证件按座位乘船</span>
        </div>
    </article>
    <% } %>
</main>
</body>
</html>
