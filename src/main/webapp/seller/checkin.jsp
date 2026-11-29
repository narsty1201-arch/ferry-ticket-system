<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.ferry.util.HtmlUtil" %>
<%
    if (session.getAttribute("loginUser") == null) { response.sendRedirect(request.getContextPath() + "/login.jsp"); return; }
    String msg = request.getParameter("msg");
    String orderNo = request.getParameter("orderNo");
    boolean isAdmin = "admin".equals(session.getAttribute("role"));
    String shell = isAdmin ? "admin" : "desk";
    String checkinPath = isAdmin ? "/admin/checkin" : "/seller/checkin";
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>检票台 - 轮渡码头</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="<%= shell %>">
<%@ include file="/WEB-INF/includes/staff-topbar.jspf" %>
<div class="<%= shell %>-layout">
    <%@ include file="/WEB-INF/includes/staff-nav.jspf" %>
    <main class="<%= shell %>-main">
        <div class="page-kicker"><span class="ico ico-check ico-sm"></span>检票登船</div>
        <h2>检票登船</h2>
        <div class="scan-box">
            <h3><span class="ico ico-ticket"></span>扫描船票二维码检票</h3>
            <p class="muted">扫码枪对准乘客订单详情中的检票二维码，扫完按回车或点击确认即可；没有二维码时可手动输入订单号。检票窗口为发船前 60 分钟至发船后 10 分钟。</p>
            <% if (msg != null && !msg.isEmpty()) { %>
                <div class="msg <%= msg.startsWith("检票失败") ? "err" : "ok" %>"><span class="ico ico-info ico-sm"></span><span><%= HtmlUtil.escape(msg) %></span></div>
            <% } %>
            <form method="post" action="<%= request.getContextPath() %><%= checkinPath %>" id="checkinForm">
                <%@ include file="/WEB-INF/includes/csrf.jspf" %>
                <input type="text" name="qr" id="qrInput" placeholder="扫描二维码，或粘贴票码"
                       autocomplete="off" maxlength="200" autofocus>
                <p class="scan-hint">扫码枪扫描后会自动提交，也可以手动按 Enter。</p>
                <div class="scan-divider"><span>没有二维码？手动输入</span></div>
                <input type="text" name="orderNo" placeholder="订单号（如 FD20261129123000123）" value="<%= HtmlUtil.escape(orderNo) %>">
                <input type="number" name="ticketId" min="1" placeholder="船票ID（可选，多票订单逐票检票）">
                <button class="btn-primary"><span class="ico ico-check"></span>确认检票（Enter）</button>
            </form>
            <div class="notice-line"><span class="ico ico-info ico-sm"></span><span>校验规则：订单须已支付、未退票、未重复检票，且班次处于检票时间窗口；失败尝试会记录原因。</span></div>
        </div>
    </main>
</div>
<script>
document.getElementById('qrInput').addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
        e.preventDefault();
        document.getElementById('checkinForm').submit();
    }
});
</script>
</body>
</html>
