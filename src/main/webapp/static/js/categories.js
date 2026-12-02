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

    function openCreate(parentId) {
        idInput.value = "";
        title.textContent = "新增分类";
        parentSelect.disabled = false;
        parentSelect.value = String(parentId || 0);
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
            setTimeout(() => location.reload(), 250);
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
                await QX.api(QX.ctx + "/api/v1/admin/categories/" + id + "/move?direction=" + act,
                    {method: "POST"});
                location.reload();
            } catch (err) {
                QX.toast(err.message || "调整失败", "error");
                button.disabled = false;
            }
            return;
        }
        if (act === "status") {
            const enabled = row.dataset.status === "ENABLED";
            button.disabled = true;
            try {
                await QX.api(QX.ctx + "/api/v1/admin/categories/" + id + "/status", {
                    method: "PUT",
                    body: {status: enabled ? "DISABLED" : "ENABLED"}
                });
                location.reload();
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
                setTimeout(() => location.reload(), 250);
            } catch (err) {
                QX.toast(err.message || "删除失败", "error");
                button.disabled = false;
            }
        }
    });
})();
