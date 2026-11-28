/* 详情页 / 发现弹层：点赞、收藏、关注、评论、减少推荐 */
(function () {
    const body = document.body;
    const currentUserId = body.dataset.userId || "";
    const canReview = body.dataset.canReview === "true";
    const bound = new WeakSet();

    function articleId(root) {
        return root.dataset.articleId || root.querySelector("[data-comment-article]")?.dataset.commentArticle || "";
    }

    function authorId(root) {
        return root.dataset.authorId || root.querySelector("[data-follow-author]")?.dataset.followAuthor || "";
    }

    function canDelete(comment, root) {
        if (!currentUserId) return false;
        return String(comment.userId) === currentUserId
            || String(authorId(root)) === currentUserId
            || canReview;
    }

    function avatar(name, url) {
        if (url) return `<img src="${QX.ctx}${QX.escape(url)}" alt="">`;
        return QX.escape((name || "?").slice(0, 1));
    }

    function commentHtml(comment, root, reply) {
        const replies = (comment.replies || []).map((item) => commentHtml(item, root, true)).join("");
        return `<article class="s-comment ${reply ? "is-reply" : ""}" data-comment-id="${comment.id}">
            <div class="s-comment-avatar">${avatar(comment.nickname, comment.avatarUrl)}</div>
            <div class="s-comment-main">
                <div class="s-comment-head">
                    <strong>${QX.escape(comment.nickname || "")}</strong>
                    <span>${QX.escape(QX.formatTime(comment.createTime))}</span>
                </div>
                <p class="s-comment-content">${QX.escape(comment.content || "")}</p>
                <div class="s-comment-actions">
                    ${reply ? "" : `<button type="button" data-comment-reply="${comment.id}" data-nickname="${QX.escape(comment.nickname || "")}">回复</button>`}
                    ${canDelete(comment, root) ? `<button type="button" data-comment-delete="${comment.id}">删除</button>` : ""}
                </div>
                ${replies ? `<div class="s-comment-replies">${replies}</div>` : ""}
            </div>
        </article>`;
    }

    async function loadComments(root) {
        const list = root.querySelector("[data-comment-list]");
        const empty = root.querySelector("[data-comment-empty]");
        if (!list) return;
        const id = articleId(root);
        if (!id) return;
        list.innerHTML = '<p class="s-comment-loading">加载中…</p>';
        try {
            const data = await QX.api(`${QX.ctx}/api/v1/articles/${id}/comments?page=1&size=50`);
            const comments = data.list || [];
            list.innerHTML = comments.map((item) => commentHtml(item, root, false)).join("");
            if (empty) empty.hidden = comments.length > 0;
        } catch (e) {
            list.innerHTML = "";
            if (empty) empty.hidden = false;
            QX.toast(e.message || "评论加载失败", "error");
        }
    }

    async function refreshState(root) {
        const id = articleId(root);
        if (!id) return;
        try {
            const article = await QX.api(`${QX.ctx}/api/v1/articles/${id}`);
            const likeCount = root.querySelector("[data-like-count]");
            const favoriteCount = root.querySelector("[data-favorite-count]");
            const commentCount = root.querySelector("[data-comment-count]");
            const actionComment = root.querySelector("[data-comment-action-count]");
            if (likeCount) likeCount.textContent = article.likeCount ?? 0;
            if (favoriteCount) favoriteCount.textContent = article.favoriteCount ?? 0;
            if (commentCount) commentCount.textContent = article.commentCount ?? 0;
            if (actionComment) actionComment.textContent = article.commentCount ?? 0;
        } catch (ignored) {
            // 计数刷新失败不阻断主操作
        }
    }

    function setReply(root, parentId, nickname) {
        const form = root.querySelector("[data-comment-form]");
        if (!form) return;
        form.dataset.parentId = parentId || "0";
        const textarea = form.querySelector("textarea");
        if (textarea) {
            textarea.placeholder = parentId ? `回复 @${nickname}` : "说点什么…";
            textarea.focus();
        }
    }

    function bind(root) {
        if (bound.has(root)) return;
        bound.add(root);

        root.addEventListener("click", async (event) => {
            const action = event.target.closest("[data-action]");
            if (action) {
                const type = action.dataset.action;
                const id = articleId(root);
                if (type === "comment") {
                    const form = root.querySelector("[data-comment-form]");
                    form?.querySelector("textarea")?.focus();
                    form?.scrollIntoView({behavior: "smooth", block: "center"});
                    return;
                }
                if (!id || action.disabled) return;
                action.disabled = true;
                try {
                    if (type === "like") {
                        const liked = action.classList.contains("is-active");
                        const data = await QX.api(`${QX.ctx}/api/v1/articles/${id}/like`, {method: liked ? "DELETE" : "PUT"});
                        action.classList.toggle("is-active", !!data.liked);
                        action.setAttribute("aria-pressed", String(!!data.liked));
                        const count = action.querySelector("[data-like-count]");
                        if (count) count.textContent = data.likeCount ?? 0;
                    } else if (type === "favorite") {
                        const favored = action.classList.contains("is-active");
                        const data = await QX.api(`${QX.ctx}/api/v1/articles/${id}/favorite`, {method: favored ? "DELETE" : "PUT"});
                        action.classList.toggle("is-active", !!data.favorited);
                        action.setAttribute("aria-pressed", String(!!data.favorited));
                        const count = action.querySelector("[data-favorite-count]");
                        if (count) count.textContent = data.favoriteCount ?? 0;
                    }
                } catch (e) {
                    QX.toast(e.message || "操作失败", "error");
                } finally {
                    action.disabled = false;
                }
            }

            const follow = event.target.closest("[data-follow-author]");
            if (follow) {
                const targetId = follow.dataset.followAuthor;
                if (!targetId || follow.disabled) return;
                follow.disabled = true;
                const followed = follow.classList.contains("is-followed");
                try {
                    const data = await QX.api(`${QX.ctx}/api/v1/users/${targetId}/follow`, {method: followed ? "DELETE" : "PUT"});
                    follow.classList.toggle("is-followed", !!data.followed);
                    follow.textContent = data.followed ? "已关注" : "关注";
                    follow.setAttribute("aria-pressed", String(!!data.followed));
                } catch (e) {
                    QX.toast(e.message || "关注失败", "error");
                } finally {
                    follow.disabled = false;
                }
            }

            const reply = event.target.closest("[data-comment-reply]");
            if (reply) {
                setReply(root, reply.dataset.commentReply, reply.dataset.nickname || "");
            }

            const remove = event.target.closest("[data-comment-delete]");
            if (remove) {
                const id = remove.dataset.commentDelete;
                const ok = await QX.confirm("删除这条评论？", {confirmText: "删除", danger: true});
                if (!ok) return;
                try {
                    await QX.api(`${QX.ctx}/api/v1/comments/${id}`, {method: "DELETE"});
                    await loadComments(root);
                    await refreshState(root);
                    QX.toast("已删除");
                } catch (e) {
                    QX.toast(e.message || "删除失败", "error");
                }
            }
        });

        const form = root.querySelector("[data-comment-form]");
        if (form) {
            form.addEventListener("submit", async (event) => {
                event.preventDefault();
                const textarea = form.querySelector("textarea");
                const content = (textarea?.value || "").trim();
                if (!content) {
                    QX.toast("评论内容不能为空", "error");
                    return;
                }
                const button = form.querySelector("button[type=submit]");
                if (button) button.disabled = true;
                try {
                    await QX.api(`${QX.ctx}/api/v1/articles/${articleId(root)}/comments`, {
                        method: "POST",
                        body: {content, parentId: Number(form.dataset.parentId || 0)}
                    });
                    textarea.value = "";
                    form.dataset.parentId = "0";
                    textarea.placeholder = "说点什么…";
                    await loadComments(root);
                    await refreshState(root);
                    QX.toast("已发布");
                } catch (e) {
                    QX.toast(e.message || "发布失败", "error");
                } finally {
                    if (button) button.disabled = false;
                }
            });
        }
    }

    // 减少推荐：发现页卡片 / 详情页
    document.addEventListener("click", async (event) => {
        const button = event.target.closest("[data-feedback]");
        if (!button) return;
        const id = button.dataset.feedback;
        if (!id || button.disabled) return;
        button.disabled = true;
        try {
            await QX.api(`${QX.ctx}/api/v1/feedback`, {method: "POST", body: {articleId: Number(id)}});
            const card = button.closest(".feed-card");
            if (card) card.remove();
            const modal = button.closest("#detail-modal");
            if (modal) {
                modal.hidden = true;
                document.body.style.overflow = "";
            }
            QX.toast("已减少推荐");
        } catch (e) {
            button.disabled = false;
            QX.toast(e.message || "操作失败", "error");
        }
    });

    // 发现弹层：feed.js 填充数据后初始化
    document.addEventListener("qx:detail", () => {
        const modal = document.getElementById("detail-modal");
        if (!modal) return;
        bind(modal);
        loadComments(modal);
    });

    document.addEventListener("DOMContentLoaded", () => {
        const page = document.querySelector("main.article-page");
        if (page) {
            bind(page);
            loadComments(page);
        }
        const modal = document.getElementById("detail-modal");
        if (modal && !modal.hidden && modal.dataset.articleId) {
            bind(modal);
            loadComments(modal);
        }
    });
})();
