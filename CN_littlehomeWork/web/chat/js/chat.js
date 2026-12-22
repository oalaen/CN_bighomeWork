
// 模拟数据
//所有用户列表
/*
let userList = [
    { id: 1, name: "张三" ,unread:23},
    { id: 2, name: "李四" ,unread:64},
    { id: 3, name: "王五" ,unread:43},
    { id: 4, name: "陈六" ,unread:82},
    { id: 5, name: "赵七" ,unread:100},
    { id: 6, name: "林八" ,unread:999},
    { id: 7, name: "魏九" ,unread:24},
    { id: 8, name: "吴十" ,unread:1},
    { id: 9, name: "杨十一" ,unread:9}
];

//在线用户id数组
let onlineUser = [1, 5, 9, 7, 2];
}*/
//因为数据库建表里面，user的表字段是account，所以这里用account代替id

//12.22更新，之前是文本静态模拟列表，现设置变量以承接用户信息
const CTX = location.pathname.replace(/\/chat\/chat\.html$/, '');
const myAccount = Number(sessionStorage.getItem("account") || 0);
const myName = sessionStorage.getItem("name") || ("用户" + myAccount);

let users = [];          // [{account, name, status}]
const records = {};      // records[对方account] = [{from:'me'|'other', text, time}]
const unread = {};       // unread[对方account] = 数字
let activeId = null;     // 当前会话对方 account
let ws = null;
let pendingHistory = null; // 当前等待的历史请求目标，避免快速切人时串数据
    function $(id) {
        return document.getElementById(id);
    }



///////第一段修改截止到此处
    //leftbar
//先将所有已存用户逐行显示在sidebar中
function sidebarDisplay() {
    let sidebarHtml = "";
    users.forEach(e => {
        let situation = e.status === 1 ? 'online' : 'offline';//在线状态，默认不在
        let n=unread[e.account]||0;
        //12.23 修改：onlineUser 数组已废弃，在线状态上一行已用 e.status 判断，注释掉
        // if (onlineUser.includes(e.id)) {//若在线
        //     situation = 'online';
        // }
        //未读消息显示（e.unread 字段已不存在，改用 unread 表里算出的 n）
        let unreadHtml = n > 0 ? `<span class="unread-msg">${n > 99 ? "99+" : n}</span>` : "";
        sidebarHtml += `<div data-id="${e.account}" data-name="${e.name}" class="chooseUser">
                        <div class="username">${e.name}
                            <span class="situationDisplay-${situation}"></span>
                        </div>
                        ${unreadHtml}
                    </div>`;
    });
    $('user-sidebar').innerHTML = sidebarHtml;


}

//11.8更新
//头像底色，随便选定的，后续可以换成图片头像，或者直接在此处修改
const avatarColaors = ["#00aeec", "#ff7f50", "#7a9e7e", "#8a7fe3", "#e3708a", "#c8a45c", "#5a9bd4", "#8f8f8f", "#d4756b"]
function avatarColor(id) {
        return avatarColaors[id % avatarColaors.length];
    }
//let activeId = null;//当前打开的会话用户id

function escaperHtml(str) {//转义html标签
    //把所有特殊字符转为纯文本
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}
/*根据提示写的，暂不确定是否真的有用 */
//12.23 修改：与上面第 87 行的 avatarColor 完全重复，注释掉
// function avatarColor(id) {//根据用户id返回头像颜色
//     return avatarColaors[id % avatarColaors.length];
// }
//生成时间文本 格式为 “2026年11月8日 17:20”
//12.23 修改：日期分隔已由 renderMessages 按天自动处理，这两个函数不再被引用，注释掉
// function fullTimeLabel() {
//     const d = new Date();
//     const p = n => (n < 10 ? "0" + n : "" + n);
//     return `${d.getFullYear()}年
//     ${d.getMonth() + 1}月
//     ${d.getDate()}日 ${p(d.getHours())}:
//     ${p(d.getMinutes())}`
// }
// function dateOf(label) {
//     return label.split(" ")[0];
// }
//根据id号取某用户的聊天记录，没有就新建一个空对话
/*
function getRecord(id) {
    if (!chatRecords[id]) {
        chatRecords[id] = [];
    }
    return chatRecords[id];
}*/

//重点！点击用户头像打开对应会话！
function openChat(account) {
    activeId = account;
    unread[account] = 0;          // 你现在写的是 user.unread = 0，account 方案下要改
    sidebarDisplay();

    const user = users.find(u => u.account === account);
    $('chat-title').textContent = user ? user.name : ("用户" + account);

    const input = $('msg-input');
    input.disabled = false;
    input.placeholder = "请输入消息内容";   // 不是 placehold
    input.value = "";

    $('message-list').innerHTML = `<div class="empty-tip">加载中…</div>`;
    pendingHistory = account;
    if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(JSON.stringify({ type: "get_history", rcv_account: account }));
    }

    input.focus();
    updateCounter();
}
/*
function openChat(id) {
    activeId = id;
    let user = userList.find(e => e.id === id);
    user.unread = 0;//打开会话后，未读消息清零,打开即为已读
    sidebarDisplay();//刷新侧边栏，清除未读消息提示
    $('chat-title').textContent = user.name;//显示当前会话用户的名字

    let input = $('msg-input');
    input.disabled = false;
    input.placehold = "请输入消息内容";
    input.value = "";
    updateCounter();//后面会写到这个，负责字数统计和发送按钮的状态
    renderMessages();
    input.focus();
}*/
//渲染消息列表，还没开始做
//12.22更新一下渲染消息
function getRecord(id) {
    if (!records[id]) records[id] = [];
    return records[id];
}
function renderMessages() {
    const box = $('message-list');
    if (activeId === null) {
        box.innerHTML = `<div class="empty-tip">从左侧选择一个会话开始聊天</div>`;
        return;
    }
    let list = getRecord(activeId);
    if (list.length === 0) {
        box.innerHTML = `<div class="empty-tip">还没有聊天记录，打个招呼吧</div>`;
        return;
    }

    let lastDate = null;
    let html = "";
    list.forEach(m => {
        const d = new Date(typeof m.time === 'number' ? m.time : String(m.time).replace(/-/g, '/'));
        const dateStr = `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`;
        if (dateStr !== lastDate) {
            html += `<div class="msg-time">${dateStr} ${formatTime(m.time)}</div>`;
            lastDate = dateStr;
        }
//换天了才插入一条新日期，同一天里连续几十条消息只显示一次日期。↑
        const isSelf = m.from === 'me';
        //后端给的是 src_account
        //这部分是ai写的，还完全没有弄明白
        const who = isSelf ? myName : (users.find(u => u.account === activeId)?.name || "对方");
        const account = isSelf ? myAccount : activeId;
        const av = `<div class="avatar" style="background:${avatarColor(account)}">${escaperHtml(who.slice(-2))}</div>`;
        const bubble = `<div class="msg-bubble">${escaperHtml(m.text)}</div>`;

        html += isSelf
            ? `<div class="msg-item self">${bubble}${av}</div>`
            : `<div class="msg-item">${av}${bubble}</div>`;
    });

    box.innerHTML = html;
    box.scrollTop = box.scrollHeight;
}
//12.22新增两个方法
function loadUsers() {
    return fetch(CTX + '/users')
        .then(r => r.json())
        .then(res => {
            if (res.code === 1) {
                users = res.data.filter(u => u.account !== myAccount);
                sidebarDisplay();
            } else {
                alert(res.msg || "获取用户列表失败");
            }
        });
}
function formatTime(v) {
    const d = new Date(typeof v === 'number' ? v : String(v).replace(/-/g, '/'));
    if (isNaN(d.getTime())) return '';
    const p = n => (n < 10 ? "0" + n : "" + n);
    return p(d.getHours()) + ":" + p(d.getMinutes());
}


//输入框
function updateCounter() {
    const len = $('msg-input').value.length;
    $('char-count').textContent = len + "/500";
    $('send-btn').disabled = !(activeId !== null && len > 0 && ws && ws.readyState === WebSocket.OPEN);
}
//发送消息
function sendMessage() {
    if (activeId === null) {
        return;
    }
    let input = $('msg-input');
   // let content = input.value.trim();
    //因为content这个变量没用到，下面判断语句用的text还未定义，所以修改
    const text=input.value.trim();
    if (!text) {
        return;
    }
    //12.23 修改：这段旧逻辑会往数组里塞 {time: now} 这种只有时间的假记录，
    //renderMessages 遍历到时 m.text 是 undefined，会渲染出一个写着 undefined 的气泡，
    //而日期分隔已经由 renderMessages 里 dateStr !== lastDate 那段自动处理，整段注释掉
    // let record = getRecord(activeId);
    // let now = fullTimeLabel();
    // //如果上一条时间分隔不是今天，补一行新的时间
    // let lastTimeMsg = null;
    // for (let i = record.length - 1; i >= 0; i--) {
    //     if (record[i].time) {
    //         lastTimeMsg = record[i];
    //         break;
    //     }
    // }
    // if (!lastTimeMsg || dateOf(lastTimeMsg.time) !== dateOf(now)) {
    //     record.push({ time: now });
    // }
    if (!ws || ws.readyState !== WebSocket.OPEN) {
        alert("连接已断开，请刷新页面");
        return;
    }
    ws.send(JSON.stringify({
        type: "private_msg",
        rcv_account: activeId,
        content: text
    }));

    //12.23 修改：record 和 getRecord(activeId) 是同一个数组引用，这句会让消息重复两条且缺 time，注释掉
    // record.push({ from: 'me', text: text });
//下面这一句叫本地乐观追加，暂未理解，保留一下
    getRecord(activeId).push({ from: 'me', text: text, time: Date.now() });

    input.value = "";
    updateCounter();
    renderMessages();
    input.focus();
}
/* ==================== WebSocket ==================== */
function connectWS() {
    const proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
    ws = new WebSocket(`${proto}//${location.host}${CTX}/chat?account=${myAccount}`);

    ws.onopen = () => {
        console.log("WebSocket 已连接");
        updateCounter();
    };

    ws.onmessage = evt => {
        let msg;
        try { msg = JSON.parse(evt.data); } catch (e) { return; }

        switch (msg.type) {
            case "get_history": {
                // 后端把 List<ChatMsg> 序列化成一个字符串塞在 content 里
                const list = JSON.parse(msg.content || "[]");
                const target = pendingHistory;
                if (target === null) return;

                records[target] = list.map(it => ({
                    from: it.src_account === myAccount ? 'me' : 'other',
                    text: it.chatContent,
                    time: it.chatTime
                }));
                pendingHistory = null;

                if (activeId === target) renderMessages();
                break;
            }

            case "private_msg": {
                // 只有别人发给我的才会推过来
                const from = msg.src_account;
                getRecord(from).push({
                    from: 'other',
                    text: msg.content,
                    time: msg.chatTime
                });

                if (from === activeId) {
                    renderMessages();
                    ws.send(JSON.stringify({ type: "mark_read", src_account: from }));
                } else {
                    unread[from] = (unread[from] || 0) + 1;
                    // 会话不在当前列表里（新用户），刷新一下列表
                    if (!users.some(u => u.account === from)) {
                        loadUsers().then(sidebarDisplay);
                    }
                    sidebarDisplay();
                }
                break;
            }

            case "success":
                break;

            case "error":
                alert(msg.errorMsg || "操作失败");
                break;
        }
    };

    ws.onclose = () => {
        console.log("WebSocket 已断开");
        updateCounter();
    };

    ws.onerror = e => console.error("WebSocket 异常", e);
}

// ========== 事件绑定 ==========

//左侧列表用事件委托，点击哪一项就打开哪一项
$('user-sidebar').addEventListener('click', e => {
    let item = e.target.closest('.chooseUser')  ;
    if (!item) {
        return;
    }
    openChat(Number(item.dataset.id));
});
$('send-btn').addEventListener('click', sendMessage);
$('msg-input').addEventListener('input', updateCounter);
$('msg-input').addEventListener('keydown', e => {
    if(e.key==='Enter'&&!e.shiftKey){
        e.preventDefault();
        sendMessage();
    }
});
//关标签页就断掉ws的连接
window.addEventListener('beforeunload', () => {
    if (ws) ws.close();
});

//初始化
//12.23 修改：原来只调了 sidebarDisplay()，导致 connectWS() 从没被调用、ws 永远是 null、
//发送按钮永远灰着。这里补上登录校验 + 拉用户列表 + 建立 WebSocket 连接
if (!myAccount) {
    alert("登录信息丢失，请重新登录");
    location.replace("../login.html");
} else {
    sidebarDisplay();
    loadUsers();
    connectWS();
}