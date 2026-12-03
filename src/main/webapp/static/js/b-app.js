(function () {
    "use strict";

    const ctx = document.querySelector('meta[name="ctx"]')?.content || "";
    const csrf = document.querySelector('meta[name="csrf-token"]')?.content || "";
    const palette = ["#15803d", "#1d4ed8", "#6d28d9", "#b91c1c", "#0f766e", "#a16207"];

    function escapeHtml(value) {
        return String(value == null ? "" : value)
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll('"', "&quot;")
            .replaceAll("'", "&#39;");
    }

    function icon(name, cls) {
        return '<svg class="icon ' + (cls || "") + '" aria-hidden="true"><use href="#i-' + name + '"/></svg>';
    }

    function javaHash(text) {
        let hash = 0;
        const value = String(text || "");
        for (let i = 0; i < value.length; i++) {
            hash = (Math.imul(31, hash) + value.charCodeAt(i)) | 0;
        }
        return hash;
    }

    function coverColor(title) {
        const index = ((javaHash(title) % palette.length) + palette.length) % palette.length;
        return palette[index];
    }

    function statusLabel(status) {
        return {
            DRAFT: "草稿",
            PENDING: "待审核",
            PUBLISHED: "已发布",
            REJECTED: "已驳回",
            UNPUBLISHED: "已下架"
        }[status] || status || "";
    }

    function formatTime(value) {
        if (!value) {
            return "";
        }
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return String(value).replace("T", " ").slice(0, 16);
        }
        const p = (n) => String(n).padStart(2, "0");
        return date.getFullYear() + "-" + p(date.getMonth() + 1) + "-" + p(date.getDate())
            + " " + p(date.getHours()) + ":" + p(date.getMinutes());
    }

    function debounce(fn, wait) {
        let timer = null;
        return function (...args) {
            clearTimeout(timer);
            timer = setTimeout(() => fn.apply(this, args), wait);
        };
    }

    async function api(path, options) {
        const opts = options || {};
        const method = opts.method || "GET";
        const headers = Object.assign({Accept: "application/json"}, opts.headers || {});
        let body = opts.body;
        if (method !== "GET" && method !== "HEAD" && csrf) {
            headers["X-CSRF-Token"] = csrf;
        }
        if (body && !(body instanceof FormData) && typeof body !== "string") {
            headers["Content-Type"] = "application/json";
            body = JSON.stringify(body);
        }
        const response = await fetch(path, {
            method,
            headers,
            body,
            credentials: "same-origin"
        });
        const text = await response.text();
        let payload;
        try {
            payload = text ? JSON.parse(text) : {code: response.status, message: ""};
        } catch (e) {
            payload = {code: response.status, message: "请求失败"};
        }
        if (!response.ok || payload.code !== 200) {
            const error = new Error(payload.message || "请求失败");
            error.code = payload.code || response.status;
            throw error;
        }
        return payload.data;
    }

    let toastTimer = null;

    function toast(message, type) {
        let node = document.querySelector(".qx-toast");
        if (!node) {
            node = document.createElement("div");
            node.className = "qx-toast";
            node.setAttribute("role", "status");
            node.setAttribute("aria-live", "polite");
            document.body.appendChild(node);
        }
        node.textContent = message;
        node.classList.toggle("is-error", type === "error");
        node.classList.add("is-show");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => node.classList.remove("is-show"), 2600);
    }

    function confirm(message, options) {
        const opts = options || {};
        return new Promise((resolve) => {
            const dialog = document.createElement("dialog");
            dialog.className = "qx-dialog";
            dialog.innerHTML = `
                <div class="dialog-head">
                    <h2>${escapeHtml(opts.title || "确认操作")}</h2>
                    <button class="icon-btn" type="button" data-cancel aria-label="关闭">${icon("x", "icon-sm")}</button>
                </div>
                <div class="dialog-body">
                    <p style="margin:0;font-size:14px;line-height:1.7;color:var(--fg-dim)">${escapeHtml(message)}</p>
                </div>
                <div class="dialog-foot">
                    <button class="qx-btn qx-btn-fill" type="button" data-cancel>取消</button>
                    <button class="qx-btn ${opts.danger ? "qx-btn-primary" : "qx-btn-primary"}" type="button" data-ok>
                        ${escapeHtml(opts.confirmText || "确定")}
                    </button>
                </div>`;
            document.body.appendChild(dialog);
            const close = (value) => {
                dialog.close();
                dialog.remove();
                resolve(value);
            };
            dialog.querySelectorAll("[data-cancel]").forEach((b) => b.addEventListener("click", () => close(false)));
            dialog.querySelector("[data-ok]").addEventListener("click", () => close(true));
            dialog.addEventListener("cancel", (e) => {
                e.preventDefault();
                close(false);
            });
            dialog.showModal();
        });
    }

    function go(path) {
        window.location.href = ctx + path;
    }

    /* ---------------- 长操作遮罩 / 上传进度 ---------------- */
    let busyNode = null;

    function busy(text) {
        if (!busyNode) {
            busyNode = document.createElement("div");
            busyNode.className = "qx-busy";
            busyNode.innerHTML = '<div class="qx-busy-card">'
                + '<span class="qx-spinner" aria-hidden="true"></span>'
                + '<span class="qx-busy-text"></span>'
                + '<span class="qx-busy-sub"></span>'
                + '</div>';
            busyNode.setAttribute("role", "status");
            busyNode.setAttribute("aria-live", "polite");
            document.body.appendChild(busyNode);
        }
        const textNode = busyNode.querySelector(".qx-busy-text");
        const subNode = busyNode.querySelector(".qx-busy-sub");
        textNode.textContent = text || "处理中…";
        subNode.textContent = "";
        busyNode.classList.add("is-show");
        let finished = false;
        return {
            text: function (value) {
                textNode.textContent = value || "处理中…";
            },
            progress: function (ratio) {
                subNode.textContent = ratio == null ? "" : Math.round(Math.max(0, Math.min(1, ratio)) * 100) + "%";
            },
            done: function () {
                if (finished) {
                    return;
                }
                finished = true;
                busyNode.classList.remove("is-show");
                subNode.textContent = "";
            }
        };
    }

    function upload(path, form, onProgress) {
        return new Promise(function (resolve, reject) {
            const xhr = new XMLHttpRequest();
            xhr.open("POST", path);
            xhr.withCredentials = true;
            xhr.setRequestHeader("Accept", "application/json");
            if (csrf) {
                xhr.setRequestHeader("X-CSRF-Token", csrf);
            }
            if (xhr.upload && typeof onProgress === "function") {
                xhr.upload.addEventListener("progress", function (event) {
                    if (event.lengthComputable) {
                        onProgress(event.loaded / event.total);
                    }
                });
            }
            xhr.addEventListener("load", function () {
                let payload;
                try {
                    payload = JSON.parse(xhr.responseText || "{}");
                } catch (e) {
                    payload = {};
                }
                if (xhr.status >= 200 && xhr.status < 300 && payload.code === 200) {
                    resolve(payload.data);
                } else {
                    const error = new Error(payload.message || "上传失败");
                    error.code = payload.code || xhr.status;
                    reject(error);
                }
            });
            xhr.addEventListener("error", function () {
                reject(new Error("网络中断，上传失败"));
            });
            xhr.send(form);
        });
    }

    /* ---------------- 下拉选择：固定高度 + 内部滚动 ---------------- */
    const pickerInstances = new WeakMap();

    function trimAsciiSpaces(text) {
        return String(text == null ? "" : text).replace(/^[ \t\r\n]+|[ \t\r\n]+$/g, "");
    }

    function plainLabel(text) {
        return String(text == null ? "" : text).replace(/\u00a0/g, " ").replace(/\s+/g, " ").trim();
    }

    function initPicker(select) {
        if (!select || select.dataset.qxPicker === "on" || select.multiple) {
            return;
        }
        select.dataset.qxPicker = "on";

        const trigger = document.createElement("button");
        trigger.type = "button";
        trigger.className = "qx-picker-trigger" + (select.className ? " " + select.className : "");
        trigger.setAttribute("aria-haspopup", "listbox");
        trigger.setAttribute("aria-expanded", "false");
        if (select.getAttribute("aria-label")) {
            trigger.setAttribute("aria-label", select.getAttribute("aria-label"));
        }
        const label = document.createElement("span");
        label.className = "qx-picker-label";
        trigger.appendChild(label);

        const popup = document.createElement("div");
        popup.className = "qx-picker-popup";
        popup.setAttribute("role", "listbox");
        popup.hidden = true;

        select.classList.add("qx-picker-native");
        select.insertAdjacentElement("afterend", trigger);
        (select.closest("dialog") || document.body).appendChild(popup);

        function options() {
            return Array.from(select.options).filter(function (opt) {
                return !opt.hidden;
            });
        }

        function syncLabel() {
            const selected = select.options[select.selectedIndex];
            label.textContent = plainLabel(selected ? selected.textContent : "");
            trigger.title = label.textContent;
        }

        function sync() {
            trigger.disabled = select.disabled;
            trigger.classList.toggle("is-disabled", select.disabled);
            syncLabel();
            if (!popup.hidden) {
                renderItems();
                position();
            }
        }

        function renderItems() {
            popup.innerHTML = "";
            options().forEach(function (opt) {
                const item = document.createElement("button");
                item.type = "button";
                item.className = "qx-picker-option" + (opt.value === select.value ? " is-selected" : "");
                item.setAttribute("role", "option");
                item.setAttribute("aria-selected", opt.value === select.value ? "true" : "false");
                item.textContent = trimAsciiSpaces(opt.textContent);
                item.disabled = opt.disabled;
                item.addEventListener("click", function () {
                    choose(opt.value);
                });
                popup.appendChild(item);
            });
        }

        function position() {
            const rect = trigger.getBoundingClientRect();
            const width = Math.max(160, rect.width);
            popup.style.width = width + "px";
            popup.style.left = Math.max(8, Math.min(rect.left, window.innerWidth - width - 8)) + "px";
            const height = Math.min(240, popup.scrollHeight + 12);
            const below = window.innerHeight - rect.bottom;
            if (below < height + 12 && rect.top > below) {
                popup.style.top = Math.max(8, rect.top - height - 6) + "px";
            } else {
                popup.style.top = (rect.bottom + 6) + "px";
            }
        }

        function open() {
            if (select.disabled) {
                return;
            }
            renderItems();
            popup.hidden = false;
            trigger.setAttribute("aria-expanded", "true");
            position();
            const current = popup.querySelector(".is-selected") || popup.querySelector(".qx-picker-option");
            if (current) {
                current.focus({preventScroll: true});
            }
        }

        function close() {
            if (popup.hidden) {
                return;
            }
            popup.hidden = true;
            trigger.setAttribute("aria-expanded", "false");
        }

        function choose(value) {
            if (select.value !== value) {
                select.value = value;
                select.dispatchEvent(new Event("change", {bubbles: true}));
            }
            syncLabel();
            close();
            trigger.focus();
        }

        trigger.addEventListener("click", function () {
            if (popup.hidden) {
                open();
            } else {
                close();
            }
        });

        trigger.addEventListener("keydown", function (event) {
            if (event.key === "ArrowDown" || event.key === "ArrowUp" || event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                open();
            }
        });

        popup.addEventListener("keydown", function (event) {
            const items = Array.from(popup.querySelectorAll(".qx-picker-option"));
            const index = items.indexOf(document.activeElement);
            if (event.key === "ArrowDown") {
                event.preventDefault();
                (items[Math.min(index + 1, items.length - 1)] || items[0]).focus();
            } else if (event.key === "ArrowUp") {
                event.preventDefault();
                (items[Math.max(index - 1, 0)] || items[0]).focus();
            } else if (event.key === "Escape") {
                event.preventDefault();
                close();
                trigger.focus();
            }
        });

        select.addEventListener("change", syncLabel);
        new MutationObserver(sync).observe(select, {attributes: true, attributeFilter: ["disabled"]});

        document.addEventListener("pointerdown", function (event) {
            if (popup.hidden) {
                return;
            }
            if (popup.contains(event.target) || trigger.contains(event.target)) {
                return;
            }
            close();
        });
        window.addEventListener("resize", close);
        window.addEventListener("scroll", function (event) {
            // 弹层内部滚动（滚轮/拖滚动条）不应该把自己关掉
            if (popup.contains(event.target)) {
                return;
            }
            close();
        }, true);

        pickerInstances.set(select, {sync: sync, close: close});
        sync();
    }

    function enhanceSelects(root) {
        (root || document).querySelectorAll("select").forEach(initPicker);
    }

    function syncSelect(select) {
        const instance = pickerInstances.get(select);
        if (instance) {
            instance.sync();
        } else {
            initPicker(select);
        }
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", function () {
            enhanceSelects(document);
        });
    } else {
        enhanceSelects(document);
    }

    window.QX = {
        ctx,
        csrf,
        escape: escapeHtml,
        icon,
        coverColor,
        statusLabel,
        formatTime,
        debounce,
        api,
        toast,
        confirm,
        go,
        palette,
        busy,
        upload,
        enhanceSelects,
        syncSelect
    };
})();
