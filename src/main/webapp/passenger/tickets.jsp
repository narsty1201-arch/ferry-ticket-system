<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Ticket,com.ferry.util.QrPayload,java.util.List,java.text.SimpleDateFormat" %>
<%!
    private static String h(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String statusClass(String status) {
        if ("待检票".equals(status)) return "status-pending";
        if ("已检票".equals(status)) return "status-checked";
        if ("已退票".equals(status)) return "status-refunded";
        if ("已过期".equals(status)) return "status-expired";
        if ("已取消".equals(status)) return "status-cancelled";
        if ("待支付".equals(status)) return "status-unpaid";
        return "status-other";
    }

    private static String statusHint(String status) {
        if ("已检票".equals(status)) return "该票已完成检票，二维码不可重复使用。";
        if ("已退票".equals(status)) return "票款已按规则退回，该票不可用于检票。";
        if ("已过期".equals(status)) return "班次已发船，该票已过期，不可用于检票。";
        if ("已取消".equals(status)) return "订单已取消，该票不可用于检票。";
        if ("待支付".equals(status)) return "订单尚未支付，请先完成支付后再检票。";
        return "该票当前不可用于检票。";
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
        <div class="card muted"><span class="ico ico-info"></span> 暂无船票记录，先去
            <a href="<%= ctx %>/passenger/schedules">查询班次</a>购票吧。</div>
        <% } %>

        <% for (Ticket t : tickets) {
            String status = t.getDisplayStatus() == null ? "已出票" : t.getDisplayStatus();
            boolean canCheckIn = "待检票".equals(status);
            String qr = canCheckIn ? QrPayload.display(t.getQrCode(), t.getOrderNo(), t.getId()) : "";
            String qrSrc = qr.isEmpty() ? "" : ctx + "/ticket/qr?t=" + java.net.URLEncoder.encode(qr, "UTF-8");
        %>
        <article class="e-ticket" data-ticket-id="<%= t.getId() %>">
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
                <div><span>票价</span><b>￥<%= t.getPrice() %></b></div>
            </div>
            <% if (canCheckIn) { %>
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
            <% } else { %>
            <div class="e-ticket-state-note">
                <span>该票不可检票</span>
                <b><%= h(status) %></b>
                <small><%= h(statusHint(status)) %></small>
            </div>
            <% } %>
            <div class="e-ticket-foot">
                <span class="e-ticket-order">订单号 <b><%= h(t.getOrderNo()) %></b></span>
                <span class="e-ticket-actions">
                    <button type="button" class="btn-sm btn-secondary ticket-print"
                            data-print-ticket="<%= t.getId() %>">打印船票</button>
                    <a href="<%= ctx %>/passenger/orders">查看订单</a>
                </span>
            </div>
        </article>
        <% } %>
    </div>
    <%@ include file="/WEB-INF/includes/passenger-tabbar.jspf" %>
</div>
<script>
(function () {
    function clearPrintTarget() {
        var current = document.querySelector('.e-ticket.print-target');
        if (current) current.classList.remove('print-target');
        document.body.classList.remove('print-one');
    }

    var buttons = document.querySelectorAll('[data-print-ticket]');
    for (var i = 0; i < buttons.length; i++) {
        buttons[i].addEventListener('click', function () {
            clearPrintTarget();
            var ticket = this.closest('.e-ticket');
            if (!ticket) return;
            ticket.classList.add('print-target');
            document.body.classList.add('print-one');
            window.print();
        });
    }
    window.addEventListener('afterprint', clearPrintTarget);
})();
</script>
</body>
</html>
