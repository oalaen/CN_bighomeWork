function $(id) {
    return document.getElementById(id);
}

const verifyCode = new GVerify({
    id: "picyzm",
    type: "blend"
});

function checkPasswordStrength(pwd) {
    if (pwd.length < 6 || /^[0-9]+$/.test(pwd)
        || /^[a-z]+$/.test(pwd) || /^[A-Z]+$/.test(pwd)) {
        return "wp";
    } else if (/^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z]).{6,}$/.test(pwd)) {
        return "sp";
    }
    return "mp";
}

let pid = "wp";

function showPasswordStrength(password) {
    ["wp", "mp", "sp"].forEach(function (id) {
        $(id).className = "";
    });

    pid = checkPasswordStrength(password);
    $(pid).className = "mark";
}

async function postForm(endpoint, values) {
    const url = new URL(endpoint, window.location.href);
    const body = new URLSearchParams();

    Object.keys(values).forEach(function (key) {
        body.append(key, values[key]);
    });

    const response = await fetch(url, {
        method: "POST",
        credentials: "same-origin",
        headers: {
            "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"
        },
        body: body.toString()
    });

    let result;
    try {
        result = await response.json();
    } catch (error) {
        throw new Error("服务器返回内容无法识别，请检查 Tomcat 部署和后端日志。");
    }

    if (!response.ok || !result || result.code !== 1) {
        throw new Error(result && result.msg ? result.msg : "请求失败，请稍后重试。");
    }

    return result;
}

// 注册：先在前端检查输入，再把用户名和密码提交给 RegisterServlet。
async function register(event) {
    event.preventDefault();

    const form = $("registerFrm");
    const user = $("regUser").value.trim();
    const pwd1 = $("regPwd1").value;
    const pwd2 = $("regPwd2").value;
    const vcode = $("vcode").value.trim();

    showPasswordStrength(pwd1);

    if (!user) {
        alert("请输入用户名。");
        return;
    }

    if (pid === "wp") {
        alert("密码太弱！密码至少6位，不能仅使用纯数字或同一种大小写英文字母。");
        return;
    }

    if (pwd1 !== pwd2) {
        alert("两次密码输入不一致！");
        return;
    }

    if (!verifyCode.validate(vcode)) {
        alert("校验码不正确！");
        verifyCode.refresh();
        $("vcode").value = "";
        return;
    }

    const submitButton = form.querySelector('input[type="submit"]');
    submitButton.disabled = true;

    try {
        const result = await postForm("register", {
            user: user,
            pwd1: pwd1,
            pwd2: pwd2
        });

        // 注册成功只表示后端已经完成数据库插入；用户仍需主动登录。
        const assignedAccount = result.data && result.data.account;
        alert((result.msg || "注册成功，请登录。") + (assignedAccount ? "\n您的账号是：" + assignedAccount + "\n请妥善保存。" : ""));

        $("loginAccount").value = assignedAccount || "";
        $("loginUser").value = user;
        $("registerFrm").style.display = "none";
        $("loginFrm").style.display = "block";

        form.reset();
        showPasswordStrength("");
        verifyCode.refresh();
    } catch (error) {
        alert(error.message);
        verifyCode.refresh();
        $("vcode").value = "";
    } finally {
        submitButton.disabled = false;
    }
}

$("registerFrm").addEventListener("submit", register);

// 注册表单重置时，同时重置密码强度提示和验证码。
$("registerFrm").querySelector('input[type="reset"]').addEventListener("click", function () {
    showPasswordStrength("");
    verifyCode.refresh();
});

// 登录页面与注册页面切换。
$("toRegBtn").addEventListener("click", function () {
    $("loginFrm").style.display = "none";
    $("registerFrm").style.display = "block";
    verifyCode.refresh();
});

$("toLoginBtn").addEventListener("click", function () {
    $("registerFrm").style.display = "none";
    $("loginFrm").style.display = "block";
});

// 登录：调用 LoginServlet，只有服务器验证成功后才进入聊天页面。
$("loginFrm").addEventListener("submit", async function (event) {
    event.preventDefault();

    const account = $("loginAccount").value.trim();
    const user = $("loginUser").value.trim();
    const password = $("loginPwd").value;

    if (!account || !user || !password) {
        alert("请输入账号、用户名和密码。");
        return;
    }

    const submitButton = $("loginBtn");
    submitButton.disabled = true;

    try {
        const result = await postForm("login", {
            account: account,
            user: user,
            pwd1: password
        });

        // chat.html 和 chat.js 仍使用这些 sessionStorage 字段显示当前用户。
        // 真正的登录身份由服务器端 HttpSession 和 AuthFilter 负责验证。
        if (!result.data || result.data.account == null || !result.data.name) {
            throw new Error("登录响应缺少用户信息，请检查 LoginServlet。");
        }

        sessionStorage.setItem("chatLogin", "true");
        sessionStorage.setItem("account", String(result.data.account));
        sessionStorage.setItem("name", result.data.name);

        window.location.href = new URL("chat/chat.html", window.location.href).toString();
    } catch (error) {
        alert(error.message);
    } finally {
        submitButton.disabled = false;
    }
});

// 跳转到独立的密码找回页面。
$("toRecoverBtn").addEventListener("click", function () {
    window.location.href = new URL("recover-password.html", window.location.href).toString();
});
