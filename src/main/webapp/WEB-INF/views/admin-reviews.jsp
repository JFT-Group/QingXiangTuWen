<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="reviews"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>审核工作台 · 轻享图文</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <link rel="stylesheet" href="${ctx}/static/css/b.css">
</head>
<body class="qx-app">
<%@ include file="common/b-sprite.jspf" %>
<%@ include file="common/b-topbar.jspf" %>

<div class="qx-shell">
    <%@ include file="common/b-sidebar.jspf" %>

    <main class="qx-main">
        <div class="review-shell" id="review-root" data-selected="${selectedId}">
            <section class="review-list-panel" aria-label="待审核列表">
                <div class="review-list-head">
                    <h1>待审核 <span class="muted" style="font-size:13px" id="review-total">${queue.total}</span></h1>
                    <a class="qx-icon-btn" href="${ctx}/admin/reviews" title="刷新" aria-label="刷新">
                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-undo"/></svg>
                    </a>
                </div>

                                <form class="review-toolbar" method="get" action="${ctx}/admin/reviews" id="review-form">
                    <div class="qx-search">
                        <input type="search" name="keyword" id="review-keyword" value="${fn:escapeXml(keyword)}"
                               placeholder="标题或作者" aria-label="搜索待审内容" autocomplete="off">
                        <button type="submit" aria-label="搜索">
                            <svg class="icon icon-xs" aria-hidden="true"><use href="#i-search"/></svg>
                        </button>
                    </div>
                    <div class="review-toolbar-row">
    <select class="review-filter" name="categoryId" id="review-category" aria-label="按分类筛选">
                                <option value="">全部分类</option>
                                <c:forEach var="opt" items="${categoryOptions}">
                                    <option value="${opt.id}" ${categoryId == opt.id ? 'selected' : ''}>
                                        <c:forEach begin="1" end="${opt.level - 1}">&nbsp;&nbsp;</c:forEach><c:out value="${opt.name}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        <label class="review-checkall" for="check-all">
                            <input type="checkbox" id="check-all">
                            <span>全选</span>
                        </label>
                        <button class="qx-btn qx-btn-fill" type="button" id="batch-approve" disabled>批量通过</button>
                        <button class="qx-btn qx-btn-fill" type="button" id="batch-reject" disabled>批量驳回</button>
                    </div>
                </form>

                <div id="batch-failures"></div>

                <ul class="review-list" id="review-list">
                    <c:forEach var="r" items="${queue.list}">
                        <li class="review-item" data-id="${r.id}" tabindex="0">
                            <input class="review-check" type="checkbox" value="${r.id}"
                                   aria-label="选择 ${fn:escapeXml(r.title)}">
                            <div style="min-width:0">
                                <div class="review-item-title"><c:out value="${r.title}"/></div>
                                <div class="review-item-meta">
                                    <span><c:out value="${r.authorName}"/></span>
                                    <span><c:out value="${empty r.categoryName ? '未分类' : r.categoryName}"/></span>
                                    <span>${fn:substring(fn:replace(r.submitTime, 'T', ' '), 0, 16)}</span>
                                </div>
                            </div>
                        </li>
                    </c:forEach>
                </ul>

                <div class="qx-empty queue-empty" id="queue-empty" style="padding:48px 12px;${empty queue.list ? '' : 'display:none'}">
                    <h2>队列清空了</h2>
                    <p>新的内容提交后会出现在这里。</p>
                </div>

                <c:if test="${pages > 1}">
                    <nav class="review-pager" aria-label="审核队列分页">
                        <c:choose>
                            <c:when test="${page > 1}">
                                <c:url var="prevUrl" value="/admin/reviews">
                                    <c:param name="page" value="${page - 1}"/>
                                    <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                                    <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}"/></c:if>
                                </c:url>
                                <a class="qx-btn qx-btn-ghost" href="${prevUrl}">上一页</a>
                            </c:when>
                            <c:otherwise>
                                <span class="qx-btn qx-btn-ghost" aria-disabled="true">上一页</span>
                            </c:otherwise>
                        </c:choose>
                        <span class="muted">${page} / ${pages}</span>
                        <c:choose>
                            <c:when test="${page < pages}">
                                <c:url var="nextUrl" value="/admin/reviews">
                                    <c:param name="page" value="${page + 1}"/>
                                    <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                                    <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}"/></c:if>
                                </c:url>
                                <a class="qx-btn qx-btn-ghost" href="${nextUrl}">下一页</a>
                            </c:when>
                            <c:otherwise>
                                <span class="qx-btn qx-btn-ghost" aria-disabled="true">下一页</span>
                            </c:otherwise>
                        </c:choose>
                    </nav>
                </c:if>
            </section>

            <section class="review-detail" id="review-detail" aria-live="polite">
                <div class="review-placeholder">
                    从左侧选择一篇内容查看详情
                </div>
            </section>
        </div>
    </main>
</div>

<dialog class="qx-dialog" id="reject-dialog">
    <form method="dialog">
        <div class="dialog-head">
            <h2 id="reject-title">驳回内容</h2>
            <button class="icon-btn" value="cancel" aria-label="关闭">
                <svg class="icon icon-sm" aria-hidden="true"><use href="#i-x"/></svg>
            </button>
        </div>
        <div class="dialog-body">
            <label class="qx-field">
                <span>驳回理由</span>
                <textarea id="reject-reason" maxlength="500" placeholder="写清楚需要修改的地方"></textarea>
                <span class="hint">1–500 字，会随站内通知发给作者。</span>
            </label>
        </div>
        <div class="dialog-foot">
            <button class="qx-btn qx-btn-fill" value="cancel">取消</button>
            <button class="qx-btn qx-btn-primary" value="confirm" id="reject-confirm" type="button">确定驳回</button>
        </div>
    </form>
</dialog>

<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
