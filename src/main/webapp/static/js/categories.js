(function () {
    "use strict";

    const body = document.getElementById("cat-body");
    if (!body) {
        return;
    }
    const dialog = document.getElementById("cat-dialog");
    const title = document.getElementById("cat-dialog-title");
    const idInput = document.getElementById("cat-id");
    const parentSelect = document.getElementById("cat-parent");
    const nameInput = document.getElementById("cat-name");
    const sortInput = document.getElementById("cat-sort");
    const saveButton = document.getElementById("cat-save");
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    function flatten(nodes, out) {
        (nodes || []).forEach(function (node) {
            out.push(node);
            flatten(node.children, out);
        });
    }

    function buildButton(act, iconName, label, danger) {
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

    function buildRow(row) {
        const tr = document.createElement("tr");
        tr.dataset.id = String(row.id);
        tr.dataset.name = row.name || "";
        tr.dataset.level = String(row.level || 1);
        tr.dataset.parent = String(row.parentId || 0);
        tr.dataset.sort = String(row.sort || 0);
        tr.dataset.status = row.status || "ENABLED";
        tr.dataset.flipId = "cat-" + row.id;

        const nameCell = document.createElement("td");
        const nameWrap = document.createElement("div");
        nameWrap.className = "cat-name";
        nameWrap.style.paddingLeft = ((Number(row.level || 1) - 1) * 20) + "px";
        nameWrap.innerHTML = '<svg class="icon icon-sm" aria-hidden="true"><use href="#i-folder"/></svg>';
        const strong = document.createElement("strong");
        strong.textContent = row.name || "";
        nameWrap.appendChild(strong);
        nameCell.appendChild(nameWrap);

        const statusCell = document.createElement("td");
        const chip = document.createElement("span");
        chip.className = "cat-status" + (row.status === "DISABLED" ? " is-off" : "");
        const dot = document.createElement("span");
        dot.className = "dot";
        chip.appendChild(dot);
        chip.appendChild(document.createTextNode(row.status === "ENABLED" ? "启用" : "停用"));
        statusCell.appendChild(chip);

        const countCell = document.createElement("td");
        countCell.className = "cat-count";
        countCell.textContent = String(row.articleCount == null ? 0 : row.articleCount);

        const sortCell = document.createElement("td");
        sortCell.className = "cat-count";
        sortCell.textContent = String(row.sort == null ? 0 : row.sort);

        const actionsCell = document.createElement("td");
        const actions = document.createElement("div");
        actions.className = "cat-actions";
        if (Number(row.level) < 5) {
            actions.appendChild(buildButton("add", "plus", "新增子分类", false));
        }
        actions.appendChild(buildButton("edit", "edit", "编辑", false));
        actions.appendChild(buildButton("up", "up", "上移", false));
        actions.appendChild(buildButton("down", "down", "下移", false));
        const enabled = row.status === "ENABLED";
        actions.appendChild(buildButton("status", enabled ? "x" : "check", enabled ? "停用" : "启用", false));
        actions.appendChild(buildButton("delete", "trash", "删除", true));
        actionsCell.appendChild(actions);

        tr.appendChild(nameCell);
        tr.appendChild(statusCell);
        tr.appendChild(countCell);
        tr.appendChild(sortCell);
        tr.appendChild(actionsCell);
        return tr;
    }

    function renderParentOptions(rows) {
        const current = parentSelect.value;
        const options = [{id: 0, level: 0, name: "根分类"}].concat(rows.filter(function (row) {
            return Number(row.level) < 5;
        }));
        parentSelect.innerHTML = "";
        options.forEach(function (row) {
            const option = document.createElement("option");
            option.value = String(row.id);
            const indent = row.level && row.level > 1 ? "\u00a0\u00a0".repeat(row.level - 1) : "";
            option.textContent = indent + row.name;
            parentSelect.appendChild(option);
        });
        if (Array.from(parentSelect.options).some(function (opt) { return opt.value === current; })) {
            parentSelect.value = current;
        }
        QX.syncSelect(parentSelect);
    }

    function renderRows(rows) {
        const fragment = document.createDocumentFragment();
        rows.forEach(function (row) {
            fragment.appendChild(buildRow(row));
        });
        body.replaceChildren(fragment);
        renderParentOptions(rows);
    }

    async function fetchRows() {
        const tree = await QX.api(QX.ctx + "/api/v1/categories/tree?includeDisabled=true");
        const rows = [];
        flatten(tree, rows);
        return rows;
    }

    async function refreshRows(animate) {
        const before = new Map();
        if (animate && !reduceMotion) {
            Array.from(body.children).forEach(function (row) {
                before.set(row.dataset.id, row.getBoundingClientRect().top);
            });
        }
        const rows = await fetchRows();
        renderRows(rows);
        if (before.size) {
            animateRows(before);
        }
    }

    /** 表格行本身不能可靠地 transform，所以对单元格做位移补间。 */
    function animateRows(before) {
        Array.from(body.children).forEach(function (row) {
            const oldTop = before.get(row.dataset.id);
            if (oldTop == null) {
                return;
            }
            const delta = oldTop - row.getBoundingClientRect().top;
            if (Math.abs(delta) < 1) {
                return;
            }
            const cells = Array.from(row.children);
            cells.forEach(function (cell) {
                cell.style.transition = "none";
                cell.style.transform = "translateY(" + delta + "px)";
            });
            // 先强制一次布局，否则浏览器合并样式后直接跳到终点，看不到补间。
            void row.getBoundingClientRect();
            cells.forEach(function (cell) {
                cell.style.transition = "transform .3s cubic-bezier(.2,.8,.2,1)";
                cell.style.transform = "translateY(0)";
            });
            setTimeout(function () {
                cells.forEach(function (cell) {
                    cell.style.transition = "";
                    cell.style.transform = "";
                });
            }, 360);
        });
    }

    function openCreate(parentId) {
        idInput.value = "";
        title.textContent = "新增分类";
        parentSelect.disabled = false;
        parentSelect.value = String(parentId || 0);
        QX.syncSelect(parentSelect);
        nameInput.value = "";
        sortInput.value = "0";
        dialog.showModal();
        setTimeout(() => nameInput.focus(), 30);
    }

    function openEdit(row) {
        idInput.value = row.dataset.id;
        title.textContent = "编辑分类";
        parentSelect.disabled = true;
        parentSelect.value = row.dataset.parent || "0";
        QX.syncSelect(parentSelect);
        nameInput.value = row.dataset.name || "";
        sortInput.value = row.dataset.sort || "0";
        dialog.showModal();
        setTimeout(() => nameInput.focus(), 30);
    }

    async function save() {
        const name = nameInput.value.trim();
        if (!name) {
            nameInput.focus();
            QX.toast("请输入分类名称", "error");
            return;
        }
        const id = idInput.value;
        const payload = {
            parentId: parentSelect.disabled ? Number(parentSelect.value) : Number(parentSelect.value || 0),
            name: name,
            sort: Number(sortInput.value || 0)
        };
        saveButton.disabled = true;
        try {
            if (id) {
                await QX.api(QX.ctx + "/api/v1/admin/categories/" + id, {method: "PUT", body: payload});
            } else {
                await QX.api(QX.ctx + "/api/v1/admin/categories", {method: "POST", body: payload});
            }
            dialog.close();
            QX.toast("已保存");
            await refreshRows(false);
        } catch (e) {
            QX.toast(e.message || "保存失败", "error");
        } finally {
            saveButton.disabled = false;
        }
    }

    document.getElementById("add-root").addEventListener("click", () => openCreate(0));
    saveButton.addEventListener("click", save);

    body.addEventListener("click", async function (e) {
        const button = e.target.closest("[data-act]");
        if (!button) {
            return;
        }
        const row = button.closest("tr");
        const id = row.dataset.id;
        const act = button.dataset.act;
        if (act === "add") {
            if (Number(row.dataset.level) >= 5) {
                QX.toast("分类最多 5 级", "error");
                return;
            }
            openCreate(id);
            return;
        }
        if (act === "edit") {
            openEdit(row);
            return;
        }
        if (act === "up" || act === "down") {
            button.disabled = true;
            try {
                const result = await QX.api(QX.ctx + "/api/v1/admin/categories/" + id
                    + "/move?direction=" + act, {method: "POST"});
                if (result.moved) {
                    await refreshRows(true);
                } else {
                    button.disabled = false;
                    QX.toast(act === "up" ? "已经在最前面了" : "已经在最后面了");
                }
            } catch (err) {
                QX.toast(err.message || "调整失败", "error");
                button.disabled = false;
            }
            return;
        }
        if (act === "status") {
            const enabled = row.dataset.status === "ENABLED";
            if (enabled) {
                const ok = await QX.confirm("停用后前台不再展示该分类，已发布内容仍会保留。确定停用？", {
                    title: "停用分类？",
                    confirmText: "停用"
                });
                if (!ok) {
                    return;
                }
            }
            button.disabled = true;
            try {
                await QX.api(QX.ctx + "/api/v1/admin/categories/" + id + "/status", {
                    method: "PUT",
                    body: {status: enabled ? "DISABLED" : "ENABLED"}
                });
                QX.toast(enabled ? "已停用" : "已启用");
                await refreshRows(false);
            } catch (err) {
                QX.toast(err.message || "操作失败", "error");
                button.disabled = false;
            }
            return;
        }
        if (act === "delete") {
            const ok = await QX.confirm("删除前会校验子分类和内容；有内容或子分类时不能删除。", {
                title: "删除分类？",
                confirmText: "删除",
                danger: true
            });
            if (!ok) {
                return;
            }
            button.disabled = true;
            try {
                await QX.api(QX.ctx + "/api/v1/admin/categories/" + id, {method: "DELETE"});
                QX.toast("已删除");
                await refreshRows(false);
            } catch (err) {
                QX.toast(err.message || "删除失败", "error");
                button.disabled = false;
            }
        }
    });

    QX.syncSelect(parentSelect);
})();
