<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="favorites"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>我的收藏 · 轻享图文</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <link rel="stylesheet" href="${ctx}/static/css/b.css">
    <link rel="stylesheet" href="${ctx}/static/css/social.css">
</head>
<body class="qx-app">
<%@ include file="common/b-sprite.jspf" %>
<%@ include file="common/b-topbar.jspf" %>
<div class="qx-shell">
    <%@ include file="common/b-sidebar.jspf" %>
    <main class="qx-main">
        <div class="feed-head">
            <h1>我的收藏</h1>
            <span class="muted">${favorites.total} 篇</span>
        </div>
        <p class="s-page-sub">收藏的内容会按收藏时间倒序排列</p>

        <c:set var="favoriteAction" value="${true}"/>
        <div class="feed" id="favorites-feed">
            <c:forEach var="a" items="${favorites.list}">
                <%@ include file="common/s-card.jspf" %>
            </c:forEach>
        </div>

        <c:if test="${empty favorites.list}">
            <div class="s-empty">
                <svg class="icon" aria-hidden="true"><use href="#i-bookmark"/></svg>
                <h2>还没有收藏内容</h2>
                <p>看到喜欢的内容，点一下收藏。</p>
                <a class="qx-btn qx-btn-primary" href="${ctx}/discover">去发现</a>
            </div>
        </c:if>
    </main>
</div>
<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
