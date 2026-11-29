<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="interaction"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title><c:out value="${article.title}"/> · 轻享图文</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <link rel="stylesheet" href="${ctx}/static/css/b.css">
    <link rel="stylesheet" href="${ctx}/static/css/social.css">
</head>
<body class="qx-app" data-user-id="${loginUser.id}" data-can-review="${loginUser.hasPermission('comment:manage')}">
<%@ include file="common/b-sprite.jspf" %>
<%@ include file="common/b-topbar.jspf" %>

<main class="article-page" data-article-id="${article.id}" data-author-id="${article.authorId}"
      data-liked="${article.liked}" data-favorited="${article.favorited}" data-followed-author="${article.followedAuthor}">
    <div class="article-page-head">
        <a class="qx-back" href="${ctx}/discover">
            <svg class="icon icon-sm" aria-hidden="true"><use href="#i-chevron-left"/></svg>
            返回发现
        </a>
        <div style="display:flex;gap:8px;align-items:center">
            <c:if test="${canEdit}">
                <a class="qx-btn qx-btn-fill" href="${ctx}/creator/articles/${article.id}/edit">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-edit"/></svg>
                    编辑
                </a>
            </c:if>
            <c:if test="${canReview}">
                <a class="qx-btn qx-btn-outline" href="${ctx}/admin/reviews?id=${article.id}">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-shield"/></svg>
                    去审核
                </a>
            </c:if>
        </div>
    </div>

    <div class="qx-detail ${article.mediaType != 'TEXT' ? 'is-media' : ''}">
        <div class="qx-detail-media" style="background:${article.mediaType == 'TEXT' ? fn:escapeXml(article.coverColor) : '#000'}">
            <c:choose>
                <c:when test="${article.mediaType == 'IMAGE'}">
                    <div class="media-gallery">
                        <c:forEach var="u" items="${article.mediaUrls}">
                            <img src="${ctx}${fn:escapeXml(u)}" alt="">
                        </c:forEach>
                    </div>
                </c:when>
                <c:when test="${article.mediaType == 'VIDEO'}">
                    <c:forEach var="u" items="${article.mediaUrls}" varStatus="st">
                        <c:if test="${st.first}">
                            <video class="media-video" controls preload="metadata"
                                   src="${ctx}${fn:escapeXml(u)}"></video>
                        </c:if>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <span class="cover-cat">
                        <c:out value="${empty article.categoryName ? '未分类' : article.categoryName}"/>
                    </span>
                    <strong class="cover-title"><c:out value="${article.title}"/></strong>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="qx-detail-side">
            <div class="detail-author">
                <div class="detail-avatar">
                    ${fn:escapeXml(fn:substring(article.authorName, 0, 1))}
                </div>
                <a class="detail-author-name" href="${ctx}/users/${article.authorId}"><c:out value="${article.authorName}"/></a>
                <c:if test="${empty loginUser or article.authorId != loginUser.id}">
                    <button class="detail-follow ${article.followedAuthor ? 'is-followed' : ''}" id="detail-follow"
                            type="button" data-follow-author="${article.authorId}"
                            aria-pressed="${article.followedAuthor}">
                        ${article.followedAuthor ? '已关注' : '关注'}
                    </button>
                </c:if>
            </div>

            <h1 class="detail-title"><c:out value="${article.title}"/></h1>

            <c:if test="${article.status != 'PUBLISHED'}">
                <div class="detail-status">
                    <span class="status-chip status-${article.status}"><c:out value="${article.statusLabel}"/></span>
                </div>
            </c:if>
            <c:if test="${not empty article.rejectReason}">
                <div class="detail-reason"><c:out value="${article.rejectReason}"/></div>
            </c:if>

            <div class="detail-content">
                <c:out value="${article.content}" escapeXml="false"/>
            </div>

            <div class="detail-meta">
                <span>
                    <c:choose>
                        <c:when test="${not empty article.publishTime}">
                            ${fn:substring(fn:replace(article.publishTime, 'T', ' '), 0, 16)}
                        </c:when>
                        <c:otherwise>
                            ${fn:substring(fn:replace(article.updateTime, 'T', ' '), 0, 16)}
                        </c:otherwise>
                    </c:choose>
                </span>
                <span><c:out value="${empty article.categoryName ? '未分类' : article.categoryName}"/></span>
            </div>

            <div class="detail-divider"></div>
            <div class="s-comments" data-comment-article="${article.id}">
                <div class="s-comments-head">
                    <strong>共 <span data-comment-count>${article.commentCount}</span> 条评论</strong>
                </div>
                <div class="s-comment-list" data-comment-list></div>
                <div class="s-comment-empty" data-comment-empty>还没有评论，来说两句</div>
                <form class="s-comment-form" data-comment-form>
                    <textarea name="content" maxlength="500" placeholder="说点什么…" aria-label="评论内容"></textarea>
                    <button class="qx-btn qx-btn-primary" type="submit">发布</button>
                </form>
            </div>

            <div class="detail-actions">
                <button class="qx-icon-btn ${article.liked ? 'is-active' : ''}" type="button"
                        data-action="like" aria-pressed="${article.liked}">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-heart"/></svg>
                    <span data-like-count>${article.likeCount}</span>
                </button>
                <button class="qx-icon-btn ${article.favorited ? 'is-active' : ''}" type="button"
                        data-action="favorite" aria-pressed="${article.favorited}">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-bookmark"/></svg>
                    <span data-favorite-count>${article.favoriteCount}</span>
                </button>
                <button class="qx-icon-btn" type="button" data-action="comment">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-message"/></svg>
                    <span data-comment-action-count>${article.commentCount}</span>
                </button>
                <button class="s-feedback-btn" type="button" data-feedback="${article.id}">减少推荐</button>
            </div>
        </div>
    </div>
</main>

<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
