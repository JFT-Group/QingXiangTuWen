/* 我的收藏：取消收藏 */
(function () {
    const feed = document.getElementById("favorites-feed");
    if (!feed) return;

    feed.addEventListener("click", async (event) => {
        const button = event.target.closest("[data-favorite-remove]");
        if (!button) return;
        const card = button.closest(".s-card");
        const articleId = button.dataset.favoriteRemove;
        if (!card || button.disabled) return;
        button.disabled = true;
        try {
            await QX.api(`${QX.ctx}/api/v1/articles/${articleId}/favorite`, {method: "DELETE"});
            card.remove();
            const count = document.querySelector(".feed-head .muted");
            if (count) {
                const current = parseInt(count.textContent, 10) || 0;
                count.textContent = Math.max(0, current - 1) + " 篇";
            }
            QX.toast("已取消收藏");
            if (!feed.querySelector(".s-card")) {
                window.location.reload();
            }
        } catch (e) {
            button.disabled = false;
            QX.toast(e.message || "操作失败", "error");
        }
    });
})();
