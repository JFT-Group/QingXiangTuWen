<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="notifications"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>通知 · 轻享图文</title>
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
            <h1>通知</h1>
            <span class="muted" id="notify-summary">${notifications.total} 条 · 未读 ${unreadCount}</span>
            <button class="qx-btn qx-btn-ghost" type="button" id="notify-read-all"
                    ${unreadCount == 0 ? 'hidden' : ''}>全部已读</button>
        </div>
        <p class="s-page-sub">点赞、收藏、评论、关注和审核结果都会出现在这里</p>

        <div class="s-notify-list" id="notify-list">
            <c:forEach var="item" items="${notifications.list}">
                <a class="s-notify-row ${not item.isRead ? 'is-unread' : ''}"
                   href="${ctx}${fn:escapeXml(item.link)}"
                   data-notify-id="${item.id}" data-read="${item.isRead}">
                    <span class="s-notify-avatar">
                        <c:choose>
                            <c:when test="${not empty item.actorAvatar}">
                                <img src="${ctx}${fn:escapeXml(item.actorAvatar)}" alt="">
                            </c:when>
                            <c:when test="${not empty item.actorName}">
                                ${fn:escapeXml(fn:substring(item.actorName, 0, 1))}
                            </c:when>
                            <c:otherwise>
                                <svg class="icon" aria-hidden="true"><use href="#i-message"/></svg>
                            </c:otherwise>
                        </c:choose>
                    </span>
                    <span class="s-notify-main">
                        <span class="s-notify-text"><c:out value="${item.content}"/></span>
                        <span class="s-notify-time">
                            ${fn:substring(fn:replace(item.createTime, 'T', ' '), 0, 16)}
                            <c:choose>
                                <c:when test="${item.type == 'FOLLOW'}"> · 关注</c:when>
                                <c:when test="${item.type == 'LIKE'}"> · 点赞</c:when>
                                <c:when test="${item.type == 'FAVORITE'}"> · 收藏</c:when>
                                <c:when test="${item.type == 'COMMENT'}"> · 评论</c:when>
                                <c:when test="${item.type == 'REPLY'}"> · 回复</c:when>
                                <c:when test="${item.type == 'ARTICLE_APPROVED'}"> · 审核通过</c:when>
                                <c:when test="${item.type == 'ARTICLE_REJECTED'}"> · 审核未通过</c:when>
                            </c:choose>
                        </span>
                    </span>
                    <c:if test="${not item.isRead}">
                        <span class="s-notify-dot" aria-label="未读"></span>
                    </c:if>
                </a>
            </c:forEach>
        </div>

        <c:if test="${empty notifications.list}">
            <div class="s-empty">
                <svg class="icon" aria-hidden="true"><use href="#i-message"/></svg>
                <h2>还没有通知</h2>
                <p>别人点赞、评论或关注你时，会在这里提醒。</p>
                <a class="qx-btn qx-btn-primary" href="${ctx}/discover">去发现</a>
            </div>
        </c:if>

        <c:if test="${pages > 1}">
            <nav class="s-pager" aria-label="通知分页">
                <c:if test="${notifications.page > 1}">
                    <a class="qx-btn qx-btn-ghost" href="${ctx}/notifications?page=${notifications.page - 1}">上一页</a>
                </c:if>
                <span class="muted">${notifications.page} / ${pages}</span>
                <c:if test="${notifications.page < pages}">
                    <a class="qx-btn qx-btn-ghost" href="${ctx}/notifications?page=${notifications.page + 1}">下一页</a>
                </c:if>
            </nav>
        </c:if>
    </main>
</div>
<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
