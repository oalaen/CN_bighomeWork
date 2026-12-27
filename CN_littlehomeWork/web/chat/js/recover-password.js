function $(id) {
    return document.getElementById(id);
}

async function submitRecovery(event) {
    event.preventDefault();
    const account = $("recoverAccount").value.trim();
    const user = $("recoverUser").value.trim();
    const pwd1 = $("recoverPwd1").value;
    const pwd2 = $("recoverPwd2").value;

    if (!account || Number(account) <= 0 || !user) {
        alert("请输入有效的账号和用户名。");
        return;
    }
    if (pwd1.length < 6 || pwd1.length > 64 || /^[0-9]+$/.test(pwd1)
            || /^[a-z]+$/.test(pwd1) || /^[A-Z]+$/.test(pwd1)) {
        alert("新密码须为6至64位，不能仅为纯数字或同一种大小写英文字母。");
        return;
    }
    if (pwd1 !== pwd2) {
        alert("两次密码输入不一致。");
        return;
    }

    const button = $("recoverBtn");
    button.disabled = true;
    try {
        const body = new URLSearchParams();
        body.append("account", account);
        body.append("user", user);
        body.append("pwd1", pwd1);
        body.append("pwd2", pwd2);
        const response = await fetch(new URL("recover-password", window.location.href), {
            method: "POST",
            credentials: "same-origin",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: body.toString()
        });
        let result;
        try {
            result = await response.json();
        } catch (e) {
            throw new Error("服务器返回内容无法识别，请检查 Tomcat 部署和后端日志。");
        }
        if (!response.ok || !result || result.code !== 1) {
            throw new Error(result && result.msg ? result.msg : "密码重置失败。");
        }
        alert(result.msg || "密码重置成功，请使用新密码登录。");
        window.location.href = new URL("login.html", window.location.href).toString();
    } catch (error) {
        alert(error.message);
    } finally {
        button.disabled = false;
    }
}

$("recoverFrm").addEventListener("submit", submitRecovery);
$("backLoginBtn").addEventListener("click", function () {
    window.location.href = new URL("login.html", window.location.href).toString();
});
