<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Route,com.ferry.util.Page,com.ferry.util.SvgChartUtil,java.util.List,java.util.Map" %>
<%!
    private String h(Object value) {
        return com.ferry.util.HtmlUtil.escape(value);
    }
%>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    @SuppressWarnings("unchecked")
    Map<String,Object> ov = (Map<String,Object>) request.getAttribute("ov");
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> byRoute = (List<Map<String,Object>>) request.getAttribute("byRoute");
    @SuppressWarnings("unchecked")
    Page<Map<String, Object>> pageData =
            (Page<Map<String, Object>>) request.getAttribute("schedulePageData");
    if (pageData == null) pageData = Page.empty(1, 20);
    List<Map<String,Object>> bySchedule = pageData.getItems();
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> sellers = (List<Map<String,Object>>) request.getAttribute("sellers");
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> statusDist = (List<Map<String,Object>>) request.getAttribute("statusDist");
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> refundReasons = (List<Map<String,Object>>) request.getAttribute("refundReasons");
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> trend = (List<Map<String,Object>>) request.getAttribute("trend");
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> routeLoad = (List<Map<String,Object>>) request.getAttribute("routeLoad");
    @SuppressWarnings("unchecked")
    List<Map<String,Object>> timePeriods = (List<Map<String,Object>>) request.getAttribute("timePeriods");
    @SuppressWarnings("unchecked")
    List<Route> routes = (List<Route>) request.getAttribute("routes");
    if (ov == null) ov = new java.util.HashMap<String,Object>();
    if (byRoute == null) byRoute = new java.util.ArrayList<Map<String,Object>>();
    if (sellers == null) sellers = new java.util.ArrayList<Map<String,Object>>();
    if (statusDist == null) statusDist = new java.util.ArrayList<Map<String,Object>>();
    if (refundReasons == null) refundReasons = new java.util.ArrayList<Map<String,Object>>();
    if (trend == null) trend = new java.util.ArrayList<Map<String,Object>>();
    if (routeLoad == null) routeLoad = new java.util.ArrayList<Map<String,Object>>();
    if (timePeriods == null) timePeriods = new java.util.ArrayList<Map<String,Object>>();
    if (routes == null) routes = new java.util.ArrayList<Route>();
    String startDate = (String) request.getAttribute("startDate");
    String endDate = (String) request.getAttribute("endDate");
    String filterError = (String) request.getAttribute("filterError");
    Integer selectedRouteId = (Integer) request.getAttribute("routeId");
    String granularity = (String) request.getAttribute("granularity");
    if (granularity == null) granularity = "day";
    String exportUrl = (String) request.getAttribute("exportUrl");
    if (exportUrl == null) exportUrl = "stats?format=xlsx&startDate=&endDate=&routeId=";
    String pageUrl = (String) request.getAttribute("schedulePageUrl");
    if (pageUrl == null) pageUrl = "stats?page=";
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>统计报表 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-chart ico-sm"></span>经营分析</div>
        <h2>统计报表</h2>
        <p class="muted">数据由 SQL 聚合查询实时生成。日期采用半开区间，营收按订单创建时间、上座率按班次发船时间、退票原因按退款时间、检票业绩按检票时间统计。</p>

        <form class="form-row" method="get" action="${pageContext.request.contextPath}/admin/stats">
            <div><label>开始日期</label>
                <input type="date" name="startDate" value="<%= h(startDate) %>"></div>
            <div><label>结束日期（含当天）</label>
                <input type="date" name="endDate" value="<%= h(endDate) %>"></div>
            <div><label>航线</label>
                <select name="routeId">
                    <option value="">全部航线</option>
                    <% for (Route route : routes) {
                        boolean selected = selectedRouteId != null && selectedRouteId.intValue() == route.getId();
                    %>
                    <option value="<%= route.getId() %>" <%= selected ? "selected" : "" %>>
                        <%= h(route.getRouteName()) %>（<%= h(route.getStartPort()) %> → <%= h(route.getEndPort()) %>）
                    </option>
                    <% } %>
                </select>
            </div>
            <div><label>趋势粒度</label>
                <select name="granularity">
                    <option value="day" <%= "day".equals(granularity) ? "selected" : "" %>>按日</option>
                    <option value="week" <%= "week".equals(granularity) ? "selected" : "" %>>按周</option>
                    <option value="month" <%= "month".equals(granularity) ? "selected" : "" %>>按月</option>
                </select>
            </div>
            <div><button type="submit" class="btn-sm btn-add">应用筛选</button>
                <a class="btn-sm btn-secondary" href="${pageContext.request.contextPath}/admin/stats">重置</a>
                <a class="btn-sm btn-secondary" href="<%= h(exportUrl) %>">导出 Excel</a>
                <button type="button" class="btn-sm btn-secondary" onclick="window.print()">打印 / 另存 PDF</button></div>
        </form>
        <% if (filterError != null && !filterError.isEmpty()) { %>
        <p class="msg err"><%= h(filterError) %></p>
        <% } %>

        <div class="kpi-row" style="margin-top:18px">
            <div class="card kpi"><div class="muted">订单总数</div><div class="kpi-num"><%= h(ov.get("total_orders")) %></div></div>
            <div class="card kpi"><div class="muted">净营收</div><div class="kpi-num">￥<%= h(ov.get("total_income")) %></div></div>
            <div class="card kpi"><div class="muted">有效船票 / 已售座位</div><div class="kpi-num"><%= h(ov.get("sold_seats")) %></div></div>
            <div class="card kpi"><div class="muted">已检票订单（含已完成）</div><div class="kpi-num"><%= h(ov.get("checked_orders")) %></div></div>
            <div class="card kpi"><div class="muted">退票订单</div><div class="kpi-num"><%= h(ov.get("refunded_orders")) %></div></div>
            <div class="card kpi"><div class="muted">退款金额</div><div class="kpi-num">￥<%= h(ov.get("refund_amount")) %></div></div>
            <div class="card kpi"><div class="muted">加权平均上座率</div><div class="kpi-num"><%= h(ov.get("avg_load_rate")) %>%</div></div>
            <div class="card kpi"><div class="muted">退票率</div><div class="kpi-num"><%= h(ov.get("refund_rate")) %>%</div></div>
        </div>

        <div class="sec">
            <h3>售票趋势（<%= "week".equals(granularity) ? "按周" : "month".equals(granularity) ? "按月" : "按日" %>）</h3>
            <p class="muted">按下单时间分组；票量只统计该期间订单中的已支付/已检票船票，净营收已扣减退款。</p>
            <%= SvgChartUtil.lineChart(trend, "period", "ticket_count", "售票趋势折线图") %>
            <table class="data-table">
                <thead><tr><th>期间</th><th>成交订单</th><th>有效船票</th><th>净营收</th>
                    <th>退票单数</th><th>退款金额</th><th>退票率</th></tr></thead>
                <tbody>
                <% if (trend.isEmpty()) { %>
                <tr><td colspan="7" class="muted">所选条件下暂无趋势数据</td></tr>
                <% } %>
                <%
                    double maxTrendTickets = 1;
                    for (Map<String,Object> row : trend) {
                        try {
                            maxTrendTickets = Math.max(maxTrendTickets,
                                    Double.parseDouble(String.valueOf(row.get("ticket_count"))));
                        } catch (Exception ignored) {}
                    }
                    for (Map<String,Object> row : trend) {
                        double tickets = 0;
                        try { tickets = Double.parseDouble(String.valueOf(row.get("ticket_count"))); }
                        catch (Exception ignored) {}
                        double width = Math.min(100, tickets * 100 / maxTrendTickets);
                %>
                <tr><td><%= h(row.get("period")) %></td>
                    <td><%= h(row.get("order_count")) %></td>
                    <td><span class="rate-bar"><i style="width:<%= width %>%"></i></span> <%= h(row.get("ticket_count")) %></td>
                    <td>￥<%= h(row.get("income")) %></td>
                    <td><%= h(row.get("refunded_orders")) %></td>
                    <td>￥<%= h(row.get("refund_amount")) %></td>
                    <td><%= h(row.get("refund_rate")) %>%</td></tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="sec">
            <h3>航线平均上座率排名</h3>
            <p class="muted">按航线汇总班次座位数后计算加权上座率，避免不同船型等权平均造成偏差。</p>
            <%= SvgChartUtil.barChart(routeLoad, "route_name", "rate", "%", "航线上座率柱状图") %>
            <table class="data-table">
                <thead><tr><th>航线</th><th>港口</th><th>班次数</th><th>总座位</th>
                    <th>已售</th><th>加权上座率</th></tr></thead>
                <tbody>
                <% if (routeLoad.isEmpty()) { %>
                <tr><td colspan="6" class="muted">所选条件下暂无航线上座率数据</td></tr>
                <% } %>
                <% for (Map<String,Object> row : routeLoad) {
                    double rate = 0;
                    try { rate = Double.parseDouble(String.valueOf(row.get("rate"))); }
                    catch (Exception ignored) {}
                %>
                <tr><td><%= h(row.get("route_name")) %></td>
                    <td><%= h(row.get("start_port")) %> → <%= h(row.get("end_port")) %></td>
                    <td><%= h(row.get("schedule_count")) %></td>
                    <td><%= h(row.get("total_seats")) %></td>
                    <td><%= h(row.get("sold_seats")) %></td>
                    <td><span class="rate-bar"><i style="width:<%= Math.min(100, rate) %>%"></i></span> <%= h(row.get("rate")) %>%</td></tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="sec">
            <h3>早 / 午 / 晚时段上座率</h3>
            <p class="muted">按发船小时分组，晚班包含 18:00 至次日 04:59。</p>
            <%= SvgChartUtil.barChart(timePeriods, "period", "rate", "%", "时段上座率柱状图") %>
            <table class="data-table">
                <thead><tr><th>时段</th><th>班次数</th><th>总座位</th><th>已售</th><th>加权上座率</th></tr></thead>
                <tbody>
                <% if (timePeriods.isEmpty()) { %>
                <tr><td colspan="5" class="muted">所选条件下暂无时段数据</td></tr>
                <% } %>
                <% for (Map<String,Object> row : timePeriods) {
                    double rate = 0;
                    try { rate = Double.parseDouble(String.valueOf(row.get("rate"))); }
                    catch (Exception ignored) {}
                %>
                <tr><td><%= h(row.get("period")) %></td>
                    <td><%= h(row.get("schedule_count")) %></td>
                    <td><%= h(row.get("total_seats")) %></td>
                    <td><%= h(row.get("sold_seats")) %></td>
                    <td><span class="rate-bar"><i style="width:<%= Math.min(100, rate) %>%"></i></span> <%= h(row.get("rate")) %>%</td></tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="sec">
            <h3>按航线统计（GROUP BY + JOIN + SUM）</h3>
            <%= SvgChartUtil.barChart(byRoute, "route_name", "income", "元", "航线净营收柱状图") %>
            <table class="data-table">
                <thead><tr><th>航线</th><th>港口</th><th>成交订单</th><th>已检票订单</th>
                    <th>净营收</th><th>退款金额</th><th>有效船票</th><th>已检票（票）</th></tr></thead>
                <tbody>
                <% if (byRoute.isEmpty()) { %>
                <tr><td colspan="8" class="muted">所选条件下暂无航线数据</td></tr>
                <% } %>
                <% for (Map<String,Object> r : byRoute) { %>
                <tr><td><%= h(r.get("route_name")) %></td>
                    <td><%= h(r.get("start_port")) %> → <%= h(r.get("end_port")) %></td>
                    <td><%= h(r.get("order_count")) %></td><td><%= h(r.get("checked_orders")) %></td>
                    <td>￥<%= h(r.get("income")) %></td><td>￥<%= h(r.get("refund_amount")) %></td>
                    <td><%= h(r.get("sold")) %></td><td><%= h(r.get("checked")) %></td></tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="sec">
            <h3>各班次上座率与预警 <span class="muted" style="font-size:13px">共 <%= pageData.getTotal() %> 个班次</span></h3>
            <p class="muted">上座率低于 50% 的班次标红；未来 24 小时内低于 30% 标为“紧急”，48 小时内低于 60% 标为“关注”；已发船班次不触发时效预警。</p>
            <table class="data-table">
                <thead><tr><th>班次</th><th>航线</th><th>发船</th><th>状态</th><th>总座位</th>
                    <th>已售</th><th>上座率</th><th>已检票</th><th>净营收</th>
                    <th>退票单数</th><th>退款金额</th><th>预警</th></tr></thead>
                <tbody>
                <% if (bySchedule.isEmpty()) { %>
                <tr><td colspan="12" class="muted">所选条件下暂无班次数据</td></tr>
                <% } %>
                <% for (Map<String,Object> r : bySchedule) {
                    double rate = 0;
                    try { rate = Double.parseDouble(String.valueOf(r.get("rate"))); } catch (Exception ignored) {}
                    String level = String.valueOf(r.get("alert_level"));
                    String levelClass = "紧急".equals(level) ? "tag-bad"
                                      : "关注".equals(level) ? "tag-warn"
                                      : "正常".equals(level) ? "tag-ok" : "tag";
                %>
                <tr><td><%= h(r.get("schedule_id")) %></td><td><%= h(r.get("route_name")) %></td>
                    <td><%= h(r.get("depart_time")) %></td><td><%= h(r.get("status")) %></td>
                    <td><%= h(r.get("total_seats")) %></td><td><%= h(r.get("sold_seats")) %></td>
                    <td><span class="rate-bar<%= rate < 50 ? " rate-low" : "" %>"><i style="width:<%= rate %>%"></i></span>
                        <span style="<%= rate < 50 ? "color:#dc2626;font-weight:700" : "" %>"><%= h(r.get("rate")) %>%</span></td>
                    <td><%= h(r.get("checked")) %></td>
                    <td>￥<%= h(r.get("net_income")) %></td>
                    <td><%= h(r.get("refunded_orders")) %></td>
                    <td>￥<%= h(r.get("refund_amount")) %></td>
                    <td><span class="tag <%= levelClass %>"><%= h(level) %></span>
                        <% if (rate < 50 && !"已结束".equals(level)) { %><span class="tag tag-bad">低上座</span><% } %></td></tr>
                <% } %>
                </tbody>
            </table>
            <%@ include file="/WEB-INF/pagination.jspf" %>
        </div>

        <div class="sec">
            <h3>售票员业绩排名</h3>
            <p class="muted">成交订单与净销售额按订单创建时间统计；检票数为所选区间内该账号实际成功检票的票数。</p>
            <table class="data-table">
                <thead><tr><th>姓名</th><th>账号</th><th>成交订单</th><th>有效船票</th>
                    <th>净销售额</th><th>退款单数</th><th>退款金额</th><th>检票数</th><th>平均单额</th></tr></thead>
                <tbody>
                <% if (sellers.isEmpty()) { %>
                <tr><td colspan="9" class="muted">暂无售票员数据</td></tr>
                <% } %>
                <% for (Map<String,Object> r : sellers) { %>
                <tr><td><%= h(r.get("real_name")) %></td><td><%= h(r.get("username")) %></td>
                    <td><%= h(r.get("order_count")) %></td><td><%= h(r.get("ticket_count")) %></td>
                    <td>￥<%= h(r.get("total_amount")) %></td><td><%= h(r.get("refund_count")) %></td>
                    <td>￥<%= h(r.get("refund_amount")) %></td><td><%= h(r.get("checked_count")) %></td>
                    <td>￥<%= h(r.get("avg_amount")) %></td></tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="sec">
            <h3>退票原因分布（按退款时间筛选）</h3>
            <%= SvgChartUtil.barChart(refundReasons, "reason", "refund_count", "单", "退票原因柱状图") %>
            <table class="data-table">
                <thead><tr><th>退票原因</th><th>退票单数</th><th>原订单金额</th><th>实际退款</th></tr></thead>
                <tbody>
                <% if (refundReasons.isEmpty()) { %>
                <tr><td colspan="4" class="muted">所选条件下暂无退票记录</td></tr>
                <% } %>
                <% for (Map<String,Object> r : refundReasons) { %>
                <tr><td><%= h(r.get("reason")) %></td><td><%= h(r.get("refund_count")) %></td>
                    <td>￥<%= h(r.get("refunded_total")) %></td><td>￥<%= h(r.get("refund_amount")) %></td></tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="sec">
            <h3>订单状态分布（CASE WHEN 分类统计）</h3>
            <table class="data-table">
                <thead><tr><th>合计</th><th>待支付</th><th>已支付</th><th>已检票</th>
                    <th>已完成</th><th>已退票</th><th>已取消</th></tr></thead>
                <tbody>
                <% for (Map<String,Object> r : statusDist) { %>
                <tr><td><%= h(r.get("total")) %></td><td><%= h(r.get("pending")) %></td>
                    <td><%= h(r.get("paid")) %></td><td><%= h(r.get("checked")) %></td>
                    <td><%= h(r.get("completed")) %></td><td><%= h(r.get("refunded")) %></td>
                    <td><%= h(r.get("cancelled")) %></td></tr>
                <% } %>
                </tbody>
            </table>
        </div>
    </main>
</div>
</body>
</html>
