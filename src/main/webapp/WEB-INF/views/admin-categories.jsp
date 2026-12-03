<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="categories"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>分类管理 · 轻享图文</title>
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
                <h1>分类管理</h1>
                <button class="qx-btn qx-btn-primary" type="button" id="add-root">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-plus"/></svg>
                    新增根分类
                </button>
            </div>

            <div class="cat-table-wrap">
                <table class="cat-table">
                    <thead>
                    <tr>
                        <th style="width:42%">分类</th>
                        <th>状态</th>
                        <th>内容</th>
                        <th>排序</th>
                        <th style="text-align:right">操作</th>
                    </tr>
                    </thead>
                    <tbody id="cat-body">
                    <c:forEach var="row" items="${rows}">
                        <tr data-id="${row.id}"
                            data-name="${fn:escapeXml(row.name)}"
                            data-level="${row.level}"
                            data-parent="${row.parentId}"
                            data-sort="${row.sort}"
                            data-status="${row.status}">
                            <td>
                                <div class="cat-name" style="padding-left:${(row.level - 1) * 20}px">
                                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-folder"/></svg>
                                    <strong><c:out value="${row.name}"/></strong>
                                </div>
                            </td>
                            <td>
                                <span class="cat-status ${row.status == 'DISABLED' ? 'is-off' : ''}">
                                    <span class="dot"></span>
                                    ${row.status == 'ENABLED' ? '启用' : '停用'}
                                </span>
                            </td>
                            <td class="cat-count">${row.articleCount}</td>
                            <td class="cat-count">${row.sort}</td>
                            <td>
                                <div class="cat-actions">
                                    <c:if test="${row.level < 5}">
                                        <button class="qx-icon-btn" type="button" data-act="add"
                                                title="新增子分类" aria-label="新增子分类">
                                            <svg class="icon icon-sm" aria-hidden="true"><use href="#i-plus"/></svg>
                                        </button>
                                    </c:if>
                                    <button class="qx-icon-btn" type="button" data-act="edit"
                                            title="编辑" aria-label="编辑">
                                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-edit"/></svg>
                                    </button>
                                    <button class="qx-icon-btn" type="button" data-act="up"
                                            title="上移" aria-label="上移">
                                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-up"/></svg>
                                    </button>
                                    <button class="qx-icon-btn" type="button" data-act="down"
                                            title="下移" aria-label="下移">
                                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-down"/></svg>
                                    </button>
                                    <button class="qx-icon-btn" type="button" data-act="status"
                                            title="${row.status == 'ENABLED' ? '停用' : '启用'}"
                                            aria-label="${row.status == 'ENABLED' ? '停用' : '启用'}">
                                        <svg class="icon icon-sm" aria-hidden="true">
                                            <use href="${row.status == 'ENABLED' ? '#i-x' : '#i-check'}"/>
                                        </svg>
                                    </button>
                                    <button class="qx-icon-btn qx-btn-danger" type="button" data-act="delete"
                                            title="删除" aria-label="删除">
                                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-trash"/></svg>
                                    </button>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>

                <c:if test="${empty rows}">
                    <div class="qx-empty">
                        <h2>还没有分类</h2>
                        <p>先建一个根分类，再往下加子分类。</p>
                    </div>
                </c:if>
            </div>
        </div>
    </main>
</div>

<dialog class="qx-dialog" id="cat-dialog">
    <form method="dialog" id="cat-form">
        <div class="dialog-head">
            <h2 id="cat-dialog-title">新增分类</h2>
            <button class="icon-btn" value="cancel" aria-label="关闭">
                <svg class="icon icon-sm" aria-hidden="true"><use href="#i-x"/></svg>
            </button>
        </div>
        <div class="dialog-body">
            <input type="hidden" id="cat-id">
            <label class="qx-field">
                <span>父分类</span>
                <select id="cat-parent">
                    <option value="0">根分类</option>
                    <c:forEach var="row" items="${rows}">
                        <c:if test="${row.level < 5}">
                            <option value="${row.id}">
                                <c:forEach begin="1" end="${row.level - 1}">&nbsp;&nbsp;</c:forEach>
                                <c:out value="${row.name}"/>
                            </option>
                        </c:if>
                    </c:forEach>
                </select>
            </label>
            <label class="qx-field">
                <span>名称</span>
                <input type="text" id="cat-name" maxlength="30" placeholder="例如：探店">
            </label>
            <label class="qx-field">
                <span>排序</span>
                <input type="number" id="cat-sort" value="0" step="1">
                <span class="hint">数字越小越靠前。</span>
            </label>
        </div>
        <div class="dialog-foot">
            <button class="qx-btn qx-btn-fill" value="cancel">取消</button>
            <button class="qx-btn qx-btn-primary" type="button" id="cat-save">保存</button>
        </div>
    </form>
</dialog>

<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
