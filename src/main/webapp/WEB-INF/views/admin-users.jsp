<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="admin-users"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>账号与权限 · 轻享图文</title>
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
                <h1>账号与权限</h1>
                <button class="qx-btn qx-btn-primary" type="button" id="user-add">
                    <svg class="icon icon-sm" aria-hidden="true"><use href="#i-plus"/></svg>
                    新增账号
                </button>
            </div>

            <form class="admin-filter" method="get" action="${ctx}/admin/users" id="user-filter" autocomplete="off">
                <label class="qx-field qx-field-search">
                    <span>关键词</span>
                    <input type="search" name="keyword" id="user-keyword" value="${fn:escapeXml(keyword)}"
                           placeholder="用户名或昵称">
                </label>
                <label class="qx-field">
                    <span>初始角色</span>
                    <select name="roleCode" id="user-role-filter">
                        <option value="">全部</option>
                        <option value="READER" ${roleCode == 'READER' ? 'selected' : ''}>阅读者</option>
                        <option value="CREATOR" ${roleCode == 'CREATOR' ? 'selected' : ''}>创作者</option>
                        <option value="REVIEWER" ${roleCode == 'REVIEWER' ? 'selected' : ''}>审核者</option>
                    </select>
                </label>
                <label class="qx-field">
                    <span>状态</span>
                    <select name="status" id="user-status-filter">
                        <option value="">全部</option>
                        <option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>正常</option>
                        <option value="DISABLED" ${status == 'DISABLED' ? 'selected' : ''}>已停用</option>
                    </select>
                </label>
            </form>

            <p class="admin-hint">
                鉴权只看「权限」列：新账号默认零权限（阅读者级别），勾选后立即生效、对方旧会话自动失效。
            </p>

            <div class="cat-table-wrap">
                <table class="cat-table admin-table users-table">
                    <thead>
                    <tr>
                        <th class="cell-account" style="width:116px">账号</th>
                        <th class="col-nick" style="width:92px">昵称</th>
                        <th class="col-role" style="width:80px">初始角色</th>
                        <th style="width:calc(100% - 694px)">权限</th>
                        <th style="width:84px">状态</th>
                        <th class="cell-time" style="width:168px">注册时间</th>
                        <th style="width:154px;text-align:right">操作</th>
                    </tr>
                    </thead>
                    <tbody id="user-body">
                    <c:forEach var="row" items="${users}">
                        <tr data-id="${row.id}"
                            data-username="${fn:escapeXml(row.username)}"
                            data-nickname="${fn:escapeXml(row.nickname)}"
                            data-role="${row.roleCode}"
                            data-status="${row.status}">
                            <td class="cell-account cell-nowrap" title="${fn:escapeXml(row.username)}"><strong><c:out value="${row.username}"/></strong></td>
                            <td class="cell-nick" title="${fn:escapeXml(row.nickname)}"><c:out value="${row.nickname}"/></td>
                            <td class="cell-nowrap"><c:out value="${row.roleName}"/></td>
                            <td class="perm-cell">
                                <c:choose>
                                    <c:when test="${empty row.permissionChips}">
                                        <span class="perm-none">无（仅浏览与互动）</span>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="chip" items="${row.permissionChips}">
                                            <span class="perm-tag" title="${fn:escapeXml(chip.name)}">${fn:escapeXml(chip.shortName)}</span>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td class="cell-nowrap">
                                <span class="cat-status ${row.status == 'DISABLED' ? 'is-off' : ''}">
                                    <span class="dot"></span>
                                    ${row.status == 'ACTIVE' ? '正常' : '已停用'}
                                </span>
                                <c:if test="${row.status == 'DISABLED' && not empty row.statusReason}">
                                    <span class="perm-none" title="${fn:escapeXml(row.statusReason)}"><c:out value="${row.statusReason}"/></span>
                                </c:if>
                            </td>
                            <td class="cat-count cell-nowrap">${row.createTimeText}</td>
                            <td>
                                <div class="cat-actions">
                                    <button class="qx-icon-btn" type="button" data-act="permissions"
                                            title="权限" aria-label="权限">
                                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-shield"/></svg>
                                    </button>
                                    <button class="qx-icon-btn" type="button" data-act="edit"
                                            title="编辑" aria-label="编辑">
                                        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-edit"/></svg>
                                    </button>
                                    <button class="qx-icon-btn" type="button" data-act="status"
                                            title="${row.status == 'ACTIVE' ? '停用' : '启用'}"
                                            aria-label="${row.status == 'ACTIVE' ? '停用' : '启用'}">
                                        <svg class="icon icon-sm" aria-hidden="true">
                                            <use href="${row.status == 'ACTIVE' ? '#i-x' : '#i-check'}"/>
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

                <c:if test="${empty users}">
                    <div class="qx-empty" id="user-empty">
                        <h2>没有匹配的账号</h2>
                        <p>换个关键词，或在上方新增一个账号。</p>
                    </div>
                </c:if>
                <c:if test="${not empty users}">
                    <div class="qx-empty" id="user-empty" hidden>
                        <h2>没有匹配的账号</h2>
                        <p>换个关键词，或在上方新增一个账号。</p>
                    </div>
                </c:if>
            </div>

            <div class="admin-pager" id="user-pager">
                <span>共 <b id="user-total">${total}</b> 个账号</span>
                <a class="qx-btn qx-btn-fill" id="user-prev" href="#" hidden>上一页</a>
                <a class="qx-btn qx-btn-fill" id="user-next" href="#" hidden>下一页</a>
            </div>
        </div>
    </main>
</div>

<dialog class="qx-dialog" id="user-dialog">
    <form method="dialog" id="user-form">
        <div class="dialog-head">
            <h2 id="user-dialog-title">新增账号</h2>
            <button class="icon-btn" value="cancel" aria-label="关闭">
                <svg class="icon icon-sm" aria-hidden="true"><use href="#i-x"/></svg>
            </button>
        </div>
        <div class="dialog-body">
            <input type="hidden" id="user-id">
            <div class="qx-field">
                <span>用户名</span>
                <input type="text" id="user-username" maxlength="50" placeholder="4–50 位字母、数字或下划线">
                <div class="field-static" id="user-username-text" hidden></div>
            </div>
            <label class="qx-field" id="user-password-field">
                <span>初始密码</span>
                <input type="password" id="user-password" maxlength="72" autocomplete="new-password"
                       placeholder="6–72 位">
            </label>
            <label class="qx-field">
                <span>昵称</span>
                <input type="text" id="user-nickname" maxlength="50">
            </label>
            <label class="qx-field" id="user-role-field">
                <span>初始权限模板</span>
                <select id="user-role">
                    <option value="READER">阅读者（零权限，推荐）</option>
                    <option value="CREATOR">创作者（含发布四码）</option>
                    <option value="REVIEWER">审核者（含治理权限）</option>
                </select>
                <span class="hint">模板只决定初始授予，之后可按需增删。</span>
            </label>
        </div>
        <div class="dialog-foot">
            <button class="qx-btn qx-btn-fill" value="cancel">取消</button>
            <button class="qx-btn qx-btn-primary" type="button" id="user-save">保存</button>
        </div>
    </form>
</dialog>

<dialog class="qx-dialog" id="perm-dialog">
    <form method="dialog" id="perm-form">
        <div class="dialog-head">
            <h2 id="perm-title">授予权限</h2>
            <button class="icon-btn" value="cancel" aria-label="关闭">
                <svg class="icon icon-sm" aria-hidden="true"><use href="#i-x"/></svg>
            </button>
        </div>
        <div class="dialog-body">
            <input type="hidden" id="perm-user-id">
            <p class="admin-hint" id="perm-target"></p>
            <div class="perm-grid" id="perm-grid">
                <c:forEach var="perm" items="${catalog}">
                    <label class="perm-item" data-group="${fn:escapeXml(perm.group)}">
                        <input type="checkbox" value="${fn:escapeXml(perm.code)}">
                        <span class="perm-item-main">
                            <strong><c:out value="${perm.name}"/></strong>
                            <span class="hint"><c:out value="${perm.description}"/></span>
                        </span>
                    </label>
                </c:forEach>
            </div>
        </div>
        <div class="dialog-foot">
            <button class="qx-btn qx-btn-fill" value="cancel">取消</button>
            <button class="qx-btn qx-btn-primary" type="button" id="perm-save">保存权限</button>
        </div>
    </form>
</dialog>

<dialog class="qx-dialog" id="reason-dialog">
    <form method="dialog" id="reason-form">
        <div class="dialog-head">
            <h2 id="reason-title">填写理由</h2>
            <button class="icon-btn" value="cancel" aria-label="关闭">
                <svg class="icon icon-sm" aria-hidden="true"><use href="#i-x"/></svg>
            </button>
        </div>
        <div class="dialog-body">
            <label class="qx-field">
                <span>理由（必填，会写进操作日志）</span>
                <textarea id="reason-text" rows="3" maxlength="200"></textarea>
            </label>
        </div>
        <div class="dialog-foot">
            <button class="qx-btn qx-btn-fill" value="cancel">取消</button>
            <button class="qx-btn qx-btn-primary" type="button" id="reason-save">确定</button>
        </div>
    </form>
</dialog>

<%@ include file="common/b-mobile-nav.jspf" %>
<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
