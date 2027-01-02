
//因为数据库建表里面，user的表字段是account，所以这里用account代替id

//12.22更新，之前是文本静态模拟列表，现设置变量以承接用户信息
const CTX = location.pathname.replace(/\/chat\/chat\.html$/, '');
const myAccount = Number(sessionStorage.getItem("account") || 0);
const myName = sessionStorage.getItem("name") || ("用户" + myAccount);

let users = [];          // [{account, name, status}]
let groups = [];         // [{groupId, groupName}]
let activeType = 'private'; // 当前会话类型：private=私聊，group=群聊
const records = {};      // records[会话key] = [{from:'me'|'other', sender, text, time}]
const unread = {};       // unread[会话key] = 数字
let activeId = null;     // 当前会话：私聊为对方 account，群聊为 groupId
let ws = null;
let pendingHistory = null; // 当前等待的历史请求目标，避免快速切人时串数据

// 群聊记录在 records/unread 里用 g_ 前缀做 key，避免和私聊 account 撞号
function groupKey(groupId) { return 'g_' + groupId; }
function currentKey() { return activeType === 'group' ? groupKey(activeId) : activeId; }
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

//渲染左侧群聊分组列表
function renderGroups() {
    let html = "";
    groups.forEach(g => {
        let n = unread[groupKey(g.groupId)] || 0;
        let unreadHtml = n > 0 ? `<span class="unread-msg">${n > 99 ? "99+" : n}</span>` : "";
        html += `<div data-id="${g.groupId}" class="group-item">
                    <div class="username">${escaperHtml(g.groupName)}${unreadHtml}</div>
                 </div>`;
    });
    $('group-list').innerHTML = html || `<div class="empty-tip" style="height:auto;padding:8px 12px;">暂无群聊</div>`;
}

//点击群聊，打开群会话并拉取群历史
function openGroup(groupId) {
    activeType = 'group';
    activeId = groupId;
    stopFlashTitle();
    unread[groupKey(groupId)] = 0;
    $('invite-btn').style.display = 'inline';
    $('member-btn').style.display = 'inline';
    closeMemberPanel();
    renderGroups();

    const group = groups.find(g => g.groupId === groupId);
    $('chat-title').textContent = group ? group.groupName : ("群聊" + groupId);

    const input = $('msg-input');
    input.disabled = false;
    input.placeholder = "请输入群聊内容";
    input.value = "";

    $('message-list').innerHTML = `<div class="empty-tip">加载中…</div>`;
    fetch(CTX + '/group?groupId=' + groupId)
        .then(r => r.json())
        .then(res => {
            if (res.code !== 1) {
                $('message-list').innerHTML = `<div class="empty-tip">${escaperHtml(res.msg || "历史记录加载失败")}</div>`;
                return;
            }
            records[groupKey(groupId)] = (res.data || []).map(it => {
                const p = parseMsg(it.chatContent);
                return {
                    from: it.src_account === myAccount ? 'me' : 'other',
                    sender: it.src_account,
                    text: p.text,
                    file: p.file,
                    time: it.chatTime
                };
            });
            if (activeType === 'group' && activeId === groupId) renderMessages();
        })
        .catch(() => {
            if (activeType === 'group' && activeId === groupId) {
                $('message-list').innerHTML = `<div class="empty-tip">网络异常，群历史加载失败</div>`;
            }
        });

    input.focus();
    updateCounter();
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
    activeType = 'private';
    activeId = account;
    stopFlashTitle();
    unread[account] = 0;          // 你现在写的是 user.unread = 0，account 方案下要改
    $('invite-btn').style.display = 'none';
    $('member-btn').style.display = 'none';
    closeMemberPanel();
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
    const key = currentKey();
    let list = getRecord(key);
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
        //群聊/私聊统一按消息里的 sender（发送方账号）查昵称，查不到回退为“用户+账号”
        const senderAcc = m.sender !== undefined ? m.sender : (isSelf ? myAccount : activeId);
        const who = isSelf ? myName : (users.find(u => u.account === senderAcc)?.name || ("用户" + senderAcc));
        const account = senderAcc;
        const av = `<div class="avatar" style="background:${avatarColor(account)}">${escaperHtml(who.slice(-2))}</div>`;

        // 文件消息：渲染可点击下载链接；普通消息渲染纯文本
        const parsed = parseMsg(m.text);
        const file = m.file || parsed.file;
        let bubbleInner;
        if (file && file.path) {
            const href = CTX + '/' + file.path;
            const sizeText = file.size ? `<div class="file-size" style="font-size:12px;color:#99a2aa">${formatSize(file.size)}</div>` : '';
            bubbleInner = `<a class="file-link" href="${href}" download="${escaperHtml(file.name)}">📎 ${escaperHtml(file.name)}</a>${sizeText}`;
        } else {
            bubbleInner = escaperHtml(parsed.text);
        }
        const bubble = `<div class="msg-bubble">${bubbleInner}</div>`;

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
//拉取当前用户所在的群列表
function loadGroups() {
    return fetch(CTX + '/groups')
        .then(r => r.json())
        .then(res => {
            if (res.code === 1) {
                groups = res.data || [];
                renderGroups();
            }
        });
}

//新建群组：弹窗输入群名，调接口后刷新群列表
function createGroup() {
    const name = prompt("请输入新群名称：");
    if (name === null) return; // 点了取消
    const groupName = name.trim();
    if (!groupName) {
        alert("群名称不能为空");
        return;
    }
    const body = new URLSearchParams();
    body.append("groupName", groupName);
    fetch(CTX + '/group/create', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString()
    })
        .then(r => r.json())
        .then(res => {
            if (res.code === 1) {
                loadGroups();
            } else {
                alert(res.msg || "建群失败");
            }
        })
        .catch(() => alert("网络异常，建群失败"));
}

//打开邀请成员面板：列出不在当前群的其他用户
function openInvitePanel() {
    if (activeType !== 'group') {
        alert("仅群聊可以邀请成员");
        return;
    }
    fetch(CTX + '/group/members?groupId=' + activeId)
        .then(r => r.json())
        .then(res => {
            if (res.code !== 1) {
                alert(res.msg || "群成员加载失败");
                return;
            }
            const memberAccounts = (res.data || []).map(m => Number(m.account));
            const candidates = users.filter(u => u.account !== myAccount && !memberAccounts.includes(u.account));
            const list = $('invite-list');
            if (candidates.length === 0) {
                list.innerHTML = '<div class="invite-item" style="color:#99a2aa">没有可邀请的用户</div>';
            } else {
                list.innerHTML = candidates.map(u =>
                    `<div class="invite-item" data-account="${u.account}">
                        <span>${escaperHtml(u.name)}</span><span class="invite-add">邀请</span>
                    </div>`).join('');
            }
            $('invite-panel').style.display = 'block';
        })
        .catch(() => alert("网络异常，群成员加载失败"));
}

function closeInvitePanel() {
    $('invite-panel').style.display = 'none';
}

//打开群成员面板：列出当前群的成员、身份和在线状态
function openMemberPanel() {
    if (activeType !== 'group') {
        alert("仅群聊可以查看成员");
        return;
    }
    fetch(CTX + '/group/members?groupId=' + activeId)
        .then(r => r.json())
        .then(res => {
            if (res.code !== 1) {
                alert(res.msg || "群成员加载失败");
                return;
            }
            const members = res.data || [];
            const group = groups.find(g => g.groupId === activeId);
            $('member-panel-title').textContent =
                (group ? group.groupName : "群聊") + "（" + members.length + "人）";

            const list = $('member-list');
            if (members.length === 0) {
                list.innerHTML = '<div class="panel-empty">暂无成员</div>';
            } else {
                list.innerHTML = members.map(m => {
                    const acc = Number(m.account);
                    const isSelf = acc === myAccount;
                    const isOwner = Number(m.role) === 1;
                    //在线状态取自用户列表（0=下线，1=在线）；自己一定在线
                    const u = users.find(x => x.account === acc);
                    const online = isSelf ? true : (u && u.status === 1);
                    const name = escaperHtml(m.name || ("用户" + acc)) + (isSelf ? "（我）" : "");
                    const role = isOwner ? '<span class="member-role">群主</span>' : '';
                    const state = `<span class="member-state">${online ? "在线" : "离线"}</span>`;
                    return `<div class="member-item">
                                <span>${name}${role}</span>${state}
                            </div>`;
                }).join('');
            }
            //两个浮层不要叠在一起
            $('invite-panel').style.display = 'none';
            $('member-panel').style.display = 'block';
        })
        .catch(() => alert("网络异常，群成员加载失败"));
}

function closeMemberPanel() {
    $('member-panel').style.display = 'none';
}
function formatTime(v) {
    const d = new Date(typeof v === 'number' ? v : String(v).replace(/-/g, '/'));
    if (isNaN(d.getTime())) return '';
    const p = n => (n < 10 ? "0" + n : "" + n);
    return p(d.getHours()) + ":" + p(d.getMinutes());
}

// 文件消息约定：content 以 [file] 开头，格式 [file]文件名|路径|大小
// 解析出展示文本和文件对象；普通文本原样返回
function parseMsg(raw) {
    if (typeof raw === 'string' && raw.indexOf('[file]') === 0) {
        const parts = raw.slice(6).split('|');
        const file = { name: parts[0] || '文件', path: parts[1] || '', size: Number(parts[2] || 0) };
        return { text: '📎 ' + file.name, file };
    }
    return { text: raw == null ? '' : String(raw), file: null };
}

// 文件大小格式化
function formatSize(bytes) {
    if (!bytes || bytes <= 0) return '';
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / 1024 / 1024).toFixed(1) + ' MB';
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
    const text=input.value.trim();
    if (!text) {
        return;
    }
    if (!ws || ws.readyState !== WebSocket.OPEN) {
        alert("连接已断开，请刷新页面");
        return;
    }

    const key = currentKey();
    if (activeType === 'group') {
        //群聊：走 WebSocket group_msg，后端入库后推给群内其他成员
        ws.send(JSON.stringify({ type: "group_msg", group_id: activeId, content: text }));
    } else {
        //私聊：走 WebSocket private_msg
        ws.send(JSON.stringify({ type: "private_msg", rcv_account: activeId, content: text }));
    }

    //本地乐观追加一条自己发的消息
    getRecord(key).push({ from: 'me', sender: myAccount, text: text, time: Date.now() });

    input.value = "";
    updateCounter();
    renderMessages();
    input.focus();
}

//发送文件消息：把文件对象按约定编码进 content，复用现有私聊/群聊链路
function sendFileMessage(fileObj) {
    const key = currentKey();
    const encoded = '[file]' + fileObj.name + '|' + fileObj.path + '|' + fileObj.size;
    if (activeType === 'group') {
        ws.send(JSON.stringify({ type: "group_msg", group_id: activeId, content: encoded }));
    } else {
        ws.send(JSON.stringify({ type: "private_msg", rcv_account: activeId, content: encoded }));
    }
    getRecord(key).push({
        from: 'me',
        sender: myAccount,
        text: '📎 ' + fileObj.name,
        file: fileObj,
        time: Date.now()
    });
    renderMessages();
}

//选好文件后先上传到后端，成功再作为消息发出
function uploadAndSend(file) {
    if (!ws || ws.readyState !== WebSocket.OPEN) {
        alert("连接已断开，请刷新页面");
        return;
    }
    const fd = new FormData();
    fd.append('file', file);
    fetch(CTX + '/upload', { method: 'POST', body: fd })
        .then(r => r.json())
        .then(res => {
            if (res.code === 1) {
                sendFileMessage(res.data);
            } else {
                alert(res.msg || "文件上传失败");
            }
        })
        .catch(() => alert("网络异常，文件上传失败"));
}

/* ==================== WebSocket ==================== */
function connectWS() {
    const proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
    /*location.protocol是当前页面协议
    * HTTPs页面不能连ws，因为浏览器会拦截混合内容，所以必须跟着变成wss（websocket版的tls）
    * */
    ws = new WebSocket(`${proto}//${location.host}${CTX}/chat?account=${myAccount}`);

    ws.onopen = () => {
        console.log("WebSocket 已连接");
        updateCounter();
        //刷新字数“0/500”
    };
//evt是前端推送过来的原始字符，onmessage是消息入口
    ws.onmessage = evt => {
        let msg;
        //若帧的格式不对，丢弃
        try { msg = JSON.parse(evt.data); } catch (e) { return; }

        //case里的错误不会被吞掉，会出现在控制台，这样比较方便调试
        switch (msg.type) {
            //按类型分发（路由
                //先反序列化，才能读到type，反序列化就是JSON.parse(evt.data)
            case "get_history": {
                // 后端把 List<ChatMsg> 序列化成一个字符串塞在 content 里
                const list = JSON.parse(msg.content || "[]");
                const target = pendingHistory;
                //target用于临时记录这是谁的历史消息，收到响应后取回来当标签，确定在records里的位置
                //用于补救未带上下文的响应
                //没有在等历史，但是收到了历史包，当然是错误了，直接丢掉↓
                if (target === null) return;

                records[target] = list.map(it => {
                    const p = parseMsg(it.chatContent);
                    return {
                        from: it.src_account === myAccount ? 'me' : 'other',
                        sender: it.src_account,
                        text: p.text,
                        file: p.file,
                        time: it.chatTime
                    };
                });
                pendingHistory = null;

                if (activeId === target) renderMessages();
                break;
            }

            case "private_msg": {
                // 只有别人发给我的才会推过来
                const from = msg.src_account;
                const p = parseMsg(msg.content);
                getRecord(from).push({
                    from: 'other',
                    sender: from,
                    text: p.text,
                    file: p.file,
                    time: msg.chatTime
                });

                if (from === activeId && activeType === 'private') {
                    renderMessages();                //标为已读↓
                    ws.send(JSON.stringify({ type: "mark_read", src_account: from }));
                } else {
                    unread[from] = (unread[from] || 0) + 1;

                    // 会话不在当前列表里（新用户），刷新一下列表
                    if (!users.some(u => u.account === from)) {
                        loadUsers().then(sidebarDisplay);
                    }
                    sidebarDisplay();
                    flashTitle();

                }
                break;
            }

            case "group_msg": {
                // 群聊消息：推送给群内成员
                const gid = msg.group_id;
                const gkey = groupKey(gid);
                const p = parseMsg(msg.content);
                getRecord(gkey).push({
                    from: msg.src_account === myAccount ? 'me' : 'other',
                    sender: msg.src_account,
                    text: p.text,
                    file: p.file,
                    time: msg.chatTime
                });

                if (activeType === 'group' && activeId === gid) {
                    renderMessages();
                } else {
                    unread[gkey] = (unread[gkey] || 0) + 1;
                    renderGroups();
                    flashTitle();
                }
                break;
            }

            case "success":
                break;

            case "shake":
                //收到对方发来的窗口抖动
                shakeMain();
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
//左侧群聊列表点击委托
$('group-list').addEventListener('click', e => {
    let item = e.target.closest('.group-item');
    if (!item) {
        return;
    }
    openGroup(Number(item.dataset.id));
});
//新建群组按钮
$('create-group-btn').addEventListener('click', createGroup);

//邀请成员面板
$('invite-btn').addEventListener('click', openInvitePanel);
$('invite-close').addEventListener('click', closeInvitePanel);
//群成员面板
$('member-btn').addEventListener('click', openMemberPanel);
$('member-close').addEventListener('click', closeMemberPanel);
$('invite-list').addEventListener('click', e => {
    const item = e.target.closest('.invite-item');
    if (!item || !item.dataset.account) return;
    const invitee = Number(item.dataset.account);
    const body = new URLSearchParams();
    body.append('groupId', activeId);
    body.append('account', invitee);
    fetch(CTX + '/group/invite', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString()
    })
        .then(r => r.json())
        .then(res => {
            if (res.code === 1) {
                alert("已邀请入群");
                closeInvitePanel();
                openInvitePanel(); // 刷新候选列表
            } else {
                alert(res.msg || "邀请失败");
            }
        })
        .catch(() => alert("网络异常，邀请失败"));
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

                            //字体调整
let currentFontSize=Number(localStorage.getItem('chatFontSize')||16);
let currentFontFamily=localStorage.getItem('chatFontFamily')||'微软雅黑';

//只负责把当前字号/字体套到消息列表并写入本地缓存，不再在这里绑事件
function applyFont(){
    const list =$('message-list');
    list.style.fontSize=currentFontSize+'px';
    list.style.fontFamily=currentFontFamily;
    localStorage.setItem('chatFontSize',currentFontSize);
    localStorage.setItem('chatFontFamily',currentFontFamily);
}

//字体相关事件：只在这里绑定一次，避免重复 addEventListener 导致点一次跳多格
//字体最大值为24，最小值为12
$('font-size-minus').addEventListener('click',()=>{
    if(currentFontSize>12){
        currentFontSize--;
        applyFont();
    }
});
$('font-size-plus').addEventListener('click',()=>{
   if(currentFontSize<24){
       currentFontSize++;
       applyFont();
   }
});
$('font-family').addEventListener('change',()=> {
    currentFontFamily = $('font-family').value;
    applyFont();
});

// ==================== 气泡颜色 ====================
// 改为调整「自己发送的气泡」背景色；文字颜色按背景明暗自动取黑/白，保证可读
let currentBubbleColor = localStorage.getItem('chatBubbleColor') || '#00aeec';

//根据背景色的亮度决定文字用黑还是白（亮度公式 W3C 相对亮度近似）
function readableTextColor(hex) {
    const c = hex.replace('#', '');
    if (c.length !== 6) return '#ffffff';
    const r = parseInt(c.substring(0, 2), 16);
    const g = parseInt(c.substring(2, 4), 16);
    const b = parseInt(c.substring(4, 6), 16);
    const luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
    return luminance > 0.7 ? '#18191c' : '#ffffff';
}

function applyBubbleColor() {
    //用 CSS 变量驱动，改一次即可作用到所有已渲染/后续渲染的自发气泡
    document.documentElement.style.setProperty('--bubble-color', currentBubbleColor);
    document.documentElement.style.setProperty('--bubble-text', readableTextColor(currentBubbleColor));
    localStorage.setItem('chatBubbleColor', currentBubbleColor);
    const picker = $('bubble-color-picker');
    if (picker) picker.value = currentBubbleColor;
}

$('bubble-color').addEventListener('click', () => $('bubble-color-picker').click());
$('bubble-color-picker').addEventListener('input', e => {
    currentBubbleColor = e.target.value;
    applyBubbleColor();
});
                        //消息提醒
let titleTimer=null;
const  originalTitle=document.title;
function flashTitle() {
    if (titleTimer) return;
    let dot = true;
    titleTimer = setInterval(() => {
        document.title = dot ? "● 新消息" : originalTitle;
        dot = !dot;
    }, 1000);
}
function stopFlashTitle() {
    if (titleTimer) { clearInterval(titleTimer); titleTimer = null; }
    document.title = originalTitle;
}
                    //截图保存（手动拉框选区，类似 QQ 截图）
let shotState = null; // 截图会话状态：{canvas, ratio, overlay, sel, startX, startY, dragging, rect}

async function startScreenshot() {
    if (typeof html2canvas === "undefined") {
        alert("截图库未加载，请检查网络或本地 html2canvas 脚本");
        return;
    }
    if (shotState) return; // 已经在截图流程中，避免重复叠加遮罩

    const vw = window.innerWidth;
    const vh = window.innerHeight;

    //1. 先把当前可视区域渲染成一张图（只截视口，避免滚动坐标换算）
    let canvas;
    try {
        canvas = await html2canvas(document.documentElement, {
            backgroundColor: "#ffffff",
            scale: window.devicePixelRatio || 1, //高分屏保持清晰
            x: window.scrollX,
            y: window.scrollY,
            width: vw,
            height: vh,
            windowWidth: vw,
            windowHeight: vh,
            logging: false
        });
    } catch (e) {
        alert("截图失败：" + e.message);
        return;
    }

    const ratio = canvas.width / vw; //截图缩放比：裁剪时用它把 CSS 像素换算成图片像素

    //2. 用这张图当全屏背景，做出"画面冻结"的效果
    const overlay = document.createElement("div");
    overlay.id = "shot-overlay";
    overlay.style.cssText = "position:fixed;left:0;top:0;width:" + vw + "px;height:" + vh + "px;" +
        "z-index:99999;cursor:crosshair;user-select:none;" +
        "background:url(" + canvas.toDataURL("image/png") + ") 0 0 / " + vw + "px " + vh + "px no-repeat;";

    //3. 选区框
    const sel = document.createElement("div");
    sel.style.cssText = "position:absolute;display:none;box-sizing:border-box;" +
        "border:1px solid #00aeec;background:rgba(0,174,236,0.15);";
    overlay.appendChild(sel);

    //4. 操作提示
    const tip = document.createElement("div");
    tip.style.cssText = "position:absolute;left:50%;top:16px;transform:translateX(-50%);" +
        "padding:6px 14px;background:rgba(0,0,0,0.72);color:#fff;font-size:13px;border-radius:4px;" +
        "white-space:nowrap;";
    tip.textContent = "按住鼠标拖动框选区域，松开即保存；按 Esc 取消";
    overlay.appendChild(tip);

    document.body.appendChild(overlay);
    shotState = {canvas: canvas, ratio: ratio, overlay: overlay, sel: sel,
        startX: 0, startY: 0, dragging: false, rect: null};

    overlay.addEventListener("mousedown", onShotDown);
    overlay.addEventListener("mousemove", onShotMove);
    window.addEventListener("mouseup", onShotUp);
    document.addEventListener("keydown", onShotKey);
}

//按下：记录起点
function onShotDown(e) {
    if (!shotState) return;
    const box = shotState.overlay.getBoundingClientRect();
    shotState.startX = e.clientX - box.left;
    shotState.startY = e.clientY - box.top;
    shotState.dragging = true;
    shotState.rect = null;

    const sel = shotState.sel;
    sel.style.display = "block";
    sel.style.left = shotState.startX + "px";
    sel.style.top = shotState.startY + "px";
    sel.style.width = "0px";
    sel.style.height = "0px";
    e.preventDefault(); //防止拖动时选中文字
}

//拖动：实时更新选区（支持反向拖：从右下往左上）
function onShotMove(e) {
    if (!shotState || !shotState.dragging) return;
    const box = shotState.overlay.getBoundingClientRect();
    const curX = Math.max(0, Math.min(e.clientX - box.left, box.width));
    const curY = Math.max(0, Math.min(e.clientY - box.top, box.height));

    const x = Math.min(curX, shotState.startX);
    const y = Math.min(curY, shotState.startY);
    const w = Math.abs(curX - shotState.startX);
    const h = Math.abs(curY - shotState.startY);

    shotState.sel.style.left = x + "px";
    shotState.sel.style.top = y + "px";
    shotState.sel.style.width = w + "px";
    shotState.sel.style.height = h + "px";
    shotState.rect = {x: x, y: y, w: w, h: h};
}

//松开：裁剪并下载
function onShotUp() {
    if (!shotState || !shotState.dragging) return;
    shotState.dragging = false;

    const r = shotState.rect;
    if (!r || r.w < 5 || r.h < 5) {
        //框太小，视为误触，直接取消
        cleanupScreenshot();
        return;
    }
    cropAndDownload(r);
    cleanupScreenshot();
}

//从整页截图里裁出选区，存成 PNG 下载到本地
function cropAndDownload(r) {
    const src = shotState.canvas;
    const ratio = shotState.ratio;

    const sx = Math.round(r.x * ratio);
    const sy = Math.round(r.y * ratio);
    const sw = Math.round(r.w * ratio);
    const sh = Math.round(r.h * ratio);

    const out = document.createElement("canvas");
    out.width = sw;
    out.height = sh;
    out.getContext("2d").drawImage(src, sx, sy, sw, sh, 0, 0, sw, sh);

    const link = document.createElement("a");
    link.download = "截图_" + Date.now() + ".png";
    link.href = out.toDataURL("image/png");
    link.click();
}

//按 Esc 取消截图
function onShotKey(e) {
    if (e.key === "Escape") {
        cleanupScreenshot();
    }
}

//清场：移除遮罩和所有临时监听器
function cleanupScreenshot() {
    if (!shotState) return;
    shotState.overlay.removeEventListener("mousedown", onShotDown);
    shotState.overlay.removeEventListener("mousemove", onShotMove);
    window.removeEventListener("mouseup", onShotUp);
    document.removeEventListener("keydown", onShotKey);
    shotState.overlay.remove();
    shotState = null;
}

$('tool-screenshot').addEventListener('click', startScreenshot);

//文件传输：点📎选文件，选完上传并发送
$('tool-file').addEventListener('click', () => {
    if (activeId === null) {
        alert("请先选择一个会话");
        return;
    }
    $('file-input').click();
});
$('file-input').addEventListener('change', e => {
    const f = e.target.files[0];
    if (f) uploadAndSend(f);
    e.target.value = ""; // 清空，允许重复选择同一个文件
});



//初始化
//12.23 修改：原来只调了 sidebarDisplay()，导致 connectWS() 从没被调用、ws 恒为 null、
//发送按钮按不了。这里补上登录校验 + 拉用户列表 + 建立 WebSocket 连接
if (!myAccount) {
    alert("登录信息丢失，请重新登录");
    location.replace("../login.html");
} else {
    sidebarDisplay();
    loadUsers();
    loadGroups();
    connectWS();
    applyFont();
    applyBubbleColor();
}
function shakeMain() {
    const main = $('main');
    main.classList.remove('shake');
    void main.offsetWidth;   // 强制重排，让连续抖动能重新触发
    main.classList.add('shake');
    //动画结束后移除类名，避免影响后续布局
    main.addEventListener('animationend', function handler() {
        main.classList.remove('shake');
        main.removeEventListener('animationend', handler);
    });
}

//窗口抖动：本地抖一下，同时通过 WebSocket 通知对方一起抖
function sendShake() {
    if (activeId === null) {
        alert("请先选择一个会话");
        return;
    }
    shakeMain();
    if (!ws || ws.readyState !== WebSocket.OPEN) {
        return;
    }
    if (activeType === 'group') {
        ws.send(JSON.stringify({ type: "shake", group_id: activeId }));
    } else {
        ws.send(JSON.stringify({ type: "shake", rcv_account: activeId }));
    }
}
$('tool-shake').addEventListener('click', sendShake);
