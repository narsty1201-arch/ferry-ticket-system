<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Schedule,com.ferry.entity.Route,com.ferry.entity.Ship,com.ferry.util.HtmlUtil,com.ferry.util.Page,java.util.List,java.text.SimpleDateFormat" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    @SuppressWarnings("unchecked")
    Page<Schedule> pageData = (Page<Schedule>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 15);
    List<Schedule> list = pageData.getItems();
    List<Route> routes = (List<Route>) request.getAttribute("routes");
    List<Ship> ships = (List<Ship>) request.getAttribute("ships");
    if (routes == null) routes = new java.util.ArrayList<Route>();
    if (ships == null) ships = new java.util.ArrayList<Ship>();
    String msg = (String) request.getAttribute("msg");
    String filterError = (String) request.getAttribute("filterError");
    Integer selectedRouteId = (Integer) request.getAttribute("routeId");
    String status = (String) request.getAttribute("status");
    if (status == null) status = "all";
    String startDate = (String) request.getAttribute("startDate");
    if (startDate == null) startDate = "";
    String endDate = (String) request.getAttribute("endDate");
    if (endDate == null) endDate = "";
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "schedule?page=";
    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>班次管理 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-calendar ico-sm"></span>运营计划</div>
        <h2>班次管理</h2>
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= HtmlUtil.escape(msg) %></p><% } %>
        <% if (filterError != null && !filterError.isEmpty()) { %><p class="msg err"><%= HtmlUtil.escape(filterError) %></p><% } %>

        <form method="get" action="schedule">
            <div class="form-row">
                <div><label>航线</label><select name="routeId">
                    <option value="">全部航线</option>
                    <% for (Route r : routes) { %><option value="<%= r.getId() %>" <%= selectedRouteId != null && selectedRouteId.intValue() == r.getId() ? "selected" : "" %>><%= HtmlUtil.escape(r.getRouteName()) %></option><% } %>
                </select></div>
                <div><label>状态</label><select name="status">
                    <option value="all" <%= "all".equals(status) ? "selected" : "" %>>全部状态</option>
                    <option value="待发布" <%= "待发布".equals(status) ? "selected" : "" %>>待发布</option>
                    <option value="售票中" <%= "售票中".equals(status) ? "selected" : "" %>>售票中</option>
                    <option value="已发船" <%= "已发船".equals(status) ? "selected" : "" %>>已发船</option>
                    <option value="已完成" <%= "已完成".equals(status) ? "selected" : "" %>>已完成</option>
                </select></div>
                <div><label>开始发船日期</label><input type="date" name="startDate" value="<%= HtmlUtil.escape(startDate) %>"></div>
                <div><label>结束发船日期（含当天）</label><input type="date" name="endDate" value="<%= HtmlUtil.escape(endDate) %>"></div>
                <div><button type="submit" class="btn-sm btn-add">筛选</button>
                    <a class="btn-sm btn-secondary" href="schedule">重置</a></div>
            </div>
        </form>

        <form method="post" action="schedule" id="scheduleForm">
            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
            <input type="hidden" name="action" id="action" value="add">
            <input type="hidden" name="id" id="id" value="">
            <div class="form-row">
                <div><label>航线</label><select name="routeId" id="routeId">
                    <% for (Route r : routes) { %><option value="<%= r.getId() %>"><%= HtmlUtil.escape(r.getRouteName()) %>（<%= HtmlUtil.escape(r.getStartPort()) %>→<%= HtmlUtil.escape(r.getEndPort()) %>）</option><% } %>
                </select></div>
                <div><label>船舶</label><select name="shipId" id="shipId">
                    <% for (Ship s : ships) { %><option value="<%= s.getId() %>"><%= HtmlUtil.escape(s.getShipName()) %>（<%= s.getTotalSeats() %>座）</option><% } %>
                </select></div>
                <div><label>发船时间</label><input name="departTime" id="departTime" placeholder="2026-11-25 08:00" required></div>
                <div><label>票价</label><input name="price" id="price" type="number" step="0.01" min="0.01" value="80" required></div>
                <div><label>座位数</label><input name="totalSeats" id="totalSeats" type="number" min="1" value="100" required></div>
                <div><button type="submit" class="btn-sm btn-add" id="submitBtn">新增班次</button>
                    <button type="button" class="btn-sm btn-secondary" id="cancelScheduleEdit"
                            style="display:none" onclick="window.location.href='schedule'">取消编辑</button></div>
            </div>
        </form>

        <h3>批量生成班次</h3>
        <p class="muted">选择日期区间和每日发船时间，系统会按“日期 × 时间”一次生成并初始化座位。任一班次冲突时整批回滚，不会留下半批数据。</p>
        <form method="post" action="schedule">
            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
            <input type="hidden" name="action" value="batch">
            <div class="form-row">
                <div><label>航线</label><select name="routeId">
                    <% for (Route r : routes) { %><option value="<%= r.getId() %>"><%= HtmlUtil.escape(r.getRouteName()) %>（<%= HtmlUtil.escape(r.getStartPort()) %>→<%= HtmlUtil.escape(r.getEndPort()) %>）</option><% } %>
                </select></div>
                <div><label>船舶</label><select name="shipId">
                    <% for (Ship s : ships) { %><option value="<%= s.getId() %>"><%= HtmlUtil.escape(s.getShipName()) %>（<%= s.getTotalSeats() %>座）</option><% } %>
                </select></div>
                <div><label>开始日期</label><input type="date" name="startDate" required></div>
                <div><label>结束日期（含当天）</label><input type="date" name="endDate" required></div>
                <div><label>每日时间（逗号分隔）</label><input name="departTimes" value="08:00,12:00,16:00" placeholder="08:00,12:00,16:00" required></div>
                <div><label>票价</label><input name="price" type="number" step="0.01" min="0.01" value="80" required></div>
                <div><label>座位数</label><input name="totalSeats" type="number" min="1" value="100" required></div>
                <div><button type="submit" class="btn-sm btn-add" onclick="return confirm('将按日期区间批量生成班次，确定？')">批量生成</button></div>
            </div>
        </form>

        <table class="data-table">
            <tr><th>ID</th><th>航线</th><th>船舶</th><th>发船</th><th>到达</th><th>票价</th><th>已售/总数</th><th>状态</th><th>操作</th></tr>
            <% for (Schedule s : list) { %>
                <tr>
                    <td><%= s.getId() %></td>
                    <td><%= HtmlUtil.escape(s.getRouteName()) %></td>
                    <td><%= HtmlUtil.escape(s.getShipName()) %></td>
                    <td><%= fmt.format(s.getDepartTime()) %></td>
                    <td><%= fmt.format(s.getArriveTime()) %></td>
                    <td>￥<%= s.getPrice() %></td>
                    <td><%= s.getSoldSeats() %>/<%= s.getTotalSeats() %></td>
                    <td><%= HtmlUtil.escape(s.getStatus()) %></td>
                    <td>
                        <div class="op-group">
                        <a class="btn-sm btn-secondary" href="schedule?action=detail&amp;id=<%= s.getId() %>">座位详情</a>
                        <% if ("待发布".equals(s.getStatus()) || "售票中".equals(s.getStatus())) { %>
                            <button type="button" class="btn-sm btn-add edit-schedule"
                                    data-id="<%= s.getId() %>"
                                    data-route="<%= s.getRouteId() %>"
                                    data-ship="<%= s.getShipId() %>"
                                    data-depart="<%= fmt.format(s.getDepartTime()) %>"
                                    data-price="<%= s.getPrice() %>"
                                    data-seats="<%= s.getTotalSeats() %>">编辑</button>
                        <% } %>
                        <% if (!"已发船".equals(s.getStatus()) && !"已完成".equals(s.getStatus())) { %>
                            <form class="inline-form" method="post" action="schedule"
                                  onsubmit="return confirm('强制发船后该班次立即停止售票，确定？')">
                                <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                                <input type="hidden" name="action" value="status">
                                <input type="hidden" name="id" value="<%= s.getId() %>">
                                <input type="hidden" name="to" value="已发船">
                                <button class="btn-sm btn-status">强制发船</button>
                            </form>
                        <% } %>
                        <% if (!"已完成".equals(s.getStatus())) { %>
                            <form class="inline-form" method="post" action="schedule"
                                  onsubmit="return confirm('置为已完成后，已检票订单同步闭环，确定？')">
                                <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                                <input type="hidden" name="action" value="status">
                                <input type="hidden" name="id" value="<%= s.getId() %>">
                                <input type="hidden" name="to" value="已完成">
                                <button class="btn-sm btn-ok">置为完成</button>
                            </form>
                        <% } %>
                        <% if ("已发船".equals(s.getStatus()) || "待发布".equals(s.getStatus())) { %>
                            <form class="inline-form" method="post" action="schedule"
                                  onsubmit="return confirm('恢复售票后乘客可重新购买（发船时间已过会被拒绝），确定？')">
                                <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                                <input type="hidden" name="action" value="status">
                                <input type="hidden" name="id" value="<%= s.getId() %>">
                                <input type="hidden" name="to" value="售票中">
                                <button class="btn-sm btn-add">恢复售票</button>
                            </form>
                        <% } %>
                        <% if ("待发布".equals(s.getStatus()) || "售票中".equals(s.getStatus())) { %>
                        <form class="inline-form" method="post" action="schedule"
                              onsubmit="return confirm('取消班次将自动全额退票，确定？')">
                            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                            <input type="hidden" name="action" value="cancel">
                            <input type="hidden" name="id" value="<%= s.getId() %>">
                            <button class="btn-sm btn-del">取消班次</button>
                        </form>
                        <% } %>
                        </div>
                    </td>
                </tr>
            <% } %>
        </table>
        <%@ include file="/WEB-INF/pagination.jspf" %>
        <p class="muted">说明：创建班次时一个事务里自动初始化该船全部座位，到达时间按航线时长自动算。取消班次用事务完成退票+座位回滚+逻辑删除。同一艘船的运营时段不能重叠；已产生订单的班次不能修改发船时间、船舶、票价或座位数。<br>
        批量生成最多 31 天、每天最多 12 个时间、单次最多 120 个班次；任一班次时间冲突或座位超容量时整批回滚。<br>
        状态流转：待发布 → 售票中 → 已发船 → 已完成。系统每 60 秒自动按发船/到达时间流转；这里也可手动强制切换（演示用）。恢复售票会在发船时间已过时被拒绝。置为完成会把已检票订单同步改为“已完成”。<br>
        取消班次只允许在发船前操作；取消后已支付/已检票订单全额退款，待支付订单取消。</p>
    </main>
</div>
<script>
    document.querySelectorAll('.edit-schedule').forEach(function (button) {
        button.addEventListener('click', function () {
            document.getElementById('action').value = 'edit';
            document.getElementById('id').value = button.dataset.id;
            document.getElementById('routeId').value = button.dataset.route;
            document.getElementById('shipId').value = button.dataset.ship;
            document.getElementById('departTime').value = button.dataset.depart;
            document.getElementById('price').value = button.dataset.price;
            document.getElementById('totalSeats').value = button.dataset.seats;
            document.getElementById('submitBtn').innerText = '保存修改';
            document.getElementById('cancelScheduleEdit').style.display = 'inline-block';
            window.scrollTo(0, 0);
        });
    });
</script>
</body>
</html>
