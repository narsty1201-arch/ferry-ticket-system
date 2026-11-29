<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Ship,com.ferry.util.HtmlUtil,com.ferry.util.Page,java.util.List" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Page<Ship> pageData = (Page<Ship>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 10);
    List<Ship> list = pageData.getItems();
    String keyword = (String) request.getAttribute("keyword");
    if (keyword == null) keyword = "";
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "ship?page=";
    String msg = (String) request.getAttribute("msg");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>船舶管理 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-ship ico-sm"></span>基础资料</div>
        <h2>船舶管理</h2>
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= HtmlUtil.escape(msg) %></p><% } %>

        <form method="post" action="ship">
            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
            <input type="hidden" name="action" id="action" value="add">
            <input type="hidden" name="id" id="id" value="">
            <div class="form-row">
                <div><label>船名</label><input name="shipName" id="shipName" required></div>
                <div><label>座位数</label><input name="totalSeats" id="totalSeats" type="number" min="1" value="100" required></div>
                <div><label>船型</label>
                    <select name="shipType" id="shipType">
                        <option>普通船</option><option>高速船</option><option>豪华船</option>
                    </select>
                </div>
                <div style="flex:1"><label>描述</label><input name="description" id="description" style="width:100%"></div>
                <div><button type="submit" class="btn-sm btn-add" id="submitBtn">新增船舶</button></div>
            </div>
        </form>

        <form class="form-row" method="get" action="ship">
            <div><label>关键字（船名）</label>
                <input name="keyword" value="<%= HtmlUtil.escape(keyword) %>" placeholder="如 海鸥号"></div>
            <div><button type="submit" class="btn-sm btn-add">查询</button></div>
            <div><a class="btn-sm btn-secondary" href="ship">重置</a></div>
        </form>

        <table class="data-table">
            <tr><th>ID</th><th>船名</th><th>座位数</th><th>船型</th><th>描述</th><th>状态</th><th>操作</th></tr>
            <% for (Ship s : list) { %>
                <tr>
                    <td><%= s.getId() %></td>
                    <td><%= HtmlUtil.escape(s.getShipName()) %></td>
                    <td><%= s.getTotalSeats() %></td>
                    <td><%= HtmlUtil.escape(s.getShipType()) %></td>
                    <td><%= HtmlUtil.escape(s.getDescription()) %></td>
                    <td><%= "active".equals(s.getStatus()) ? "启用" : "停用" %></td>
                    <td>
                        <form class="inline-form" method="post" action="ship"
                              onsubmit="return confirm('确定切换该船舶启停状态？')">
                            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                            <input type="hidden" name="action" value="status">
                            <input type="hidden" name="id" value="<%= s.getId() %>">
                            <input type="hidden" name="to" value="<%= HtmlUtil.escape(s.getStatus()) %>">
                            <button class="btn-sm btn-toggle"><%= "active".equals(s.getStatus()) ? "停用" : "启用" %></button>
                        </form>
                        <button type="button" class="btn-sm btn-add edit-ship"
                                data-id="<%= s.getId() %>"
                                data-name="<%= HtmlUtil.escape(s.getShipName()) %>"
                                data-seats="<%= s.getTotalSeats() %>"
                                data-type="<%= HtmlUtil.escape(s.getShipType()) %>"
                                data-description="<%= HtmlUtil.escape(s.getDescription()) %>">编辑</button>
                        <form class="inline-form" method="post" action="ship"
                              onsubmit="return confirm('确定删除该船舶？')">
                            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                            <input type="hidden" name="action" value="delete">
                            <input type="hidden" name="id" value="<%= s.getId() %>">
                            <button class="btn-sm btn-del">删除</button>
                        </form>
                    </td>
                </tr>
            <% } %>
        </table>
        <%@ include file="/WEB-INF/pagination.jspf" %>
        <p class="muted">说明：新增船舶时会在一个事务里自动生成对应数量的船舶座位（ship_seat）。仍在用班次中的船舶不允许删除。</p>
    </main>
</div>
<script>
    document.querySelectorAll('.edit-ship').forEach(function (button) {
        button.addEventListener('click', function () {
            document.getElementById('action').value = 'edit';
            document.getElementById('id').value = button.dataset.id;
            document.getElementById('shipName').value = button.dataset.name;
            document.getElementById('totalSeats').value = button.dataset.seats;
            document.getElementById('shipType').value = button.dataset.type;
            document.getElementById('description').value = button.dataset.description;
            document.getElementById('submitBtn').innerText = '保存修改';
            window.scrollTo(0, 0);
        });
    });
</script>
</body>
</html>
