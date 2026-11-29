<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Order,com.ferry.entity.Ticket,com.ferry.util.HtmlUtil,com.ferry.util.PrivacyUtil,com.ferry.util.TicketQrPolicy,java.util.List,java.text.SimpleDateFormat" %>
<%!
    private static String h(Object value) {
        return HtmlUtil.escape(value);
    }

    private static String ticketStatusClass(String status) {
        if ("待检票".equals(status)) return "status-pending";
        if ("已检票".equals(status)) return "status-checked";
        if ("已退票".equals(status)) return "status-refunded";
        if ("已过期".equals(status)) return "status-expired";
        if ("已取消".equals(status)) return "status-cancelled";
        if ("待支付".equals(status)) return "status-unpaid";
        return "status-other";
    }

    private static String ticketStatusHint(String status) {
        if ("已检票".equals(status)) return "该票已完成检票，二维码不可重复使用。";
        if ("已退票".equals(status)) return "票款已按规则退回，该票不可用于检票。";
        if ("已过期".equals(status)) return "班次已发船，该票已过期，不可用于检票。";
        if ("已取消".equals(status)) return "订单已取消，该票不可用于检票。";
        if ("待支付".equals(status)) return "订单尚未支付，完成支付后才会生成有效二维码。";
        return "该票当前不可用于检票。";
    }
%>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    Order order = (Order) request.getAttribute("order");
    if (order == null) {
        response.sendRedirect(request.getContextPath() + "/passenger/orders");
        return;
    }
    List<Ticket> tickets = order.getTickets();
    @SuppressWarnings("unchecked")
    List<String> changeInfos = (List<String>) request.getAttribute("changeInfos");
    @SuppressWarnings("unchecked")
    List<String> paymentLogs = (List<String>) request.getAttribute("paymentLogs");
    if (changeInfos == null) changeInfos = new java.util.ArrayList<String>();
    if (paymentLogs == null) paymentLogs = new java.util.ArrayList<String>();
    String ctx = request.getContextPath();
    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    SimpleDateFormat dayFmt = new SimpleDateFormat("yyyy-MM-dd");
    String startPort = order.getStartPort();
    String endPort = order.getEndPort();
    if (!tickets.isEmpty()) {
        if (startPort == null) startPort = tickets.get(0).getStartPort();
        if (endPort == null) endPort = tickets.get(0).getEndPort();
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>订单详情 - 轮渡码头</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="mobile order-detail-page">
<div class="phone">
    <div class="phone-head"><span class="ico ico-orders"></span>订单详情</div>
    <div class="phone-body">
        <div class="detail-toolbar">
            <a class="btn-sm btn-secondary" href="<%= ctx %>/passenger/orders">返回我的订单</a>
            <button type="button" class="btn-sm btn-add" onclick="window.print()">打印本订单船票</button>
        </div>

        <div class="order order-detail-summary">
            <div class="no">订单号 <%= h(order.getOrderNo()) %>
                <span class="st <%= "已支付".equals(order.getStatus())
                        || "已检票".equals(order.getStatus())
                        || "已完成".equals(order.getStatus()) ? "paid"
                        : (order.getStatus() != null && order.getStatus().contains("退")) ? "cancel" : "" %>">
                    <%= h(order.getStatus()) %>
                </span>
            </div>
            <div class="order-title"><%= h(order.getRouteName()) %>　<%= h(order.getShipName()) %></div>
            <div class="e-ticket-route">
                <span><%= h(startPort) %></span><i>→</i><span><%= h(endPort) %></span>
            </div>
            <div class="muted">发船时间 <%= order.getDepartTime() == null ? "-"
                    : fmt.format(order.getDepartTime()) %>　共 <%= tickets.size() %> 张票</div>
            <div class="muted">下单时间 <%= order.getCreateTime() == null ? "-"
                    : fmt.format(order.getCreateTime()) %>
                <% if (order.getPayTime() != null) { %>　支付时间 <%= fmt.format(order.getPayTime()) %><% } %></div>
            <div class="amount">订单金额 ￥<%= h(order.getTotalAmount()) %>
                <% if (order.getRefundAmount() != null) { %>
                　<span class="refund">实退 ￥<%= h(order.getRefundAmount()) %></span>
                <% } %>
            </div>
            <% if (order.getRefundReason() != null) { %>
            <div class="muted">退款原因：<%= h(order.getRefundReason()) %></div>
            <% } %>
            <% if (order.getRefundEta() != null) { %>
            <div class="muted">预计到账：<b><%= dayFmt.format(order.getRefundEta()) %> 前</b></div>
            <% } %>
            <% if (!changeInfos.isEmpty()) { %>
            <div class="note warn">
                <b>改签记录</b>
                <% for (String info : changeInfos) { %><div><%= h(info) %></div><% } %>
            </div>
            <% } %>
            <% if (!paymentLogs.isEmpty()) { %>
            <div class="note">
                <b>资金流水</b>
                <% for (String log : paymentLogs) { %><div><%= h(log) %></div><% } %>
            </div>
            <% } %>
        </div>

        <h3 class="detail-section-title">船票与检票二维码</h3>
        <% if (tickets.isEmpty()) { %>
        <div class="card muted">该订单没有船票记录。</div>
        <% } %>
        <% for (Ticket t : tickets) {
            String status = t.getDisplayStatus() == null ? "已出票" : t.getDisplayStatus();
            boolean canCheckIn = TicketQrPolicy.canShow(order.getStatus(), t.getStatus(),
                    t.getScheduleStatus(), t.getDepartTime(), new java.util.Date());
            String stateHint = ticketStatusHint(status);
            if (!canCheckIn && "待检票".equals(status)) {
                stateHint = "订单当前状态为“" + order.getStatus() + "”，检票二维码不可查看。";
            }
            String qrSrc = ctx + "/ticket/qr?ticketId=" + t.getId();
        %>
        <article class="e-ticket">
            <div class="e-ticket-head">
                <span><%= h(t.getRouteName()) %> · <%= h(t.getShipName()) %></span>
                <b class="<%= ticketStatusClass(status) %>"><%= h(status) %></b>
            </div>
            <div class="e-ticket-route">
                <span><%= h(t.getStartPort()) %></span><i>→</i><span><%= h(t.getEndPort()) %></span>
            </div>
            <div class="e-ticket-meta">
                <div><span>发船时间</span><b><%= t.getDepartTime() == null ? "-"
                        : fmt.format(t.getDepartTime()) %></b></div>
                <div><span>座位</span><b><%= h(t.getSeatNo()) %></b></div>
                <div><span>乘客</span><b><%= h(t.getPassengerName()) %></b></div>
                <div><span>票价</span><b>￥<%= h(t.getPrice()) %></b></div>
            </div>
            <div class="e-ticket-meta">
                <div><span>证件</span><b><%= h(PrivacyUtil.maskIdCard(t.getIdCard())) %></b></div>
                <div><span>手机号</span><b><%= h(PrivacyUtil.maskPhone(t.getPassengerPhone())) %></b></div>
                <div><span>订单号</span><b><%= h(t.getOrderNo()) %></b></div>
                <div><span>船票编号</span><b><%= t.getId() %></b></div>
            </div>
            <% if (canCheckIn) { %>
            <div class="e-ticket-qr">
                <img class="qr-img" src="<%= qrSrc %>" width="148" height="148"
                     alt="船票检票二维码">
                <div class="qr-text">
                    <span>检票二维码</span>
                    <b>请向检票员出示此二维码</b>
                    <small>每个二维码对应一张实名船票，仅限本订单使用。发船前 60 分钟至发船后 10 分钟内有效，成功检票后二维码自动失效。</small>
                </div>
            </div>
            <% } else { %>
            <div class="e-ticket-state-note">
                <span>该票不可检票</span>
                <b><%= h(status) %></b>
                <small><%= h(stateHint) %></small>
            </div>
            <% } %>
            <div class="e-ticket-foot">
                <span class="e-ticket-order">订单号 <b><%= h(t.getOrderNo()) %></b></span>
                <span>请携带有效身份证件按座位乘船</span>
            </div>
        </article>
        <% } %>
    </div>
    <%@ include file="/WEB-INF/includes/passenger-tabbar.jspf" %>
</div>
</body>
</html>
