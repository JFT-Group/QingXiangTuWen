(function () {
    "use strict";

    const body = document.getElementById("log-body");
    if (!body) {
        return;
    }
    const base = QX.ctx + "/api/v1/admin/logs";

    const form = document.getElementById("log-filter");
    const fromInput = document.getElementById("log-from");
    const toInput = document.getElementById("log-to");
    const actionSelect = document.getElementById("log-action");
    const targetSelect = document.getElementById("log-target");
    const operatorInput = document.getElementById("log-operator");
    const totalLabel = document.getElementById("log-total");
    const prevLink = document.getElementById("log-prev");
    const nextLink = document.getElementById("log-next");
    const emptyBox = document.getElementById("log-empty");
    const PAGE_SIZE = 30;

    /* ---------------- 动作 ↔ 对象 联动 ----------------
       动作决定对象：登录只可能是账号，评论隐藏只可能是评论，选完就不再让人挑一个不可能的组合。 */
    const ACTION_TARGET = {};
    if (actionSelect) {
        Array.prototype.forEach.call(actionSelect.options, function (opt) {
            const target = opt.dataset ? opt.dataset.target : "";
            if (target) {
                ACTION_TARGET[opt.value] = target;
            }
        });
    }

    function filterOptions(select, keep) {
        Array.prototype.forEach.call(select.options, function (opt) {
            opt.hidden = !keep(opt);
        });
    }

    function syncPickers() {
        if (typeof QX.syncSelect !== "function") {
            return;
        }
        if (actionSelect) {
            QX.syncSelect(actionSelect);
        }
        if (targetSelect) {
            QX.syncSelect(targetSelect);
        }
    }

    /** 选动作：对象只剩那个唯一可能的值；动作选「全部」时恢复全量。 */
    function applyAction(action) {
        if (!targetSelect) {
            return;
        }
        const target = ACTION_TARGET[action] || "";
        if (!target) {
            filterOptions(targetSelect, function () {
                return true;
            });
            return;
        }
        filterOptions(targetSelect, function (opt) {
            return opt.value === target;
        });
        targetSelect.value = target;
    }

    /** 选对象：动作只保留该对象会产生的动作；和当前动作冲突时把动作退回「全部」。 */
    function applyTarget(target) {
        if (!actionSelect) {
            return;
        }
        filterOptions(actionSelect, function (opt) {
            return !opt.value || !opt.dataset.target || !target || opt.dataset.target === target;
        });
        if (target && actionSelect.value && ACTION_TARGET[actionSelect.value] !== target) {
            actionSelect.value = "";
        }
    }

    if (actionSelect && actionSelect.value) {
        applyAction(actionSelect.value);
    } else if (targetSelect && targetSelect.value) {
        applyTarget(targetSelect.value);
    }
    if (actionSelect || targetSelect) {
        syncPickers();
    }

    let page = 1;
    let seq = 0;

    function currentFilters() {
        return {
            from: fromInput ? fromInput.value.trim() : "",
            to: toInput ? toInput.value.trim() : "",
            action: actionSelect ? actionSelect.value : "",
            targetType: targetSelect ? targetSelect.value : "",
            operatorId: operatorInput ? operatorInput.value.trim() : ""
        };
    }

    function queryParams(targetPage) {
        const filters = currentFilters();
        const params = new URLSearchParams();
        params.set("page", String(Math.max(1, targetPage)));
        params.set("size", String(PAGE_SIZE));
        if (filters.from) {
            params.set("from", filters.from);
        }
        if (filters.to) {
            params.set("to", filters.to);
        }
        if (filters.action) {
            params.set("action", filters.action);
        }
        if (filters.targetType) {
            params.set("targetType", filters.targetType);
        }
        if (filters.operatorId) {
            params.set("operatorId", filters.operatorId);
        }
        return params;
    }

    function syncUrl() {
        window.history.replaceState(null, "",
            QX.ctx + "/admin/logs?" + queryParams(page).toString());
    }

    function renderPager(total) {
        const pages = Math.max(1, Math.ceil(total / PAGE_SIZE));
        if (totalLabel) {
            totalLabel.textContent = String(total);
        }
        if (prevLink) {
            prevLink.hidden = page <= 1;
            prevLink.href = QX.ctx + "/admin/logs?" + queryParams(page - 1).toString();
        }
        if (nextLink) {
            nextLink.hidden = page >= pages;
            nextLink.href = QX.ctx + "/admin/logs?" + queryParams(page + 1).toString();
        }
    }

    function cell(text, className, title) {
        const td = document.createElement("td");
        if (className) {
            td.className = className;
        }
        if (title) {
            td.title = title;
        }
        if (text !== undefined && text !== null) {
            td.appendChild(document.createTextNode(String(text)));
        }
        return td;
    }

    function renderRow(row) {
        const tr = document.createElement("tr");

        tr.appendChild(cell(row.createTimeText || "", "cat-count cell-time cell-nowrap"));
        tr.appendChild(cell(row.operatorName || row.operatorId || "", "col-operator"));

        const actionTd = document.createElement("td");
        actionTd.title = row.action || "";
        const actionChip = document.createElement("span");
        actionChip.className = "perm-tag";
        actionChip.textContent = row.actionText || row.action || "";
        actionTd.appendChild(actionChip);
        tr.appendChild(actionTd);

        const targetText = (row.targetTypeText || row.targetType || "")
            + (row.targetId > 0 ? " #" + row.targetId : "");
        tr.appendChild(cell(targetText, "cat-count"));

        const resultTd = document.createElement("td");
        const chip = document.createElement("span");
        chip.className = "cat-status" + (row.result === "FAIL" ? " is-off" : "");
        const dot = document.createElement("span");
        dot.className = "dot";
        chip.appendChild(dot);
        chip.appendChild(document.createTextNode(row.resultText || row.result || ""));
        resultTd.appendChild(chip);
        tr.appendChild(resultTd);

        const detailTd = document.createElement("td");
        if (row.reason) {
            const reason = document.createElement("div");
            reason.textContent = row.reason;
            detailTd.appendChild(reason);
        }
        if (row.detail) {
            const detail = document.createElement("span");
            detail.className = "perm-none";
            detail.textContent = row.detail;
            detailTd.appendChild(detail);
        }
        tr.appendChild(detailTd);

        tr.appendChild(cell(row.ip || "", "cat-count col-ip"));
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

    if (operatorInput) {
        operatorInput.addEventListener("input", filterSoon);
    }
    [fromInput, toInput].forEach(function (node) {
        if (node) {
            node.addEventListener("change", filterNow);
        }
    });
    if (actionSelect) {
        actionSelect.addEventListener("change", function () {
            applyAction(actionSelect.value);
            if (targetSelect) {
                applyTarget(targetSelect.value);
            }
            syncPickers();
            filterNow();
        });
    }
    if (targetSelect) {
        targetSelect.addEventListener("change", function () {
            applyTarget(targetSelect.value);
            syncPickers();
            filterNow();
        });
    }
    if (form) {
        form.addEventListener("submit", function (event) {
            event.preventDefault();
            filterNow();
        });
    }
    renderPager(Number(totalLabel ? totalLabel.textContent : 0) || 0);
})();
