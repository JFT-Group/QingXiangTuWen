(function () {
    "use strict";

    const body = document.getElementById("user-body");
    if (!body) {
        return;
    }
    const base = QX.ctx + "/api/v1/admin/users";

    const userDialog = document.getElementById("user-dialog");
    const userTitle = document.getElementById("user-dialog-title");
    const idInput = document.getElementById("user-id");
    const usernameInput = document.getElementById("user-username");
    const usernameText = document.getElementById("user-username-text");
    const passwordInput = document.getElementById("user-password");
    const passwordField = document.getElementById("user-password-field");
    const nicknameInput = document.getElementById("user-nickname");
    const roleInput = document.getElementById("user-role");
    const roleField = document.getElementById("user-role-field");
    const userSave = document.getElementById("user-save");

    const permDialog = document.getElementById("perm-dialog");
    const permTitle = document.getElementById("perm-title");
    const permTarget = document.getElementById("perm-target");
    const permUserId = document.getElementById("perm-user-id");
    const permGrid = document.getElementById("perm-grid");
    const permSave = document.getElementById("perm-save");

    const reasonDialog = document.getElementById("reason-dialog");
    const reasonTitle = document.getElementById("reason-title");
    const reasonText = document.getElementById("reason-text");
    const reasonSave = document.getElementById("reason-save");

    let reasonResolve = null;

    function askReason(title) {
        reasonTitle.textContent = title;
        reasonText.value = "";
        reasonDialog.showModal();
        return new Promise(function (resolve) {
            reasonResolve = resolve;
        });
    }

    reasonSave.addEventListener("click", function () {
        const value = reasonText.value.trim();
        if (!value) {
            QX.toast("理由必填", "error");
            return;
        }
        reasonDialog.close();
        if (reasonResolve) {
            reasonResolve(value);
            reasonResolve = null;
        }
    });
    reasonDialog.addEventListener("close", function () {
        if (reasonResolve) {
            reasonResolve(null);
            reasonResolve = null;
        }
    });

    /* ---------------- 列表局部刷新（输入即筛，无查询按钮） ---------------- */

    const filterForm = document.getElementById("user-filter");
    const keywordInput = document.getElementById("user-keyword");
    const roleFilter = document.getElementById("user-role-filter");
    const statusFilter = document.getElementById("user-status-filter");
    const totalLabel = document.getElementById("user-total");
    const prevLink = document.getElementById("user-prev");
    const nextLink = document.getElementById("user-next");
    const emptyBox = document.getElementById("user-empty");
    const PAGE_SIZE = 20;

    let page = 1;
    let seq = 0;

    function currentFilters() {
        return {
            keyword: keywordInput ? keywordInput.value.trim() : "",
            roleCode: roleFilter ? roleFilter.value : "",
            status: statusFilter ? statusFilter.value : ""
        };
    }

    function queryParams(targetPage) {
        const filters = currentFilters();
        const params = new URLSearchParams();
        params.set("page", String(Math.max(1, targetPage)));
        params.set("size", String(PAGE_SIZE));
        if (filters.keyword) {
            params.set("keyword", filters.keyword);
        }
        if (filters.roleCode) {
            params.set("roleCode", filters.roleCode);
        }
        if (filters.status) {
            params.set("status", filters.status);
        }
        return params;
    }

    function syncUrl() {
        const url = QX.ctx + "/admin/users?" + queryParams(page).toString();
        window.history.replaceState(null, "", url);
    }

    function renderPager(total) {
        const pages = Math.max(1, Math.ceil(total / PAGE_SIZE));
        if (totalLabel) {
            totalLabel.textContent = String(total);
        }
        if (prevLink) {
            prevLink.hidden = page <= 1;
            prevLink.href = QX.ctx + "/admin/users?" + queryParams(page - 1).toString();
        }
        if (nextLink) {
            nextLink.hidden = page >= pages;
            nextLink.href = QX.ctx + "/admin/users?" + queryParams(page + 1).toString();
        }
    }

    function tag(chip) {
        const span = document.createElement("span");
        span.className = "perm-tag";
        span.title = chip.name || "";
        span.textContent = chip.shortName || chip.name || "";
        return span;
    }

    function actionButton(act, iconName, label, danger) {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "qx-icon-btn" + (danger ? " qx-btn-danger" : "");
        button.dataset.act = act;
        button.title = label;
        button.setAttribute("aria-label", label);
        button.innerHTML = '<svg class="icon icon-sm" aria-hidden="true"><use href="#i-'
            + iconName + '"/></svg>';
        return button;
    }

    function renderRow(row) {
        const tr = document.createElement("tr");
        tr.dataset.id = String(row.id);
        tr.dataset.username = row.username || "";
        tr.dataset.nickname = row.nickname || "";
        tr.dataset.role = row.roleCode || "";
        tr.dataset.status = row.status || "ACTIVE";

        const username = document.createElement("td");
        username.className = "cell-account cell-nowrap";
        username.title = row.username || "";
        const strong = document.createElement("strong");
        strong.textContent = row.username || "";
        username.appendChild(strong);

        const nickname = document.createElement("td");
        nickname.className = "col-nick";
        nickname.title = row.nickname || "";
        nickname.textContent = row.nickname || "";

        const role = document.createElement("td");
        role.className = "col-role";
        role.textContent = row.roleName || row.roleCode || "";

        const perms = document.createElement("td");
        perms.className = "perm-cell";
        const chips = row.permissionChips || [];
        if (chips.length === 0) {
            const none = document.createElement("span");
            none.className = "perm-none";
            none.textContent = "无（仅浏览与互动）";
            perms.appendChild(none);
        } else {
            chips.forEach(function (chip) {
                perms.appendChild(tag(chip));
            });
        }

        const status = document.createElement("td");
        const chip = document.createElement("span");
        chip.className = "cat-status" + (row.status === "DISABLED" ? " is-off" : "");
        const dot = document.createElement("span");
        dot.className = "dot";
        chip.appendChild(dot);
        chip.appendChild(document.createTextNode(row.status === "ACTIVE" ? "正常" : "已停用"));
        status.appendChild(chip);
        if (row.status === "DISABLED" && row.statusReason) {
            const why = document.createElement("span");
            why.className = "perm-none";
            why.textContent = row.statusReason;
            status.appendChild(why);
        }

        const created = document.createElement("td");
        created.className = "cat-count cell-time";
        created.textContent = row.createTimeText || "";

        const actions = document.createElement("td");
        const wrap = document.createElement("div");
        wrap.className = "cat-actions";
        wrap.appendChild(actionButton("permissions", "shield", "权限", false));
        wrap.appendChild(actionButton("edit", "edit", "编辑", false));
        wrap.appendChild(actionButton("status",
            row.status === "ACTIVE" ? "x" : "check",
            row.status === "ACTIVE" ? "停用" : "启用", false));
        wrap.appendChild(actionButton("delete", "trash", "删除", true));
        actions.appendChild(wrap);

        tr.appendChild(username);
        tr.appendChild(nickname);
        tr.appendChild(role);
        tr.appendChild(perms);
        tr.appendChild(status);
        tr.appendChild(created);
        tr.appendChild(actions);
        return tr;
    }

    async function refresh(targetPage) {
        page = Math.max(1, targetPage || page);
        const mine = ++seq;
        try {
            const data = await QX.api(base + "?" + queryParams(page).toString());
            if (mine !== seq) {
                return;
            }
            const list = data.list || [];
            body.textContent = "";
            list.forEach(function (row) {
                body.appendChild(renderRow(row));
            });
            if (emptyBox) {
                emptyBox.hidden = list.length > 0;
            }
            renderPager(data.total || 0);
            syncUrl();
            if (list.length === 0 && page > 1) {
                page -= 1;
                await refresh(page);
            }
        } catch (error) {
            QX.toast(error.message || "加载失败", "error");
        }
    }

    const filterNow = function () {
        refresh(1);
    };
    const filterSoon = typeof QX.debounce === "function" ? QX.debounce(filterNow, 280) : filterNow;

    if (keywordInput) {
        keywordInput.addEventListener("input", filterSoon);
    }
    if (roleFilter) {
        roleFilter.addEventListener("change", filterNow);
    }
    if (statusFilter) {
        statusFilter.addEventListener("change", filterNow);
    }
    if (filterForm) {
        filterForm.addEventListener("submit", function (event) {
            event.preventDefault();
            filterNow();
        });
    }
    renderPager(Number(totalLabel ? totalLabel.textContent : 0) || 0);

    /* ---------------- 新增 / 编辑 ---------------- */

    document.getElementById("user-add").addEventListener("click", function () {
        userTitle.textContent = "新增账号";
        idInput.value = "";
        usernameInput.hidden = false;
        usernameText.hidden = true;
        usernameInput.value = "";
        passwordInput.value = "";
        nicknameInput.value = "";
        roleInput.value = "READER";
        passwordField.hidden = false;
        roleField.hidden = false;
        userDialog.showModal();
    });

    function openEdit(tr) {
        userTitle.textContent = "编辑账号";
        idInput.value = tr.dataset.id;
        usernameInput.hidden = true;
        usernameText.hidden = false;
        usernameText.textContent = tr.dataset.username || "";
        nicknameInput.value = tr.dataset.nickname;
        passwordField.hidden = true;
        roleField.hidden = true;
        userDialog.showModal();
    }

    userSave.addEventListener("click", async function () {
        const id = idInput.value;
        const busy = QX.busy(id ? "保存中…" : "创建中…");
        try {
            if (id) {
                await QX.api(base + "/" + id, {
                    method: "PUT",
                    body: {nickname: nicknameInput.value.trim()}
                });
                QX.toast("已保存");
            } else {
                await QX.api(base, {
                    method: "POST",
                    body: {
                        username: usernameInput.value.trim(),
                        nickname: nicknameInput.value.trim(),
                        password: passwordInput.value,
                        roleCode: roleInput.value
                    }
                });
                QX.toast("账号已创建");
            }
            userDialog.close();
            await refresh();
        } catch (error) {
            QX.toast(error.message || "保存失败", "error");
        } finally {
            busy.done();
        }
    });

    /* ---------------- 权限矩阵 ---------------- */

    async function openPermissions(tr) {
        const id = tr.dataset.id;
        permUserId.value = id;
        permTitle.textContent = "授予权限 · " + tr.dataset.username;
        permTarget.textContent = "初始角色 " + (tr.dataset.role || "")
            + "；勾选后立即生效，对方旧会话会被踢下线，需要重新登录。";
        try {
            const list = await QX.api(base + "/" + id + "/permissions");
            permGrid.querySelectorAll(".perm-item").forEach(function (item) {
                const checkbox = item.querySelector("input[type=checkbox]");
                const found = list.find(function (perm) {
                    return perm.code === checkbox.value;
                });
                checkbox.checked = !!(found && found.granted);
            });
            permDialog.showModal();
        } catch (error) {
            QX.toast(error.message || "读取权限失败", "error");
        }
    }

    permSave.addEventListener("click", async function () {
        const id = permUserId.value;
        const codes = [];
        permGrid.querySelectorAll("input[type=checkbox]:checked").forEach(function (input) {
            codes.push(input.value);
        });
        const busy = QX.busy("保存权限…");
        try {
            await QX.api(base + "/" + id + "/permissions", {
                method: "PUT",
                body: {codes: codes}
            });
            permDialog.close();
            QX.toast("权限已更新");
            await refresh();
        } catch (error) {
            QX.toast(error.message || "保存失败", "error");
        } finally {
            busy.done();
        }
    });

    /* ---------------- 停用 / 启用 / 删除 ---------------- */

    async function toggleStatus(tr) {
        const id = tr.dataset.id;
        if (tr.dataset.status === "ACTIVE") {
            const reason = await askReason("停用账号 · " + tr.dataset.username);
            if (!reason) {
                return;
            }
            await sendStatus(id, "DISABLED", reason);
        } else {
            const ok = await QX.confirm("启用后该账号可以立即登录，确定吗？",
                {title: "启用账号"});
            if (!ok) {
                return;
            }
            await sendStatus(id, "ACTIVE", null);
        }
    }

    async function sendStatus(id, status, reason) {
        const busy = QX.busy("处理中…");
        try {
            await QX.api(base + "/" + id + "/status", {
                method: "PUT",
                body: {status: status, reason: reason}
            });
            QX.toast(status === "DISABLED" ? "已停用" : "已启用");
            await refresh();
        } catch (error) {
            QX.toast(error.message || "操作失败", "error");
        } finally {
            busy.done();
        }
    }

    async function removeUser(tr) {
        const reason = await askReason("删除账号 · " + tr.dataset.username);
        if (!reason) {
            return;
        }
        const busy = QX.busy("删除中…");
        try {
            await QX.api(base + "/" + tr.dataset.id + "?reason=" + encodeURIComponent(reason), {
                method: "DELETE"
            });
            QX.toast("已删除");
            await refresh();
        } catch (error) {
            QX.toast(error.message || "删除失败", "error");
        } finally {
            busy.done();
        }
    }

    body.addEventListener("click", function (event) {
        const button = event.target.closest("button[data-act]");
        if (!button) {
            return;
        }
        const tr = button.closest("tr");
        if (!tr) {
            return;
        }
        const act = button.dataset.act;
        if (act === "edit") {
            openEdit(tr);
        } else if (act === "permissions") {
            openPermissions(tr);
        } else if (act === "status") {
            toggleStatus(tr);
        } else if (act === "delete") {
            removeUser(tr);
        }
    });
})();
