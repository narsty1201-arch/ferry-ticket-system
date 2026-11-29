<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Order,com.ferry.util.Page,com.ferry.util.HtmlUtil,java.util.List,java.text.SimpleDateFormat" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Page<Order> pageData = (Page<Order>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 10);
    List<Order> orders = pageData.getItems();
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "orders?page=";
    java.util.Map<Integer, java.util.List<String>> paymentLogs =
        (java.util.Map<Integer, java.util.List<String>>) request.getAttribute("paymentLogs");
    if (paymentLogs == null) paymentLogs = new java.util.HashMap<Integer, java.util.List<String>>();
    String st = (String) request.getAttribute("status"); if (st == null) st = "all";
    String keyword = (String) request.getAttribute("keyword"); if (keyword == null) keyword = "";
    String departDate = (String) request.getAttribute("departDate"); if (departDate == null) departDate = "";
    Integer scheduleId = (Integer) request.getAttribute("scheduleId");
    String filterError = (String) request.getAttribute("filterError");
    String msg = (String) request.getAttribute("msg");
    String exportUrl = (String) request.getAttribute("exportUrl");
    if (exportUrl == null) exportUrl = "orders?format=xlsx&status=all&keyword=&departDate=&scheduleId=";
    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>订单管理 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-orders ico-sm"></span>交易管理</div>
        <h2>订单管理</h2>
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= HtmlUtil.escape(msg) %></p><% } %>
        <% if (filterError != null && !filterError.isEmpty()) { %><p class="msg err"><%= HtmlUtil.escape(filterError) %></p><% } %>

        <form class="form-row" method="get" action="orders">
            <div><label>订单状态</label>
                <select name="status">
                    <%
                        String[] statuses = {"all","待支付","已支付","已检票","已完成","已取消","已退票"};
                        for (String s : statuses) {
                            String label = "all".equals(s) ? "全部" : s;
                    %>
                    <option value="<%= s %>" <%= s.equals(st) ? "selected" : "" %>><%= label %></option>
                    <% } %>
                </select>
            </div>
            <div><label>发船日期</label>
                <input type="date" name="departDate" value="<%= HtmlUtil.escape(departDate) %>"></div>
            <div><label>班次ID</label>
                <input type="number" min="1" name="scheduleId"
                       value="<%= scheduleId == null ? "" : scheduleId %>" placeholder="可选"></div>
            <div><label>关键字（订单号 / 乘客姓名 / 登录账号 / 手机号）</label>
                <input name="keyword" value="<%= HtmlUtil.escape(keyword) %>" placeholder="如 FD2026..."></div>
            <div><button type="submit" class="btn-sm btn-add">查询</button></div>
            <div><a class="btn-sm btn-secondary"
                    href="<%= com.ferry.util.HtmlUtil.escape(exportUrl) %>">导出 Excel</a></div>
        </form>

        <table class="data-table">
            <thead>
            <tr><th>订单号</th><th>乘客</th><th>航线 / 班次</th><th>座位</th><th>金额</th>
                <th>状态</th><th>下单时间</th><th>操作</th></tr>
            </thead>
            <tbody>
            <% for (Order o : orders) {
                String cls = "已支付".equals(o.getStatus()) || "已检票".equals(o.getStatus()) || "已完成".equals(o.getStatus()) ? "tag-paid"
                           : "待支付".equals(o.getStatus()) ? "tag-warn"
                           : "已取消".equals(o.getStatus()) || "已退票".equals(o.getStatus()) ? "tag-bad" : "";
            %>
                <tr>
                    <td><%= HtmlUtil.escape(o.getOrderNo()) %></td>
                    <td><%= o.getPassengerName() == null ? "-" : HtmlUtil.escape(o.getPassengerName()) %></td>
                    <td><%= o.getRouteName() == null ? "-" : HtmlUtil.escape(o.getRouteName()) %><br>
                        <span class="muted"><%= o.getDepartTime() == null ? "" : fmt.format(o.getDepartTime()) %> · <%= o.getShipName() == null ? "" : HtmlUtil.escape(o.getShipName()) %></span></td>
                    <td><%= o.getSeatNo() == null ? "-" : HtmlUtil.escape(o.getSeatNo()) %></td>
                    <td>￥<%= HtmlUtil.escape(o.getTotalAmount()) %></td>
                    <td><span class="tag <%= cls %>"><%= HtmlUtil.escape(o.getStatus()) %></span></td>
                    <td><%= o.getCreateTime() == null ? "" : fmt.format(o.getCreateTime()) %></td>
                    <td><button type="button" class="btn-sm btn-add" onclick="toggleDetail(<%= o.getId() %>)">详情</button></td>
                </tr>
                <tr class="detail" id="detail-<%= o.getId() %>" style="display:none">
                    <td colspan="8">
                        班次ID：<%= o.getScheduleId() %>　乘客账号：<%= o.getPassengerId() == null ? "未注册乘客" : o.getPassengerId() %>　售票员ID：<%= o.getSellerId() == null ? "-" : o.getSellerId() %><br>
                        支付时间：<%= o.getPayTime() == null ? "-" : fmt.format(o.getPayTime()) %>　取消时间：<%= o.getCancelTime() == null ? "-" : fmt.format(o.getCancelTime()) %><br>
                        退款金额：<%= o.getRefundAmount() == null ? "-" : "￥" + HtmlUtil.escape(o.getRefundAmount()) %>　退款原因：<%= o.getRefundReason() == null ? "-" : HtmlUtil.escape(o.getRefundReason()) %>　退款时间：<%= o.getRefundTime() == null ? "-" : fmt.format(o.getRefundTime()) %><br>
                        预计到账：<%= o.getRefundEta() == null ? "-" : new java.text.SimpleDateFormat("yyyy-MM-dd").format(o.getRefundEta()) + " 前（3个工作日）" %><br>
                        <% if ("已支付".equals(o.getStatus()) || "已检票".equals(o.getStatus())
                                || "已完成".equals(o.getStatus())) { %>
                        <a class="btn-sm btn-secondary"
                           href="<%= request.getContextPath() %>/seller/tickets?orderId=<%= o.getId() %>">打印船票</a>
                        <% } %>
                        <% java.util.List<String> logs = paymentLogs.get(o.getId());
                           if (logs != null && !logs.isEmpty()) { %>
                        资金流水：<% for (String log : logs) { %><br>　· <%= HtmlUtil.escape(log) %><% } %><% } %>
                    </td>
                </tr>
            <% } %>
            </tbody>
        </table>
        <%@ include file="/WEB-INF/pagination.jspf" %>
        <p class="muted">退款金额 / 原因 / 时间来自订单表留痕字段（任务书要求）。</p>
    </main>
</div>
<script>
    function toggleDetail(id) {
        var row = document.getElementById('detail-' + id);
        row.style.display = (row.style.display === 'none') ? '' : 'none';
    }
</script>
</body>
</html>
