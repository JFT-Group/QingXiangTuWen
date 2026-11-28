<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="follow"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title><c:out value="${profile.nickname}"/> · 轻享图文</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <link rel="stylesheet" href="${ctx}/static/css/b.css">
    <link rel="stylesheet" href="${ctx}/static/css/social.css">
</head>
<body class="qx-app">
<%@ include file="common/b-sprite.jspf" %>
<%@ include file="common/b-topbar.jspf" %>
<div class="qx-shell">
    <%@ include file="common/b-sidebar.jspf" %>
    <main class="qx-main" data-profile-id="${profile.id}" data-followed="${profile.followed}"
          data-initial-tab="${tab}">
        <section class="s-profile">
            <div class="s-profile-avatar">
                <c:choose>
                    <c:when test="${not empty profile.avatarUrl}">
                        <img src="${ctx}${fn:escapeXml(profile.avatarUrl)}" alt="">
                    </c:when>
                    <c:otherwise>${fn:escapeXml(fn:substring(profile.nickname, 0, 1))}</c:otherwise>
                </c:choose>
            </div>
            <div class="s-profile-main">
                <h1><c:out value="${profile.nickname}"/></h1>
                <p class="s-profile-bio"><c:out value="${profile.bio}"/></p>
                <div class="s-profile-stats">
                    <button type="button" data-profile-tab="articles"><strong>${profile.articleCount}</strong><span>作品</span></button>
                    <button type="button" data-profile-tab="followers"><strong>${profile.followerCount}</strong><span>粉丝</span></button>
                    <button type="button" data-profile-tab="following"><strong>${profile.followingCount}</strong><span>关注</span></button>
                </div>
            </div>
            <c:if test="${not self}">
                <button class="s-follow-btn ${profile.followed ? 'is-followed' : ''}" type="button"
                        data-follow-toggle="${profile.id}" aria-pressed="${profile.followed}">
                    ${profile.followed ? '已关注' : '关注'}
                </button>
            </c:if>
        </section>

        <nav class="s-tabs" aria-label="作者主页分区">
            <button class="is-active" type="button" data-profile-tab="articles">作品</button>
            <button type="button" data-profile-tab="followers">粉丝</button>
            <button type="button" data-profile-tab="following">关注</button>
        </nav>

        <section id="profile-articles">
            <div class="feed">
                <c:forEach var="a" items="${articles.list}">
                    <%@ include file="common/s-card.jspf" %>
                </c:forEach>
            </div>
            <c:if test="${empty articles.list}">
                <div class="s-empty"><h2>还没有发布内容</h2><p>作者还在准备第一篇图文。</p></div>
            </c:if>
        </section>

        <section id="profile-followers" hidden>
            <div class="s-user-list" data-user-list="followers"></div>
            <div class="s-empty" data-empty="followers" hidden><h2>还没有粉丝</h2></div>
        </section>

        <section id="profile-following" hidden>
            <div class="s-user-list" data-user-list="following"></div>
            <div class="s-empty" data-empty="following" hidden><h2>还没有关注任何人</h2></div>
        </section>
    </main>
</div>
<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
