/* ==================== 在线用户监控页逻辑 ==================== */
/*
 * 和后端的分工：
 * 1. 页面一打开连 ws://<host>/monitor，后端 OnlineMonitorWebSocket 立刻推一份完整快照；
 * 2. 之后只要有用户上线/下线（或注销），后端 OnlineUserRegistry 都会主动再推一份最新快照；
 * 3. 前端只负责"收到快照就整体重绘"，不需要自己判断谁上线谁下线，逻辑简单也不会错位。
 */

(function () {
    'use strict';

    // chat.html 在 /chat/ 目录下，这里把 /chat/monitor.html 去掉得到项目上下文路径（如 /CN 或空串）
    const CTX = location.pathname.replace(/\/chat\/monitor\.html$/, '');
    const myAccount = Number(sessionStorage.getItem('account') || 0);
    const myName = sessionStorage.getItem('name') || ('用户' + myAccount);

    let ws = null;              // 监控专用 WebSocket
    let retryTimer = null;      // 断线重连定时器
    const knownEvents = {};     // 已经见过的事件 key，用来判断哪条是"刚来的"，只给它加淡入动画

    function $(id) {
        return document.getElementById(id);
    }

    function esc(str) {
        return String(str == null ? '' : str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    // ==================== 连接状态 ====================
    function setConnState(online) {
        const state = $('conn-state');
        state.className = online ? 'on' : 'off';
        state.textContent = online ? '● 已连接' : '● 已断开，正在重连…';
    }

    // ==================== 渲染：左栏事件 ====================
    function renderEvents(events) {
        const box = $('event-list');
        if (!events || events.length === 0) {
            box.innerHTML = '<div class="empty-tip">等待用户登录或下线…</div>';
            $('event-count').textContent = '0 条';
            return;
        }

        let html = '';
        events.forEach(function (e, index) {
            // 一条事件的唯一标记：时间 + 动作 + 账号
            const key = e.time + '|' + e.action + '|' + e.account;
            const isFresh = !knownEvents[key];
            knownEvents[key] = true;

            const isLogin = e.action === 'login';
            // 列表是新的在上，所以只有 index 为 0 且是新事件时才播淡入动画
            const flashClass = (isFresh && index === 0) ? ' flash' : '';
            html += '<div class="event-item' + flashClass + '">'
                + '<span class="event-time">' + esc(e.time) + '</span>'
                + '<span class="event-tag ' + (isLogin ? 'in' : 'out') + '">' + (isLogin ? '上线' : '下线') + '</span>'
                + '<span class="event-name">' + esc(e.name) + '（' + esc(e.account) + '）</span>'
                + '<span class="event-extra">当前在线 ' + esc(e.onlineCount) + ' 人</span>'
                + '</div>';
        });
        box.innerHTML = html;
        $('event-count').textContent = events.length + ' 条';
    }

    // ==================== 渲染：右栏上下两块 ====================
    function renderUsers(listId, countId, users, dotClass, emptyText) {
        const box = $(listId);
        const list = users || [];
        if (list.length === 0) {
            box.innerHTML = '<div class="empty-tip">' + emptyText + '</div>';
            $(countId).textContent = '0 人';
            return;
        }
        box.innerHTML = list.map(function (u) {
            return '<div class="user-item">'
                + '<span class="dot ' + dotClass + '"></span>'
                + '<span class="user-name">' + esc(u.name) + '</span>'
                + '<span class="user-account">' + esc(u.account) + '</span>'
                + '</div>';
        }).join('');
        $(countId).textContent = list.length + ' 人';
    }

    // ==================== 收到快照后整体重绘 ====================
    function renderSnapshot(data) {
        renderEvents(data.events);
        // 在线：绿点；离线：灰点
        renderUsers('online-list', 'online-count', data.online, 'online', '暂无在线用户');
        renderUsers('offline-list', 'offline-count', data.offline, 'offline', '暂无离线用户');
        $('header-time').textContent = '服务器时间 ' + (data.serverTime || '');
    }

    // ==================== WebSocket ====================
    function connect() {
        if (retryTimer) {
            clearTimeout(retryTimer);
            retryTimer = null;
        }
        const proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
        ws = new WebSocket(proto + '//' + location.host + CTX + '/monitor?account=' + myAccount);

        ws.onopen = function () {
            setConnState(true);
            console.log('监控连接已建立，监控者：' + myName);
        };

        ws.onmessage = function (evt) {
            let data;
            try {
                data = JSON.parse(evt.data);
            } catch (e) {
                return;
            }
            if (data && data.type === 'snapshot') {
                renderSnapshot(data);
            }
        };

        ws.onclose = function () {
            setConnState(false);
            //秒断秒重连没有意义，等 3 秒再来一次
            retryTimer = setTimeout(connect, 3000);
        };

        ws.onerror = function () {
            //出错就让 onclose 去负责重连
            try { ws.close(); } catch (e) { }
        };
    }

    //手动刷新：给后端发 refresh，后端只回给当前这一条连接
    $('refresh-btn').addEventListener('click', function () {
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send('refresh');
        } else {
            connect();
        }
    });

    // ==================== 系统通知 ====================
    const noticeMask = $('notice-mask');

    //当前会话能不能发通知、当前会话到底是谁（页面加载时问后端一次）
    let canSendNotice = true;
    let myIdentity = '';

    /*
     * 为什么要问后端：聊天页的登录身份存在 sessionStorage（各标签页各自一份），
     * 但接口鉴权看的是服务器 HttpSession（一个浏览器只有一份 JSESSIONID）。
     * 同一个浏览器里登录第二个账号会把第一个顶掉，这时"页面上以为自己是 admin"、
     * "服务器上其实是别人"，所以身份必须以服务器返回的为准。
     */
    function loadIdentity() {
        fetch(CTX + '/notice', { credentials: 'same-origin' })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (!res || res.code !== 1 || !res.data) {
                    return;
                }
                const d = res.data;
                myIdentity = (d.name || ('用户' + d.account)) + '（' + d.account + '）';
                canSendNotice = !!d.canSend;
                $('who-am-i').textContent = '当前身份：' + myIdentity;
                if (!canSendNotice) {
                    const btn = $('notice-btn');
                    btn.style.color = '#b0b4b9';
                    btn.title = '当前登录身份不是 admin，无法发送系统通知';
                }
            })
            .catch(function () {
                //查不到就先不拦，点发送时后端还会兜一层权限校验
            });
    }

    //弹窗底部的提示文字：成功绿色，失败红色
    function setNoticeMsg(text, isError) {
        const el = $('notice-msg');
        el.textContent = text;
        el.className = isError ? 'err' : '';
    }

    function openNotice() {
        if (!canSendNotice) {
            alert('当前登录身份是 ' + myIdentity + '，不是 admin，发不了系统通知。\n\n'
                + '小提示：同一个浏览器只有一个登录会话，后登录的账号会把前面那个顶掉。\n'
                + '要一边看监控一边发通知，请另开一个浏览器（或隐私窗口）登录 admin。');
            return;
        }
        $('notice-input').value = '';
        $('notice-count').textContent = '0';
        $('notice-send').disabled = false;
        setNoticeMsg('', false);
        noticeMask.classList.add('show');
        $('notice-input').focus();
    }

    function closeNotice() {
        noticeMask.classList.remove('show');
    }

    $('notice-btn').addEventListener('click', openNotice);
    $('notice-close').addEventListener('click', closeNotice);
    $('notice-cancel').addEventListener('click', closeNotice);
    //点弹窗外面的灰色遮罩可以关，点弹窗内部不关
    noticeMask.addEventListener('click', function (e) {
        if (e.target === noticeMask) {
            closeNotice();
        }
    });
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && noticeMask.classList.contains('show')) {
            closeNotice();
        }
    });
    $('notice-input').addEventListener('input', function () {
        $('notice-count').textContent = this.value.length;
    });

    $('notice-send').addEventListener('click', function () {
        const btn = this;
        const text = $('notice-input').value.trim();
        if (!text) {
            setNoticeMsg('通知内容不能为空', true);
            return;
        }

        btn.disabled = true;
        setNoticeMsg('发送中…', false);

        const body = new URLSearchParams();
        body.append('content', text);
        fetch(CTX + '/notice', {
            method: 'POST',
            credentials: 'same-origin',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: body.toString()
        })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res && res.code === 1) {
                    const d = res.data || {};
                    setNoticeMsg('已发送给 ' + (d.total || 0) + ' 位用户，其中 '
                        + (d.delivered || 0) + ' 人在线即时收到', false);
                    //给一眼确认时间，然后自动收起弹窗
                    setTimeout(closeNotice, 1800);
                } else {
                    let msg = (res && res.msg) || '发送失败';
                    //后端把"当前真实登录身份"带回来了，直接告诉用户是谁在挡着
                    if (res && res.data && res.data.account != null) {
                        myIdentity = (res.data.name || ('用户' + res.data.account)) + '（' + res.data.account + '）';
                        canSendNotice = false;
                        $('who-am-i').textContent = '当前身份：' + myIdentity;
                        msg += '。当前登录身份是 ' + myIdentity
                            + '，请用 admin 单独打开本页（另一个浏览器或隐私窗口）';
                    }
                    setNoticeMsg(msg, true);
                    btn.disabled = false;
                }
            })
            .catch(function () {
                setNoticeMsg('网络异常，发送失败', true);
                btn.disabled = false;
            });
    });

    //离开页面时把连接收干净
    window.addEventListener('beforeunload', function () {
        if (retryTimer) {
            clearTimeout(retryTimer);
        }
        if (ws) {
            ws.close();
        }
    });

    // ==================== 初始化 ====================
    if (!myAccount) {
        alert('登录信息丢失，请重新登录');
        location.replace('../login.html');
    } else {
        setConnState(false);
        loadIdentity();
        connect();
    }
})();
