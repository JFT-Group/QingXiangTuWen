<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="admin-logs"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>操作日志 · 轻享图文</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <link rel="stylesheet" href="${ctx}/static/css/b.css">
</head>
<body class="qx-app">
<%@ include file="common/b-sprite.jspf" %>
<%@ include file="common/b-topbar.jspf" %>

<div class="qx-shell">
    <%@ include file="common/b-sidebar.jspf" %>

    <main class="qx-main">
        <div class="cat-shell">
            <div class="cat-head">
                <h1>操作日志</h1>
                <span class="admin-hint">只追加、不可编辑或删除。</span>
            </div>

            <form class="admin-filter" method="get" action="${ctx}/admin/logs" id="log-filter">
                <label class="qx-field">
                    <span>开始日期</span>
                    <input type="date" name="from" id="log-from" value="${fn:escapeXml(from)}">
                </label>
                <label class="qx-field">
                    <span>结束日期</span>
                    <input type="date" name="to" id="log-to" value="${fn:escapeXml(to)}">
                </label>
                <label class="qx-field">
                    <span>动作</span>
                    <select name="action" id="log-action">
                        <option value="">全部</option>
                        <option value="LOGIN" data-target="USER" ${action == 'LOGIN' ? 'selected' : ''}>登录</option>
                        <option value="LOGOUT" data-target="USER" ${action == 'LOGOUT' ? 'selected' : ''}>退出</option>
                        <option value="ARTICLE_APPROVE" data-target="ARTICLE" ${action == 'ARTICLE_APPROVE' ? 'selected' : ''}>文章通过</option>
                        <option value="ARTICLE_REJECT" data-target="ARTICLE" ${action == 'ARTICLE_REJECT' ? 'selected' : ''}>文章驳回</option>
                        <option value="ARTICLE_UNPUBLISH" data-target="ARTICLE" ${action == 'ARTICLE_UNPUBLISH' ? 'selected' : ''}>文章下架</option>
                        <option value="ARTICLE_REPUBLISH" data-target="ARTICLE" ${action == 'ARTICLE_REPUBLISH' ? 'selected' : ''}>文章重新上架</option>
                        <option value="ARTICLE_DELETE" data-target="ARTICLE" ${action == 'ARTICLE_DELETE' ? 'selected' : ''}>文章删除</option>
                        <option value="COMMENT_HIDE" data-target="COMMENT" ${action == 'COMMENT_HIDE' ? 'selected' : ''}>评论隐藏</option>
                        <option value="COMMENT_RESTORE" data-target="COMMENT" ${action == 'COMMENT_RESTORE' ? 'selected' : ''}>评论恢复</option>
                        <option value="COMMENT_DELETE" data-target="COMMENT" ${action == 'COMMENT_DELETE' ? 'selected' : ''}>评论删除</option>
                        <option value="CATEGORY_CREATE" data-target="CATEGORY" ${action == 'CATEGORY_CREATE' ? 'selected' : ''}>分类新增</option>
                        <option value="CATEGORY_UPDATE" data-target="CATEGORY" ${action == 'CATEGORY_UPDATE' ? 'selected' : ''}>分类编辑</option>
                        <option value="CATEGORY_SORT" data-target="CATEGORY" ${action == 'CATEGORY_SORT' ? 'selected' : ''}>分类排序</option>
                        <option value="CATEGORY_STATUS" data-target="CATEGORY" ${action == 'CATEGORY_STATUS' ? 'selected' : ''}>分类启停</option>
                        <option value="CATEGORY_DELETE" data-target="CATEGORY" ${action == 'CATEGORY_DELETE' ? 'selected' : ''}>分类删除</option>
                        <option value="USER_CREATE" data-target="USER" ${action == 'USER_CREATE' ? 'selected' : ''}>账号新增</option>
                        <option value="USER_UPDATE" data-target="USER" ${action == 'USER_UPDATE' ? 'selected' : ''}>账号编辑</option>
                        <option value="USER_DISABLE" data-target="USER" ${action == 'USER_DISABLE' ? 'selected' : ''}>账号停用</option>
                        <option value="USER_ENABLE" data-target="USER" ${action == 'USER_ENABLE' ? 'selected' : ''}>账号启用</option>
                        <option value="USER_PERMISSION_UPDATE" data-target="USER" ${action == 'USER_PERMISSION_UPDATE' ? 'selected' : ''}>权限调整</option>
                        <option value="USER_DELETE" data-target="USER" ${action == 'USER_DELETE' ? 'selected' : ''}>账号删除</option>
                    </select>
                </label>
                <label class="qx-field">
                    <span>对象</span>
                    <select name="targetType" id="log-target">
                        <option value="">全部</option>
                        <option value="ARTICLE" ${targetType == 'ARTICLE' ? 'selected' : ''}>文章</option>
                        <option value="COMMENT" ${targetType == 'COMMENT' ? 'selected' : ''}>评论</option>
                        <option value="CATEGORY" ${targetType == 'CATEGORY' ? 'selected' : ''}>分类</option>
                        <option value="USER" ${targetType == 'USER' ? 'selected' : ''}>账号</option>
                    </select>
                </label>
                <label class="qx-field">
                    <span>操作人 ID</span>
                    <input type="number" name="operatorId" id="log-operator" min="1"
                           value="${operatorId == null ? '' : operatorId}" placeholder="可选">
                </label>
            </form>

            <div class="cat-table-wrap">
                <table class="cat-table admin-table log-table">
                    <thead>
                    <tr>
                        <th class="cell-time" style="width:200px">时间</th>
                        <th class="col-operator" style="width:104px">操作人</th>
                        <th style="width:96px">动作</th>
                        <th style="width:116px">对象</th>
                        <th style="width:72px">结果</th>
                        <th style="width:calc(100% - 704px)">理由 / 详情</th>
                        <th class="col-ip" style="width:116px">IP</th>
                    </tr>
                    </thead>
                    <tbody id="log-body">
                    <c:forEach var="row" items="${logs}">
                        <tr>
                            <td class="cat-count cell-nowrap">${row.createTimeText}</td>
                            <td>
                                <c:out value="${empty row.operatorName ? row.operatorId : row.operatorName}"/>
                            </td>
                            <td class="cell-nowrap" title="${fn:escapeXml(row.action)}">
                                <span class="perm-tag">${fn:escapeXml(row.actionText)}</span>
                            </td>
                            <td class="cat-count cell-nowrap">
                                ${fn:escapeXml(row.targetTypeText)}<c:if test="${row.targetId > 0}"> #${row.targetId}</c:if>
                            </td>
                            <td>
                                <span class="cat-status ${row.result == 'FAIL' ? 'is-off' : ''}">
                                    <span class="dot"></span>${fn:escapeXml(row.resultText)}
                                </span>
                            </td>
                            <td>
                                <c:if test="${not empty row.reason}">
                                    <div><c:out value="${row.reason}"/></div>
                                </c:if>
                                <c:if test="${not empty row.detail}">
                                    <span class="perm-none"><c:out value="${row.detail}"/></span>
                                </c:if>
                            </td>
                            <td class="cat-count"><c:out value="${row.ip}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>

                <c:if test="${empty logs}">
                    <div class="qx-empty" id="log-empty">
                        <h2>这段时间没有记录</h2>
                        <p>换一个时间范围，或先完成一次审核 / 账号 / 分类操作。</p>
                    </div>
                </c:if>
                <c:if test="${not empty logs}">
                    <div class="qx-empty" id="log-empty" hidden>
                        <h2>这段时间没有记录</h2>
                        <p>换一个时间范围，或先完成一次审核 / 账号 / 分类操作。</p>
                    </div>
                </c:if>
            </div>

            <div class="admin-pager" id="log-pager">
                <span>共 <b id="log-total">${total}</b> 条</span>
                <a class="qx-btn qx-btn-fill" id="log-prev" href="#" hidden>上一页</a>
                <a class="qx-btn qx-btn-fill" id="log-next" href="#" hidden>下一页</a>
            </div>
        </div>
    </main>
</div>

<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
