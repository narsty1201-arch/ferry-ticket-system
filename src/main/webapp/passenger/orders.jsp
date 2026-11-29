<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Order,com.ferry.entity.Ticket,com.ferry.util.HtmlUtil,com.ferry.util.Page,com.ferry.util.TicketQrPolicy,java.util.List,java.text.SimpleDateFormat" %>
<%!
    private static String h(Object value) {
        return HtmlUtil.escape(value);
    }
%>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Page<Order> pageData = (Page<Order>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 10);
    List<Order> orders = pageData.getItems();
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "orders?page=";
    String filterStatus = (String) request.getAttribute("status");
    if (filterStatus == null) filterStatus = "all";
    String keyword = (String) request.getAttribute("keyword");
    if (keyword == null) keyword = "";
    @SuppressWarnings("unchecked")
    List<String> changeOptions = (List<String>) request.getAttribute("changeOptions");
    if (changeOptions == null) changeOptions = new java.util.ArrayList<String>();
    String msg = (String) request.getAttribute("msg");
    java.util.Map<Integer, java.util.List<String>> changeInfos =
        (java.util.Map<Integer, java.util.List<String>>) request.getAttribute("changeInfos");
    if (changeInfos == null) changeInfos = new java.util.HashMap<Integer, java.util.List<String>>();
    java.util.Map<Integer, java.util.List<String>> paymentLogs =
        (java.util.Map<Integer, java.util.List<String>>) request.getAttribute("paymentLogs");
    if (paymentLogs == null) paymentLogs = new java.util.HashMap<Integer, java.util.List<String>>();
    SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>我的订单 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="mobile">
<div class="phone">
    <div class="phone-head"><span class="ico ico-orders"></span>我的订单</div>
    <div class="phone-body">
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= h(msg) %></p><% } %>
        <form class="form-row" method="get" action="orders">
            <div><label>订单状态</label>
                <select name="status">
                    <%
                        String[] statuses = {"all","待支付","已支付","已检票","已完成","已取消","已退票"};
                        for (String s : statuses) {
                            String label = "all".equals(s) ? "全部" : s;
                    %>
                    <option value="<%= s %>" <%= s.equals(filterStatus) ? "selected" : "" %>><%= label %></option>
                    <% } %>
                </select>
            </div>
            <div><label>关键字（订单号 / 航线 / 船舶 / 乘船人）</label>
                <input name="keyword" value="<%= h(keyword) %>" placeholder="如 FD2026..."></div>
            <div><button type="submit" class="btn-primary">查询</button></div>
            <div><a class="btn-sm btn-secondary" href="${pageContext.request.contextPath}/passenger/orders">重置</a></div>
        </form>
        <div class="muted" style="margin-bottom:8px">共 <%= pageData.getTotal() %> 条订单</div>
        <% if (orders.isEmpty()) { %><div class="card muted"><span class="ico ico-info"></span> 暂无订单，快去<a href="${pageContext.request.contextPath}/passenger/schedules">查询班次</a>购票吧。</div><% } %>

        <% for (Order o : orders) {
            String st = o.getStatus();
            String cls = "已支付".equals(st)||"已检票".equals(st)||"已完成".equals(st) ? "paid"
                       : (st.contains("取消")||st.contains("退票")) ? "cancel" : "";
            int lockRemain = Math.max(0, Math.min(300, o.getLockRemainSeconds()));
            String lockText = String.format("%02d:%02d", lockRemain / 60, lockRemain % 60);
            boolean hasQrTicket = false;
            for (Ticket ticket : o.getTickets()) {
                if (TicketQrPolicy.canShow(st, ticket.getStatus(), ticket.getScheduleStatus(),
                        ticket.getDepartTime(), new java.util.Date())) {
                    hasQrTicket = true;
                    break;
                }
            }
            String qrStateHint = null;
            if (!hasQrTicket) {
                if ("待支付".equals(st)) {
                    qrStateHint = "支付成功后即可查看检票二维码";
                } else if (st.contains("退票")) {
                    qrStateHint = "已退票，检票二维码已失效";
                } else if ("已完成".equals(st)) {
                    qrStateHint = "订单已完成，检票二维码已失效";
                } else if ("已检票".equals(st)) {
                    qrStateHint = "已检票，检票二维码已失效";
                } else if (st.contains("取消")) {
                    qrStateHint = "订单已取消，检票二维码已失效";
                } else if ("已支付".equals(st)) {
                    qrStateHint = "班次已发船，检票二维码已失效";
                }
            }
        %>
        <div class="order">
            <div class="no">订单号 <%= h(o.getOrderNo()) %> <span class="st <%= cls %>"><%= h(st) %></span></div>
            <% java.util.List<String> infos = changeInfos.get(o.getId());
               if (infos != null && !infos.isEmpty()) { %>
            <div class="note warn">
                <b><span class="ico ico-refresh ico-sm"></span>已改签 <%= infos.size() %> 次</b>
                <% for (String info : infos) { %><div style="margin-top:3px"><%= h(info) %></div><% } %>
            </div>
            <% } %>
            <div class="order-title"><%= h(o.getRouteName()) %>　<%= h(o.getShipName()) %></div>
            <div class="muted">发船 <%= fmt.format(o.getDepartTime()) %>　座位 <%= o.getSeatNo()==null?"-":h(o.getSeatNo()) %>　共 <%= o.getTicketCount() %> 张</div>
            <% if (o.getTicketCount() > 0) { %>
            <div class="ticket-lines">
                <% for (Ticket t : o.getTickets()) { %>
                <div><span class="muted"><%= t.getSeatNo() == null ? "-" : h(t.getSeatNo()) %> 座</span>
                    <%= t.getPassengerName() == null ? "-" : h(t.getPassengerName()) %>
                    <span class="muted">（<%= h(t.getStatus()) %>）</span></div>
                <% } %>
            </div>
            <% } %>
            <div class="amount">金额 ￥<%= o.getTotalAmount() %>
                <% if (o.getRefundAmount() != null) { %>　<span class="refund">实退 ￥<%= o.getRefundAmount() %></span><% } %>
            </div>
            <% if (o.getRefundReason() != null) { %><div class="muted">退款原因：<%= h(o.getRefundReason()) %></div><% } %>
            <% if (o.getRefundEta() != null) { %><div class="muted eta">预计到账：<b><%= new java.text.SimpleDateFormat("yyyy-MM-dd").format(o.getRefundEta()) %> 前</b>（3个工作日，以银行实际到账为准）</div><% } %>
            <% java.util.List<String> logs = paymentLogs.get(o.getId());
               if (logs != null && !logs.isEmpty()) { %>
            <div class="note">
                <b><span class="ico ico-money ico-sm"></span>资金流水</b>
                <% for (String log : logs) { %><div style="margin-top:3px"><%= h(log) %></div><% } %>
            </div>
            <% } %>

            <% if ("待支付".equals(st)) { %>
            <div class="pay-panel<%= lockRemain <= 0 ? " expired" : "" %>" data-remain="<%= lockRemain %>">
                <div class="pay-timer">
                    <span>支付剩余</span>
                    <b class="pay-countdown"><%= lockText %></b>
                </div>
                <div class="pay-actions">
                    <form method="post" action="${pageContext.request.contextPath}/book"
                          onsubmit="return confirm('取消后座位立即释放，确定取消订单吗？')">
                        <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                        <input type="hidden" name="action" value="cancel">
                        <input type="hidden" name="orderId" value="<%= o.getId() %>">
                        <button class="op-cancel">取消订单</button>
                    </form>
                    <form method="post" action="${pageContext.request.contextPath}/book">
                        <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                        <input type="hidden" name="action" value="pay">
                        <input type="hidden" name="orderId" value="<%= o.getId() %>">
                        <button class="op-pay">立即支付</button>
                    </form>
                </div>
            </div>
            <% } %>
            <% if ("已支付".equals(st)) { %>
            <div class="ops">
                <form method="post" action="${pageContext.request.contextPath}/book" onsubmit="return confirm('确定退票？将按规则扣手续费')">
                    <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                    <input type="hidden" name="action" value="refund"><input type="hidden" name="orderId" value="<%= o.getId() %>">
                    <input type="text" name="reason" placeholder="退票原因" size="8">
                    <button class="op-refund">退票</button>
                </form>
            </div>
            <% } %>

            <%
                boolean canChange = "已支付".equals(st) && o.getTicketCount() <= 1 && o.getDepartTime() != null
                        && o.getDepartTime().after(new java.util.Date());
                java.util.List<String> validChanges = new java.util.ArrayList<String>();
                if (canChange) {
                    for (String opt : changeOptions) {
                        String[] parts = opt.split("\\|", 4);
                        if (parts.length == 4
                                && (Long.parseLong(parts[0]) == o.getScheduleId()
                                    || Long.parseLong(parts[2]) > o.getDepartTime().getTime())) {
                            validChanges.add(opt);
                        }
                    }
                }
            %>
            <% if (!validChanges.isEmpty()) { %>
            <form method="post" action="${pageContext.request.contextPath}/book" class="change-form"
                  onsubmit="return confirm('确定改签？')">
                <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                <input type="hidden" name="action" value="change"><input type="hidden" name="orderId" value="<%= o.getId() %>">
                <select name="changeTarget">
                    <% for (String opt : validChanges) {
                        String[] parts = opt.split("\\|", 4); %>
                    <option value="<%= h(parts[0]) %>|<%= h(parts[1]) %>"><%= h(parts[3]) %></option>
                    <% } %>
                </select>
                <input type="text" name="reason" placeholder="改签原因(选填)" size="10">
                <button class="op-pay">改签</button>
                <div class="hint-small">可换同班次其他座位，或改到发船时间更晚的未截止班次</div>
            </form>
            <% } %>
            <div class="ops qr-ops">
                <% if (hasQrTicket) { %>
                <a class="btn-qr"
                   href="${pageContext.request.contextPath}/passenger/orders/detail?id=<%= o.getId() %>">
                    <span class="ico ico-ticket" aria-hidden="true"></span>
                    <span>查看检票二维码</span>
                </a>
                <a class="qr-more"
                   href="${pageContext.request.contextPath}/passenger/orders/detail?id=<%= o.getId() %>">订单详情</a>
                <% } else { %>
                <% if (qrStateHint != null) { %>
                <span class="qr-state"><span class="ico ico-info ico-sm" aria-hidden="true"></span><%= h(qrStateHint) %></span>
                <% } %>
                <a class="btn-sm btn-secondary"
                   href="${pageContext.request.contextPath}/passenger/orders/detail?id=<%= o.getId() %>">查看详情</a>
                <% } %>
            </div>
        </div>
        <% } %>
        <%@ include file="/WEB-INF/pagination.jspf" %>
    </div>
    <%@ include file="/WEB-INF/includes/passenger-tabbar.jspf" %>
</div>
<script src="${pageContext.request.contextPath}/js/order-timer.js"></script>
</body>
</html>
