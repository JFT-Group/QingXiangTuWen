(function () {
    "use strict";

    const form = document.getElementById("password-form");
    if (!form) {
        return;
    }
    const oldInput = document.getElementById("pwd-old");
    const newInput = document.getElementById("pwd-new");
    const confirmInput = document.getElementById("pwd-confirm");
    const saveButton = document.getElementById("pwd-save");

    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        if (!oldInput.value) {
            QX.toast("请填写原密码", "error");
            oldInput.focus();
            return;
        }
        if (!newInput.value || newInput.value.length < 6) {
            QX.toast("新密码至少 6 位", "error");
            newInput.focus();
            return;
        }
        if (newInput.value !== confirmInput.value) {
            QX.toast("两次输入的新密码不一致", "error");
            confirmInput.focus();
            return;
        }
        const busy = QX.busy("修改中…");
        saveButton.disabled = true;
        try {
            await QX.api(QX.ctx + "/api/v1/me/password", {
                method: "PUT",
                body: {oldPassword: oldInput.value, newPassword: newInput.value}
            });
            QX.toast("密码已修改，请用新密码重新登录");
            setTimeout(function () {
                QX.go("/login");
            }, 900);
        } catch (error) {
            QX.toast(error.message || "修改失败", "error");
        } finally {
            busy.done();
            saveButton.disabled = false;
        }
    });
})();
