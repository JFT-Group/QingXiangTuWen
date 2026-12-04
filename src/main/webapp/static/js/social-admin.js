/* 评论治理：筛选、隐藏、恢复、删除 */
(function () {
    const list = document.getElementById("admin-comment-list");
    const form = document.getElementById("comment-filter");
    if (!list || !form) return;

    const empty = document.getElementById("admin-comments-empty");
    const countLabel = document.querySelector(".feed-head .muted");
    const ctx = QX.ctx;

    function statusChip(status) {
        return status === "VISIBLE"
            ? '<span class="status-chip status-PUBLISHED">可见</span>'
            : '<span class="status-chip status-UNPUBLISHED">已隐藏</span>';
    }

    function row(item) {
        const time = (item.createTime || "").replace("T", " ").slice(0, 16);
        return `<article class="s-admin-row" data-comment-id="${item.id}" data-status="${item.status}">
            <div class="s-admin-head">
                <strong>${QX.escape(item.nickname || "")}</strong>
                <span class="muted">${QX.escape(time)}</span>
                ${statusChip(item.status)}
            </div>
            <p class="s-admin-content">${QX.escape(item.content || "")}</p>
            <div class="s-admin-meta">
                <a href="${ctx}/articles/${item.articleId}" target="_blank">文章：${QX.escape(item.articleTitle || "")}</a>
            </div>
            <div class="s-admin-actions">
                <button class="qx-btn qx-btn-ghost" type="button" data-comment-hide="${item.id}" ${item.status === "HIDDEN" ? "hidden" : ""}>隐藏</button>
                <button class="qx-btn qx-btn-ghost" type="button" data-comment-restore="${item.id}" ${item.status === "VISIBLE" ? "hidden" : ""}>恢复</button>
                <button class="qx-btn qx-btn-ghost s-danger" type="button" data-comment-delete="${item.id}">删除</button>
            </div>
        </article>`;
    }

    async function load() {
        const params = new URLSearchParams(new FormData(form));
        params.set("page", "1");
        params.set("size", "20");
        try {
            const data = await QX.api(`${ctx}/api/v1/admin/comments?${params.toString()}`);
            const items = data.list || [];
            list.innerHTML = items.map(row).join("");
            empty.hidden = items.length > 0;
            if (countLabel) countLabel.textContent = data.total + " 条";
        } catch (e) {
            QX.toast(e.message || "加载失败", "error");
        }
    }

    form.addEventListener("submit", (event) => {
        event.preventDefault();
        load();
    });

    // 输入即筛：关键词 / 文章 id 防抖，状态下拉选完就查，不再需要「查询」按钮
    const keywordInput = form.querySelector('input[name="keyword"]');
    const statusSelect = form.querySelector('select[name="status"]');
    const articleInput = form.querySelector('input[name="articleId"]');
    const loadSoon = QX.debounce(load, 280);
    if (keywordInput) {
        keywordInput.addEventListener("input", loadSoon);
    }
    if (articleInput) {
        articleInput.addEventListener("input", loadSoon);
    }
    if (statusSelect) {
        statusSelect.addEventListener("change", load);
    }

    async function updateStatus(button, status) {
        const rowNode = button.closest(".s-admin-row");
        const id = rowNode.dataset.commentId;
        if (button.disabled) return;
        button.disabled = true;
        try {
            await QX.api(`${ctx}/api/v1/admin/comments/${id}/status`, {
                method: "PUT",
                body: {status, reason: status === "HIDDEN" ? "页面隐藏" : "页面恢复"}
            });
            rowNode.dataset.status = status;
            rowNode.querySelector(".s-admin-head .status-chip").outerHTML = statusChip(status);
            rowNode.querySelector("[data-comment-hide]").hidden = status === "HIDDEN";
            rowNode.querySelector("[data-comment-restore]").hidden = status === "VISIBLE";
            QX.toast(status === "HIDDEN" ? "已隐藏" : "已恢复");
        } catch (e) {
            QX.toast(e.message || "操作失败", "error");
        } finally {
            button.disabled = false;
        }
    }

    list.addEventListener("click", async (event) => {
        const hide = event.target.closest("[data-comment-hide]");
        if (hide) {
            updateStatus(hide, "HIDDEN");
            return;
        }
        const restore = event.target.closest("[data-comment-restore]");
        if (restore) {
            updateStatus(restore, "VISIBLE");
            return;
        }
        const remove = event.target.closest("[data-comment-delete]");
        if (!remove) return;
        const rowNode = remove.closest(".s-admin-row");
        const ok = await QX.confirm("删除这条评论？删除后前台不再展示。", {confirmText: "删除", danger: true});
        if (!ok) return;
        try {
            await QX.api(`${ctx}/api/v1/comments/${rowNode.dataset.commentId}`, {method: "DELETE"});
            rowNode.remove();
            if (countLabel) {
                const current = parseInt(countLabel.textContent, 10) || 0;
                countLabel.textContent = Math.max(0, current - 1) + " 条";
            }
            if (!list.querySelector(".s-admin-row")) empty.hidden = false;
            QX.toast("已删除");
        } catch (e) {
            QX.toast(e.message || "删除失败", "error");
        }
    });
})();
