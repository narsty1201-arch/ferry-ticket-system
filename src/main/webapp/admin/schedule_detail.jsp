<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Schedule,com.ferry.entity.SeatCell,com.ferry.util.HtmlUtil,java.util.ArrayList,java.util.LinkedHashMap,java.util.List,java.util.Map,java.text.DecimalFormat,java.text.SimpleDateFormat" %>
<%!
    private static String h(Object value) {
        return HtmlUtil.escape(value);
    }
%>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Schedule s = (Schedule) request.getAttribute("sched");
    if (s == null) { response.sendRedirect(request.getContextPath() + "/admin/schedule"); return; }
    @SuppressWarnings("unchecked")
    List<SeatCell> seatMap = (List<SeatCell>) request.getAttribute("seatMap");
    if (seatMap == null) seatMap = new ArrayList<SeatCell>();
    Integer availableAttr = (Integer) request.getAttribute("availableCount");
    Integer lockedAttr = (Integer) request.getAttribute("lockedCount");
    Integer soldAttr = (Integer) request.getAttribute("soldCount");
    int availableCount = availableAttr == null ? 0 : availableAttr;
    int lockedCount = lockedAttr == null ? 0 : lockedAttr;
    int soldCount = soldAttr == null ? 0 : soldAttr;
    int totalSeats = seatMap.size();
    double occupancy = totalSeats == 0 ? 0 : soldCount * 100.0 / totalSeats;
    LinkedHashMap<String, List<SeatCell>> rows = new LinkedHashMap<String, List<SeatCell>>();
    for (SeatCell cell : seatMap) {
        List<SeatCell> row = rows.get(cell.getRow());
        if (row == null) {
            row = new ArrayList<SeatCell>();
            rows.put(cell.getRow(), row);
        }
        row.add(cell);
    }
    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    DecimalFormat rateFmt = new DecimalFormat("0.0");
    String ctx = request.getContextPath();
    String msg = (String) request.getAttribute("msg");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>班次详情 - 轮渡码头</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-calendar ico-sm"></span>运营计划 / 班次详情</div>
        <div class="detail-head">
            <h2><%= h(s.getRouteName()) %></h2>
            <a class="btn-sm btn-secondary" href="<%= ctx %>/admin/schedule"><span class="ico ico-back ico-sm"></span>返回班次列表</a>
        </div>
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= h(msg) %></p><% } %>

        <div class="trip-banner schedule-trip">
            <div class="trip-main">
                <span><%= h(s.getStartPort()) %></span><span class="port-arrow">→</span><span><%= h(s.getEndPort()) %></span>
                <span class="dot">·</span><span class="ship-name"><%= h(s.getShipName()) %></span>
            </div>
            <div class="trip-meta">
                <span>发船 <%= fmt.format(s.getDepartTime()) %></span><span class="dot">·</span>
                <span>到达 <%= fmt.format(s.getArriveTime()) %></span><span class="dot">·</span>
                <span>票价 <b>￥<%= h(s.getPrice()) %></b></span><span class="dot">·</span>
                <span>状态 <b><%= h(s.getStatus()) %></b></span>
            </div>
        </div>

        <div class="kpi-row schedule-detail-kpis">
            <div class="kpi"><span>已售座位</span><b><%= soldCount %></b><div class="muted">实际状态为“已售”的座位</div></div>
            <div class="kpi"><span>锁定座位</span><b><%= lockedCount %></b><div class="muted">待支付订单暂占用的座位</div></div>
            <div class="kpi"><span>可售座位</span><b><%= availableCount %></b><div class="muted">当前仍可选择购买</div></div>
            <div class="kpi"><span>上座率</span><b><%= rateFmt.format(occupancy) %>%</b><div class="muted">已售 <%= soldCount %> / 共 <%= totalSeats %> 座</div></div>
        </div>

        <section class="sec schedule-seat-detail">
            <div class="seat-head">
                <h3>座位分布</h3>
                <span class="seat-count">已售 <b><%= soldCount %></b> / 锁定 <b><%= lockedCount %></b> / 可售 <b><%= availableCount %></b></span>
            </div>
            <% if (seatMap.isEmpty()) { %>
            <div class="card muted">该班次暂未生成座位数据。</div>
            <% } else { %>
            <div class="cabin seat-map-readonly">
                <div class="cabin-bow">船头 ▲</div>
                <div class="cabin-body">
                    <% for (Map.Entry<String, List<SeatCell>> entry : rows.entrySet()) {
                           List<SeatCell> row = entry.getValue(); %>
                    <div class="seat-row">
                        <span class="row-label"><%= h(entry.getKey()) %></span>
                        <% for (int i = 0; i < row.size(); i++) {
                               if (i == 5) { %><span class="seat-aisle" aria-hidden="true"></span><% }
                               SeatCell cell = row.get(i);
                               String state = cell.isAvailable() ? "available"
                                       : ("已售".equals(cell.getStatus()) ? "sold" : "locked"); %>
                        <span class="seat <%= state %>" title="<%= h(cell.getSeatNo()) %> · <%= h(cell.getStatus()) %>"><%= h(cell.getSeatNo()) %></span>
                        <% } %>
                    </div>
                    <% } %>
                </div>
            </div>
            <div class="seat-legend">
                <span><i class="lg-available"></i>可售</span>
                <span><i class="lg-sold"></i>已售</span>
                <span><i class="lg-locked"></i>锁定</span>
            </div>
            <% } %>
            <div class="form-row schedule-detail-actions">
                <a class="btn-sm btn-add" href="<%= ctx %>/admin/orders?scheduleId=<%= s.getId() %>"><span class="ico ico-orders ico-sm"></span>查看该班次订单</a>
                <span class="muted">班次 ID <%= s.getId() %> · 创建时间 <%= s.getCreateTime() == null ? "-" : fmt.format(s.getCreateTime()) %></span>
            </div>
        </section>
    </main>
</div>
</body>
</html>
