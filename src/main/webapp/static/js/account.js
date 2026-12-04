(function () {
    "use strict";

    const avatarBox = document.getElementById("me-avatar");
    const avatarTrigger = document.getElementById("avatar-trigger");
    const avatarInput = document.getElementById("avatar-input");
    const editToggle = document.getElementById("edit-toggle");
    const panel = document.getElementById("profile-edit-panel");
    const form = document.getElementById("profile-form");
    const nicknameInput = document.getElementById("profile-nickname");
    const bioInput = document.getElementById("profile-bio");
    const saveButton = document.getElementById("profile-save");
    const cancelButton = document.getElementById("profile-cancel");
    const nicknameText = document.getElementById("account-name");
    const bioText = document.getElementById("me-bio");

    function setAvatar(url) {
        avatarBox.innerHTML = "";
        if (url) {
            const img = document.createElement("img");
            img.src = QX.ctx + url;
            img.alt = "头像";
            avatarBox.appendChild(img);
        } else {
            avatarBox.textContent = (nicknameText.textContent || "?").trim().slice(0, 1);
        }
        const top = document.querySelector(".qx-avatar-sm");
        if (top) {
            top.innerHTML = "";
            if (url) {
                const img = document.createElement("img");
                img.src = QX.ctx + url;
                img.alt = "";
                top.appendChild(img);
            } else {
                top.textContent = (nicknameText.textContent || "?").trim().slice(0, 1);
            }
        }
    }

    if (avatarTrigger && avatarInput) {
        avatarTrigger.addEventListener("click", function () {
            avatarInput.click();
        });
        avatarInput.addEventListener("change", async function () {
            const file = avatarInput.files && avatarInput.files[0];
            if (!file) {
                return;
            }
            avatarTrigger.disabled = true;
            const overlay = QX.busy("正在上传头像…");
            try {
                const data = new FormData();
                data.append("file", file);
                const uploaded = await QX.upload(QX.ctx + "/api/v1/files/avatar", data,
                    function (ratio) {
                        overlay.progress(ratio);
                    });
                const user = await QX.api(QX.ctx + "/api/v1/me/profile", {
                    method: "PUT",
                    body: {avatarUrl: uploaded.url}
                });
                setAvatar(user.avatarUrl);
                QX.toast("头像已更新");
            } catch (e) {
                QX.toast(e.message || "头像上传失败", "error");
            } finally {
                overlay.done();
                avatarTrigger.disabled = false;
                avatarInput.value = "";
            }
        });
    }

    function setEditing(editing) {
        panel.hidden = !editing;
        editToggle.setAttribute("aria-expanded", editing ? "true" : "false");
        if (editing) {
            nicknameInput.focus();
        }
    }

    function resetForm() {
        nicknameInput.value = (nicknameText.textContent || "").trim();
        bioInput.value = bioText.textContent.trim();
    }

    if (editToggle && panel && form) {
        editToggle.addEventListener("click", function () {
            const willOpen = panel.hidden;
            if (willOpen) {
                resetForm();
            }
            setEditing(willOpen);
        });
        cancelButton.addEventListener("click", function () {
            resetForm();
            setEditing(false);
        });

        form.addEventListener("submit", async function (event) {
            event.preventDefault();
            const nickname = nicknameInput.value.trim();
            if (!nickname) {
                QX.toast("昵称不能为空", "error");
                nicknameInput.focus();
                return;
            }
            saveButton.disabled = true;
            try {
                const user = await QX.api(QX.ctx + "/api/v1/me/profile", {
                    method: "PUT",
                    body: {nickname: nickname, bio: bioInput.value}
                });
                nicknameText.textContent = user.nickname;
                const bio = (user.bio || "").trim();
                bioText.textContent = bio;
                bioText.hidden = !bio;
                const topName = document.querySelector(".qx-user-name");
                if (topName) {
                    topName.textContent = user.nickname;
                }
                if (!user.avatarUrl) {
                    setAvatar(null);
                }
                resetForm();
                setEditing(false);
                QX.toast("资料已保存");
            } catch (e) {
                QX.toast(e.message || "保存失败", "error");
            } finally {
                saveButton.disabled = false;
            }
        });
    }

    /* ---------------- 修改密码 ---------------- */

    const pwdForm = document.getElementById("password-form");
    const pwdOld = document.getElementById("pwd-old");
    const pwdNew = document.getElementById("pwd-new");
    const pwdConfirm = document.getElementById("pwd-confirm");
    const pwdSave = document.getElementById("pwd-save");

    if (pwdForm) {
        pwdForm.addEventListener("submit", async function (event) {
            event.preventDefault();
            if (!pwdOld.value) {
                QX.toast("请填写原密码", "error");
                return;
            }
            if (!pwdNew.value || pwdNew.value.length < 6) {
                QX.toast("新密码至少 6 位", "error");
                return;
            }
            if (pwdNew.value !== pwdConfirm.value) {
                QX.toast("两次输入的新密码不一致", "error");
                return;
            }
            const busy = QX.busy("修改中…");
            pwdSave.disabled = true;
            try {
                await QX.api(QX.ctx + "/api/v1/me/password", {
                    method: "PUT",
                    body: {oldPassword: pwdOld.value, newPassword: pwdNew.value}
                });
                QX.toast("密码已修改，请用新密码重新登录");
                setTimeout(function () {
                    QX.go("/login");
                }, 900);
            } catch (e) {
                QX.toast(e.message || "修改失败", "error");
            } finally {
                busy.done();
                pwdSave.disabled = false;
            }
        });
    }
})();
