<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageScript" value="password"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${fn:escapeXml(csrfToken)}">
    <meta name="ctx" content="${ctx}">
    <title>修改密码 · 轻享图文</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <link rel="stylesheet" href="${ctx}/static/css/b.css">
</head>
<body class="qx-app">
<%@ include file="common/b-sprite.jspf" %>

<header class="qx-topbar qx-topbar-edit">
    <a class="qx-back" href="${ctx}/me">
        <svg class="icon icon-sm" aria-hidden="true"><use href="#i-chevron-left"/></svg>
        <span>账号中心</span>
    </a>
    <span class="muted" style="font-size:13px">修改密码</span>
    <div class="qx-top-actions"></div>
</header>

<main class="account" style="max-width:560px">
    <section class="panel" aria-labelledby="pwd-title">
        <h1 id="pwd-title" style="font-size:18px;font-weight:600;margin:0 0 6px">修改密码</h1>
        <p class="muted" style="margin:0 0 4px">
            改完会用新密码重新登录；这台设备和其他设备上的旧登录状态都会失效。
        </p>
        <form class="account-form" id="password-form" novalidate>
            <label for="pwd-old">
                原密码
                <input id="pwd-old" name="oldPassword" type="password" maxlength="72"
                       autocomplete="current-password" required>
            </label>
            <label for="pwd-new">
                新密码
                <input id="pwd-new" name="newPassword" type="password" minlength="6" maxlength="72"
                       autocomplete="new-password" required>
                <span class="muted">6–72 位，不能与原密码相同。</span>
            </label>
            <label for="pwd-confirm">
                确认新密码
                <input id="pwd-confirm" type="password" minlength="6" maxlength="72"
                       autocomplete="new-password" required>
            </label>
            <div class="form-actions">
                <a class="qx-btn qx-btn-ghost" href="${ctx}/me">取消</a>
                <button class="qx-btn qx-btn-primary" type="submit" id="pwd-save">修改密码</button>
            </div>
        </form>
    </section>
</main>

<%@ include file="common/b-scripts.jspf" %>
</body>
</html>
