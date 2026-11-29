<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.entity.Notification,com.ferry.util.HtmlUtil,com.ferry.util.Page,java.util.List,java.text.SimpleDateFormat" %>
<%!
    private String h(Object value) {
        return HtmlUtil.escape(value);
    }
%>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    @SuppressWarnings("unchecked")
    Page<Notification> pageData = (Page<Notification>) request.getAttribute("pageData");
    if (pageData == null) pageData = Page.empty(1, 15);
    List<Notification> notices = pageData.getItems();
    String pageUrl = (String) request.getAttribute("pageUrl");
    if (pageUrl == null) pageUrl = "notifications?page=";
    Integer unreadValue = (Integer) request.getAttribute("unread");
    int unread = unreadValue == null ? 0 : unreadValue;
    String msg = (String) request.getAttribute("msg");
    SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>系统消息 - 轮渡码头</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="mobile">
<div class="phone">
    <div class="phone-head"><span class="ico ico-info"></span>系统消息</div>
    <div class="phone-body">
        <% if (msg != null && !msg.isEmpty()) { %><p class="msg ok"><%= h(msg) %></p><% } %>
        <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:10px">
            <span>未读消息 <b><%= unread %></b> 条</span>
            <% if (unread > 0) { %>
            <form method="post" action="<%= ctx %>/passenger/notifications">
                <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                <input type="hidden" name="action" value="readAll">
                <button class="btn-sm btn-secondary" type="submit">全部标为已读</button>
            </form>
            <% } %>
        </div>

        <% if (notices.isEmpty()) { %>
        <div class="card muted"><span class="ico ico-info"></span> 暂无系统消息。</div>
        <% } %>

        <% for (Notification n : notices) { %>
        <article class="card" style="margin-top:10px">
            <div style="display:flex;justify-content:space-between;gap:8px;align-items:center">
                <b><%= h(n.getType()) %></b>
                <% if (!n.isRead()) { %><span class="tag tag-warn">未读</span><% } %>
            </div>
            <p style="margin:8px 0;line-height:1.7"><%= h(n.getContent()) %></p>
            <div class="muted" style="font-size:12px">
                <%= n.getCreateTime() == null ? "" : fmt.format(n.getCreateTime()) %>
                <% if (n.getOrderId() != null) { %>
                · <a href="<%= ctx %>/passenger/orders">查看订单</a>
                <% } %>
            </div>
        </article>
        <% } %>

        <%@ include file="/WEB-INF/pagination.jspf" %>
    </div>
    <%@ include file="/WEB-INF/includes/passenger-tabbar.jspf" %>
</div>
</body>
</html>
