/* ==================== 聊天页「退出」按钮 ==================== */
/*
 * 单独放一个文件，是为了不改动 chat.js：
 * chat.js 负责聊天，这里只负责"退出登录"一件事，互不干扰。
 * 监控页不在聊天页放入口（避免其他用户顺着链接看到在线情况），直接输网址打开：
 *   http://localhost:8080/<项目名>/chat/monitor.html
 */

(function () {
    'use strict';

    // chat.html 的地址形如 /CN/chat/chat.html，去掉末尾的 /chat/chat.html 就是上下文路径
    const CTX = location.pathname.replace(/\/chat\/chat\.html$/, '');

    const logoutBtn = document.getElementById('logout-btn');
    if (!logoutBtn) {
        return;
    }

    logoutBtn.addEventListener('click', function () {
        if (!confirm('确定要退出登录吗？退出后在线状态会立刻变为离线。')) {
            return;
        }
        // 先告诉后端"我注销了"：后端会清 session，并把这个人从在线登记表里摘掉（注销 = 下线）
        fetch(CTX + '/logout', { method: 'POST', credentials: 'same-origin' })
            .catch(function () {
                //网络异常也照样退出本地登录态，不然会卡在聊天页
            })
            .then(function () {
                //前端本地清零，避免别人用这个浏览器打开 chat.html 还能看到聊天界面
                sessionStorage.removeItem('chatLogin');
                sessionStorage.removeItem('account');
                sessionStorage.removeItem('name');
                window.location.replace('../login.html');
            });
    });
})();
