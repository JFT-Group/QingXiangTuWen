/* 通知页：点击未读通知时先标记已读，再按链接跳转 */
(function () {
    const ctx = QX.ctx;
    const token = QX.csrf;

    const list = document.getElementById("notify-list");
    if (list) {
        list.addEventListener("click", (event) => {
            const row = event.target.closest("[data-notify-id]");
            if (!row || row.dataset.read === "true") return;
            // keepalive 保证页面跳转时请求仍能发出
            fetch(`${ctx}/api/v1/notifications/${row.dataset.notifyId}/read`, {
                method: "PUT",
                headers: {"X-CSRF-Token": token, "Accept": "application/json"},
                credentials: "same-origin",
                keepalive: true
            }).catch(() => {
            });
        });
    }

    const readAll = document.getElementById("notify-read-all");
    if (readAll) {
        readAll.addEventListener("click", async () => {
            readAll.disabled = true;
            try {
                await QX.api(`${ctx}/api/v1/notifications/read-all`, {method: "PUT"});
                location.reload();
            } catch (e) {
                readAll.disabled = false;
                QX.toast(e.message || "操作失败", "error");
            }
        });
    }
})();
