(function () {
    "use strict";

    const root = document.getElementById("review-root");
    if (!root) {
        return;
    }
    const list = document.getElementById("review-list");
    const detail = document.getElementById("review-detail");
    const form = document.getElementById("review-form");
    const keywordInput = document.getElementById("review-keyword");
    const categorySelect = document.getElementById("review-category");
    const totalEl = document.getElementById("review-total");
    const emptyEl = document.getElementById("queue-empty");
    const checkAll = document.getElementById("check-all");
    const batchApprove = document.getElementById("batch-approve");
    const batchReject = document.getElementById("batch-reject");
    const failures = document.getElementById("batch-failures");
    const dialog = document.getElementById("reject-dialog");
    const reasonInput = document.getElementById("reject-reason");
    const rejectConfirm = document.getElementById("reject-confirm");
    const rejectTitle = document.getElementById("reject-title");

    let currentId = null;
    let pending = null;
    let total = Number.parseInt(String(totalEl ? totalEl.textContent : "0"), 10) || 0;
    let refreshSeq = 0;

    function items() {
        return Array.from(document.querySelectorAll(".review-item"));
    }

    function checks() {
        return Array.from(document.querySelectorAll(".review-check"));
    }

    function selectedIds() {
        return checks().filter((c) => c.checked).map((c) => Number(c.value));
    }

    function syncSelection() {
        const ids = selectedIds();
        if (batchApprove) {
            batchApprove.disabled = ids.length === 0;
        }
        if (batchReject) {
            batchReject.disabled = ids.length === 0;
        }
        if (checkAll) {
            checkAll.checked = ids.length > 0 && ids.length === checks().length;
            checkAll.indeterminate = ids.length > 0 && ids.length < checks().length;
        }
    }

    function setTotal(value) {
        total = Math.max(0, value);
        if (totalEl) {
            totalEl.textContent = String(total);
        }
    }

    function toggleEmpty() {
        if (emptyEl) {
            emptyEl.style.display = items().length ? "none" : "";
        }
    }

    function syncUrl() {
        const url = new URL(location.href);
        const keyword = keywordInput ? keywordInput.value.trim() : "";
        if (keyword) {
            url.searchParams.set("keyword", keyword);
        } else {
            url.searchParams.delete("keyword");
        }
        const category = categorySelect ? categorySelect.value : "";
        if (category) {
            url.searchParams.set("categoryId", category);
        } else {
            url.searchParams.delete("categoryId");
        }
        url.searchParams.delete("page");
        if (currentId) {
            url.searchParams.set("id", currentId);
        } else {
            url.searchParams.delete("id");
        }
        history.replaceState({}, "", url);
    }

    function selectItem(id) {
        currentId = String(id);
        items().forEach((item) => item.classList.toggle("is-selected", item.dataset.id === currentId));
        syncUrl();
        loadDetail(currentId);
    }

    function clearDetail() {
        currentId = null;
        detail.innerHTML = '<div class="review-placeholder">从左侧选择一篇内容查看详情</div>';
    }

    async function loadDetail(id) {
        detail.innerHTML = '<div class="review-placeholder">正在加载…</div>';
        try {
            const a = await QX.api(QX.ctx + "/api/v1/reviews/" + id);
            renderDetail(a);
        } catch (e) {
            detail.innerHTML = '<div class="review-placeholder">' + QX.escape(e.message || "加载失败") + '</div>';
        }
    }

    function renderDetail(a) {
        const status = QX.statusLabel(a.status);
        const logs = (a.reviewLogs || []).map(function (log) {
            return '<div class="review-log"><span>'
                + QX.escape(log.actionLabel || log.action)
                + (log.reason ? "：" + QX.escape(log.reason) : "")
                + '</span><span>' + QX.escape(log.reviewerName || "")
                + " · " + QX.escape(QX.formatTime(log.createTime)) + '</span></div>';
        }).join("");

        const mediaType = (a.mediaType || "TEXT").toUpperCase();
        const mediaUrls = a.mediaUrls || [];
        let mediaHtml = "";
        if (mediaType === "IMAGE" && mediaUrls.length) {
            mediaHtml = '<div class="review-media-grid">' + mediaUrls.map(function (url) {
                return '<img src="' + QX.ctx + QX.escape(url) + '" alt="" loading="lazy">';
            }).join("") + '</div>';
        } else if (mediaType === "VIDEO" && mediaUrls.length) {
            mediaHtml = '<video class="review-media-video" controls preload="metadata" src="'
                + QX.ctx + QX.escape(mediaUrls[0]) + '"></video>';
        }

        let actions = "";
        if (a.status === "PENDING") {
            actions = '<button class="qx-btn qx-btn-fill" type="button" data-act="reject">驳回</button>'
                + '<button class="qx-btn qx-btn-primary" type="button" data-act="approve">通过</button>';
        } else if (a.status === "PUBLISHED") {
            actions = '<button class="qx-btn qx-btn-primary" type="button" data-act="unpublish">下架</button>';
        } else if (a.status === "UNPUBLISHED") {
            actions = '<button class="qx-btn qx-btn-primary" type="button" data-act="republish">重新上架</button>';
        }

        detail.innerHTML = ''
            + '<div class="review-detail-head">'
            + '<div style="min-width:0">'
            + '<h2>' + QX.escape(a.title) + '</h2>'
            + '<div class="review-detail-meta">'
            + '<span class="status-chip status-' + QX.escape(a.status) + '">' + QX.escape(status) + '</span>'
            + '<span>' + QX.escape(a.authorName) + '</span>'
            + '<span>' + QX.escape(a.categoryName || "未分类") + '</span>'
            + '<span>' + QX.escape(QX.formatTime(a.submitTime || a.updateTime)) + '</span>'
            + '</div></div>'
            + (mediaHtml ? '' : ('<div class="review-cover" style="background:' + QX.escape(a.coverColor || "#15803d") + '">'
            + '<strong>' + QX.escape(a.title) + '</strong></div>'))
            + '</div>'
            + mediaHtml
            + '<div class="review-content">' + (a.content || "") + '</div>'
            + (a.rejectReason ? '<div class="detail-reason">' + QX.escape(a.rejectReason) + '</div>' : '')
            + '<div class="review-logs"><h3>审核记录</h3>'
            + (logs || '<div class="review-log"><span>暂无记录</span></div>')
            + '</div>'
            + '<div class="review-actions">' + actions + '</div>';

        detail.querySelectorAll("[data-act]").forEach(function (button) {
            button.addEventListener("click", function () {
                const action = button.dataset.act;
                if (action === "approve") {
                    approve(currentId);
                } else if (action === "reject") {
                    openReject("single", currentId);
                } else if (action === "unpublish") {
                    openReject("unpublish", currentId);
                } else if (action === "republish") {
                    republish(currentId);
                }
            });
        });
    }

    function buildItem(row) {
        const li = document.createElement("li");
        li.className = "review-item";
        li.dataset.id = String(row.id);
        li.tabIndex = 0;

        const check = document.createElement("input");
        check.type = "checkbox";
        check.className = "review-check";
        check.value = String(row.id);
        check.setAttribute("aria-label", "选择 " + (row.title || ""));

        const box = document.createElement("div");
        box.style.minWidth = "0";

        const title = document.createElement("div");
        title.className = "review-item-title";
        title.textContent = row.title || "";

        const meta = document.createElement("div");
        meta.className = "review-item-meta";
        [
            row.authorName || "",
            row.categoryName || "未分类",
            QX.formatTime(row.submitTime || row.updateTime)
        ].forEach(function (text) {
            const span = document.createElement("span");
            span.textContent = text;
            meta.appendChild(span);
        });

        box.appendChild(title);
        box.appendChild(meta);
        li.appendChild(check);
        li.appendChild(box);
        return li;
    }

    function renderList(rows) {
        list.innerHTML = "";
        rows.forEach(function (row) {
            list.appendChild(buildItem(row));
        });
        items().forEach(function (item) {
            item.classList.toggle("is-selected", item.dataset.id === currentId);
        });
    }

    async function refreshQueue() {
        const seq = ++refreshSeq;
        const params = new URLSearchParams();
        params.set("page", "1");
        params.set("size", "30");
        const keyword = keywordInput ? keywordInput.value.trim() : "";
        if (keyword) {
            params.set("keyword", keyword);
        }
        const category = categorySelect ? categorySelect.value : "";
        if (category) {
            params.set("categoryId", category);
        }
        list.setAttribute("aria-busy", "true");
        try {
            const data = await QX.api(QX.ctx + "/api/v1/reviews?" + params.toString());
            if (seq !== refreshSeq) {
                return;
            }
            const rows = data.list || [];
            const selectedStillListed = rows.some(function (row) {
                return String(row.id) === currentId;
            });
            renderList(rows);
            setTotal(Number(data.total) || 0);
            toggleEmpty();
            if (currentId && !selectedStillListed) {
                clearDetail();
            }
            syncUrl();
            syncSelection();
        } catch (e) {
            if (seq === refreshSeq) {
                QX.toast(e.message || "加载失败", "error");
            }
        } finally {
            if (seq === refreshSeq) {
                list.removeAttribute("aria-busy");
            }
        }
    }

    const refreshSoon = typeof QX.debounce === "function" ? QX.debounce(refreshQueue, 280) : (function () {
        let timer = null;
        return function () {
            clearTimeout(timer);
            timer = setTimeout(refreshQueue, 280);
        };
    })();

    async function approve(id) {
        const ok = await QX.confirm("通过后内容会立即出现在发现页。", {
            title: "通过这篇内容？",
            confirmText: "通过"
        });
        if (!ok) {
            return;
        }
        try {
            await QX.api(QX.ctx + "/api/v1/reviews/" + id + "/approve", {method: "POST"});
            QX.toast("已通过");
            removeItems([Number(id)]);
            detail.innerHTML = '<div class="review-placeholder">已处理</div>';
            currentId = null;
            syncSelection();
            syncUrl();
        } catch (e) {
            QX.toast(e.message || "处理失败", "error");
        }
    }

    async function republish(id) {
        const ok = await QX.confirm("重新上架后会立即回到发现页。", {
            title: "重新上架？",
            confirmText: "上架"
        });
        if (!ok) {
            return;
        }
        try {
            await QX.api(QX.ctx + "/api/v1/admin/articles/" + id + "/republish", {method: "POST"});
            QX.toast("已重新上架");
            detail.innerHTML = '<div class="review-placeholder">已处理</div>';
            currentId = null;
            syncUrl();
        } catch (e) {
            QX.toast(e.message || "处理失败", "error");
        }
    }

    function openReject(mode, id) {
        pending = {mode, id};
        rejectTitle.textContent = mode === "unpublish" ? "下架内容" : "驳回内容";
        reasonInput.value = "";
        dialog.showModal();
        setTimeout(() => reasonInput.focus(), 30);
    }

    rejectConfirm.addEventListener("click", async function () {
        const reason = reasonInput.value.trim();
        if (!reason) {
            reasonInput.focus();
            QX.toast("请填写理由", "error");
            return;
        }
        if (reason.length > 500) {
            QX.toast("理由最多 500 字", "error");
            return;
        }
        if (!pending) {
            return;
        }
        const job = pending;
        rejectConfirm.disabled = true;
        try {
            if (job.mode === "batch") {
                const result = await batchRun("REJECT", reason, selectedIds());
                dialog.close();
                handleBatchResult(result);
            } else if (job.mode === "unpublish") {
                await QX.api(QX.ctx + "/api/v1/admin/articles/" + job.id + "/unpublish",
                    {method: "POST", body: {reason}});
                QX.toast("已下架");
                dialog.close();
                detail.innerHTML = '<div class="review-placeholder">已处理</div>';
                currentId = null;
                syncUrl();
            } else {
                await QX.api(QX.ctx + "/api/v1/reviews/" + job.id + "/reject",
                    {method: "POST", body: {reason}});
                QX.toast("已驳回");
                dialog.close();
                removeItems([Number(job.id)]);
                detail.innerHTML = '<div class="review-placeholder">已处理</div>';
                currentId = null;
                syncSelection();
                syncUrl();
            }
        } catch (e) {
            QX.toast(e.message || "处理失败", "error");
        } finally {
            rejectConfirm.disabled = false;
        }
    });

    async function batchRun(action, reason, ids) {
        return QX.api(QX.ctx + "/api/v1/reviews/batch", {
            method: "POST",
            body: {ids, action, reason: reason || ""}
        });
    }

    function handleBatchResult(result) {
        const failed = result.failures || [];
        if (!failed.length) {
            QX.toast("已处理 " + result.successCount + " 条");
        } else {
            const first = failed[0] || {};
            const more = failed.length > 1 ? "（共 " + failed.length + " 条失败）" : "";
            QX.toast("成功 " + result.successCount + " 条，" + (first.message || "部分失败") + more, "error");
        }
        failures.innerHTML = "";
        const done = selectedIds().filter(function (id) {
            return !failed.some(function (f) { return Number(f.id) === id; });
        });
        removeItems(done);
        if (!failed.length) {
            detail.innerHTML = '<div class="review-placeholder">已全部处理</div>';
            currentId = null;
        }
        syncSelection();
        syncUrl();
    }

    function removeItems(ids) {
        if (!ids.length) {
            return;
        }
        const set = new Set(ids.map(Number));
        items().forEach(function (item) {
            if (set.has(Number(item.dataset.id))) {
                item.remove();
            }
        });
        setTotal(total - ids.length);
        toggleEmpty();
    }

    function onFilterChanged() {
        refreshSoon();
    }

    if (form) {
        form.addEventListener("submit", function (e) {
            e.preventDefault();
            refreshQueue();
        });
    }
    if (keywordInput) {
        keywordInput.addEventListener("input", onFilterChanged);
        keywordInput.addEventListener("search", onFilterChanged);
    }
    if (categorySelect) {
        categorySelect.addEventListener("change", refreshQueue);
    }

    list.addEventListener("click", function (e) {
        const item = e.target.closest(".review-item");
        if (!item) {
            return;
        }
        if (e.target.classList.contains("review-check")) {
            syncSelection();
            return;
        }
        selectItem(item.dataset.id);
    });

    list.addEventListener("keydown", function (e) {
        const item = e.target.closest(".review-item");
        if (item && (e.key === "Enter" || e.key === " ")) {
            e.preventDefault();
            selectItem(item.dataset.id);
        }
    });

    checkAll.addEventListener("change", function () {
        checks().forEach((c) => {
            c.checked = checkAll.checked;
        });
        syncSelection();
    });

    document.addEventListener("change", function (e) {
        if (e.target.classList.contains("review-check")) {
            syncSelection();
        }
    });

    batchApprove.addEventListener("click", async function () {
        const ids = selectedIds();
        if (!ids.length) {
            return;
        }
        const ok = await QX.confirm("将批量通过 " + ids.length + " 篇内容。", {
            title: "批量通过？",
            confirmText: "通过"
        });
        if (!ok) {
            return;
        }
        try {
            handleBatchResult(await batchRun("APPROVE", "", ids));
        } catch (e) {
            QX.toast(e.message || "批量处理失败", "error");
        }
    });

    batchReject.addEventListener("click", function () {
        if (selectedIds().length) {
            openReject("batch", null);
        }
    });

    dialog.addEventListener("close", function () {
        pending = null;
    });

    if (root.dataset.selected) {
        selectItem(root.dataset.selected);
    } else if (items().length) {
        selectItem(items()[0].dataset.id);
    }
    syncSelection();
})();
