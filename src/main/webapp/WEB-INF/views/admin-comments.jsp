<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="social-admin"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>评论治理 · 轻享图文</title>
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
            <h1>评论治理</h1>
            <span class="muted">${comments.total} 条</span>
        </div>

        <form class="s-filter" id="comment-filter">
            <input type="search" name="keyword" placeholder="搜索评论、用户、文章" autocomplete="off">
            <select name="status">
                <option value="">全部状态</option>
                <option value="VISIBLE">可见</option>
                <option value="HIDDEN">已隐藏</option>
            </select>
            <input type="number" name="articleId" placeholder="文章 id" min="1">
            <button class="qx-btn qx-btn-fill" type="submit">查询</button>
        </form>

        <div class="s-admin-list" id="admin-comment-list">
            <c:forEach var="item" items="${comments.list}">
                <article class="s-admin-row" data-comment-id="${item.id}" data-status="${item.status}">
                    <div class="s-admin-head">
                        <strong><c:out value="${item.nickname}"/></strong>
                        <span class="muted">${fn:substring(fn:replace(item.createTime, 'T', ' '), 0, 16)}</span>
                        <span class="status-chip ${item.status == 'VISIBLE' ? 'status-PUBLISHED' : 'status-UNPUBLISHED'}">
                            ${item.status == 'VISIBLE' ? '可见' : '已隐藏'}
                        </span>
                    </div>
                    <p class="s-admin-content"><c:out value="${item.content}"/></p>
                    <div class="s-admin-meta">
                        <a href="${ctx}/articles/${item.articleId}" target="_blank">文章：<c:out value="${item.articleTitle}"/></a>
                    </div>
                    <div class="s-admin-actions">
                        <button class="qx-btn qx-btn-ghost" type="button" data-comment-hide="${item.id}" ${item.status == 'HIDDEN' ? 'hidden' : ''}>隐藏</button>
                        <button class="qx-btn qx-btn-ghost" type="button" data-comment-restore="${item.id}" ${item.status == 'VISIBLE' ? 'hidden' : ''}>恢复</button>
                        <button class="qx-btn qx-btn-ghost s-danger" type="button" data-comment-delete="${item.id}">删除</button>
                    </div>
                </article>
            </c:forEach>
        </div>

        <div class="s-empty" id="admin-comments-empty" ${empty comments.list ? '' : 'hidden'}>
            <h2>没有匹配的评论</h2>
            <p>换个关键词或状态再试。</p>
        </div>
    </main>
</div>
<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
