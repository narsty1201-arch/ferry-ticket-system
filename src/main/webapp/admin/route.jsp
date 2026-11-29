<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Route,com.ferry.util.HtmlUtil,com.ferry.util.Page,java.util.List" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    Page<Route> pageData = (Page<Route>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 10);
    List<Route> list = pageData.getItems();
    String keyword = (String) request.getAttribute("keyword");
    if (keyword == null) keyword = "";
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "route?page=";
    String msg = (String) request.getAttribute("msg");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>航线管理 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="admin">
<%@ include file="/WEB-INF/includes/admin-topbar.jspf" %>
<div class="admin-layout">
    <%@ include file="/WEB-INF/includes/admin-nav.jspf" %>
    <main class="admin-main">
        <div class="page-kicker"><span class="ico ico-route ico-sm"></span>基础资料</div>
        <h2>航线管理</h2>
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= HtmlUtil.escape(msg) %></p><% } %>

        <form method="post" action="route">
            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
            <input type="hidden" name="action" id="action" value="add">
            <input type="hidden" name="id" id="id" value="">
            <div class="form-row">
                <div><label>航线名称</label><input name="routeName" id="routeName" required></div>
                <div><label>出发港</label><input name="startPort" id="startPort" required></div>
                <div><label>到达港</label><input name="endPort" id="endPort" required></div>
                <div><label>航行时长(分钟)</label><input name="durationMin" id="durationMin" type="number" min="1" value="90" required></div>
                <div style="flex:1"><label>描述</label><input name="description" id="description" style="width:100%"></div>
                <div><button type="submit" class="btn-sm btn-add" id="submitBtn">新增航线</button></div>
            </div>
        </form>

        <form class="form-row" method="get" action="route">
            <div><label>关键字（航线名称 / 出发港 / 到达港）</label>
                <input name="keyword" value="<%= HtmlUtil.escape(keyword) %>" placeholder="如 北港"></div>
            <div><button type="submit" class="btn-sm btn-add">查询</button></div>
            <div><a class="btn-sm btn-secondary" href="route">重置</a></div>
        </form>

        <table class="data-table">
            <tr><th>ID</th><th>航线名称</th><th>出发港</th><th>到达港</th><th>时长(分)</th><th>状态</th><th>操作</th></tr>
            <% for (Route r : list) { %>
                <tr>
                    <td><%= r.getId() %></td>
                    <td><%= HtmlUtil.escape(r.getRouteName()) %></td>
                    <td><%= HtmlUtil.escape(r.getStartPort()) %></td>
                    <td><%= HtmlUtil.escape(r.getEndPort()) %></td>
                    <td><%= r.getDurationMin() %></td>
                    <td><%= "active".equals(r.getStatus()) ? "启用" : "停开" %></td>
                    <td>
                        <a class="btn-sm btn-secondary"
                           href="route?action=detail&id=<%= r.getId() %>">详情</a>
                        <button type="button" class="btn-sm btn-add edit-route"
                                data-id="<%= r.getId() %>"
                                data-name="<%= HtmlUtil.escape(r.getRouteName()) %>"
                                data-start="<%= HtmlUtil.escape(r.getStartPort()) %>"
                                data-end="<%= HtmlUtil.escape(r.getEndPort()) %>"
                                data-duration="<%= r.getDurationMin() %>"
                                data-description="<%= HtmlUtil.escape(r.getDescription()) %>">编辑</button>
                        <form class="inline-form" method="post" action="route">
                            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                            <input type="hidden" name="action" value="status">
                            <input type="hidden" name="id" value="<%= r.getId() %>">
                            <input type="hidden" name="to" value="<%= HtmlUtil.escape(r.getStatus()) %>">
                            <button class="btn-sm btn-toggle"><%= "active".equals(r.getStatus()) ? "停开" : "启用" %></button>
                        </form>
                        <form class="inline-form" method="post" action="route"
                              onsubmit="return confirm('确定删除该航线？')">
                            <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                            <input type="hidden" name="action" value="delete">
                            <input type="hidden" name="id" value="<%= r.getId() %>">
                            <button class="btn-sm btn-del">删除</button>
                        </form>
                    </td>
                </tr>
            <% } %>
        </table>
        <%@ include file="/WEB-INF/pagination.jspf" %>
        <p class="muted">说明：删除为逻辑删除（is_deleted=1），不会物理删除数据。航线名称+出发港+到达港不可重复。</p>
    </main>
</div>
<script>
    document.querySelectorAll('.edit-route').forEach(function (button) {
        button.addEventListener('click', function () {
            document.getElementById('action').value = 'edit';
            document.getElementById('id').value = button.dataset.id;
            document.getElementById('routeName').value = button.dataset.name;
            document.getElementById('startPort').value = button.dataset.start;
            document.getElementById('endPort').value = button.dataset.end;
            document.getElementById('durationMin').value = button.dataset.duration;
            document.getElementById('description').value = button.dataset.description;
            document.getElementById('submitBtn').innerText = '保存修改';
            window.scrollTo(0, 0);
        });
    });
</script>
</body>
</html>
