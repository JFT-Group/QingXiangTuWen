/* 作者主页：关注 / 取关、粉丝 / 关注 Tab */
(function () {
    const profile = document.querySelector("[data-profile-id]");
    if (!profile) return;

    const profileId = profile.dataset.profileId;
    const ctx = QX.ctx;
    let followed = profile.dataset.followed === "true";

    function updateFollowerCount(delta) {
        const btn = document.querySelector('[data-profile-tab="followers"] strong');
        if (!btn) return;
        const current = parseInt(btn.textContent, 10) || 0;
        btn.textContent = Math.max(0, current + delta);
    }

    async function toggleFollow(button, targetId, nextFollowed) {
        if (button.disabled) return;
        button.disabled = true;
        const method = nextFollowed ? "PUT" : "DELETE";
        try {
            const data = await QX.api(`${ctx}/api/v1/users/${targetId}/follow`, {method});
            button.classList.toggle("is-followed", data.followed);
            button.textContent = data.followed ? "已关注" : "关注";
            button.setAttribute("aria-pressed", String(data.followed));
            if (String(targetId) === String(profileId)) {
                followed = data.followed;
                updateFollowerCount(data.followed ? 1 : -1);
            }
        } catch (e) {
            QX.toast(e.message || "操作失败", "error");
        } finally {
            button.disabled = false;
        }
    }

    const mainFollow = document.querySelector("[data-follow-toggle]");
    if (mainFollow) {
        mainFollow.addEventListener("click", () => {
            toggleFollow(mainFollow, profileId, !followed);
        });
    }

    function userRow(user) {
        const avatar = user.avatarUrl
            ? `<img src="${ctx}${QX.escape(user.avatarUrl)}" alt="">`
            : QX.escape((user.nickname || "?").slice(0, 1));
        const handle = user.username ? `@${QX.escape(user.username)} · ` : "";
        return `<div class="s-user-row">
            <a class="s-user-avatar" href="${ctx}/users/${user.id}">${avatar}</a>
            <div class="s-user-main">
                <a class="s-user-name" href="${ctx}/users/${user.id}">${QX.escape(user.nickname || "")}</a>
                <span class="s-user-meta">${handle}ID ${user.id}</span>
                ${user.bio ? `<span class="s-user-bio">${QX.escape(user.bio)}</span>` : ""}
            </div>
            <button class="s-follow-btn ${user.followed ? "is-followed" : ""}" type="button"
                    data-follow-user="${user.id}" aria-pressed="${user.followed}">
                ${user.followed ? "已关注" : "关注"}
            </button>
        </div>`;
    }

    async function loadUsers(type) {
        const list = document.querySelector(`[data-user-list="${type}"]`);
        const empty = document.querySelector(`[data-empty="${type}"]`);
        if (!list || list.dataset.loaded === "1") return;
        list.dataset.loaded = "1";
        list.innerHTML = "<p class=\"muted\">加载中…</p>";
        try {
            const data = await QX.api(`${ctx}/api/v1/users/${profileId}/${type}?page=1&size=20`);
            const users = data.list || [];
            list.innerHTML = users.map(userRow).join("");
            empty.hidden = users.length > 0;
        } catch (e) {
            list.innerHTML = "";
            list.dataset.loaded = "0";
            QX.toast(e.message || "加载失败", "error");
        }
    }

    function activateTab(type) {
        document.querySelectorAll(".s-tabs [data-profile-tab]").forEach((item) => {
            item.classList.toggle("is-active", item.dataset.profileTab === type);
        });
        ["articles", "followers", "following"].forEach((key) => {
            const section = document.getElementById(`profile-${key}`);
            if (section) section.hidden = key !== type;
        });
        if (type !== "articles") loadUsers(type);
    }

    document.querySelectorAll("[data-profile-tab]").forEach((tab) => {
        tab.addEventListener("click", () => activateTab(tab.dataset.profileTab));
    });

    // 支持 /users/{id}?tab=followers|following 直达，默认作品
    activateTab(profile.dataset.initialTab || "articles");

    document.addEventListener("click", (event) => {
        const button = event.target.closest("[data-follow-user]");
        if (!button) return;
        const targetId = button.dataset.followUser;
        const next = !button.classList.contains("is-followed");
        toggleFollow(button, targetId, next);
    });
})();
