package websock;

import com.alibaba.fastjson.JSON;
import dao.UserDao;
import model.User;

import javax.websocket.CloseReason;
import javax.websocket.Session;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * 在线用户登记表（全局唯一，整个应用共享一份）
 *
 * 它干三件事：
 * 1. 登记：记录每个账号当前打开了几个聊天连接（ChatWebSocket），据此判断这个人是"在线"还是"离线"；
 * 2. 记事：记录最近的登录/下线事件（时间、是谁、当前在线人数），给监控页左栏逐条显示；
 * 3. 推送：维护所有正在看监控页的连接（OnlineMonitorWebSocket），状态一变就马上给它们推最新快照。
 *
 * 和原有代码的关系：ChatWebSocket 只在"连接建立"和"连接关闭"时各调用本类一次，
 * 聊天消息的收发逻辑一行都没动；注销由 LogoutServlet 调用 markOffline()。
 */
public final class OnlineUserRegistry {

    /** 工具类不允许 new */
    private OnlineUserRegistry() {
    }

    /**
     * account -> 该账号当前打开的聊天连接集合
     * 为什么用集合而不是单个 Session：同一个账号可能开了两个标签页，
     * 关掉其中一个标签页不能算"下线"，要全部关完才算。
     */
    private static final Map<Integer, Set<Session>> chatConnections = new ConcurrentHashMap<>();

    /** account -> 昵称缓存，避免每次推送都去查数据库 */
    private static final Map<Integer, String> nameCache = new ConcurrentHashMap<>();

    /** 正在观看监控页的所有连接 */
    private static final Set<Session> monitorConnections = new CopyOnWriteArraySet<>();

    /** 最近的登录/下线事件，新的加在队头；最多保留 EVENT_LIMIT 条，防止越攒越大 */
    private static final Deque<Map<String, Object>> events = new LinkedList<>();

    /** 左栏只显示最近 50 条事件 */
    private static final int EVENT_LIMIT = 50;

    /** LinkedList 不是线程安全的，读写事件列表都先拿这把锁 */
    private static final Object EVENT_LOCK = new Object();

    /** 事件时间格式，左栏每行开头就是它 */
    private static final String TIME_PATTERN = "HH:mm:ss";

    // ==================== 聊天连接上报 ====================

    /**
     * 聊天连接建立：登记为在线；如果这个账号本来不在线，就记一条"上线"事件
     *
     * @param account 账号
     * @param session 这条聊天连接的 Session
     */
    public static void chatOpened(Integer account, Session session) {
        if (account == null || session == null) {
            return;
        }
        //登记之前先看一眼原来在不在线，用来判断要不要记一条"上线"事件
        boolean wasOnline = isOnline(account);
        //computeIfAbsent：账号第一次出现就建一个空集合，已经有就直接用
        chatConnections.computeIfAbsent(account, k -> ConcurrentHashMap.<Session>newKeySet()).add(session);

        if (!wasOnline) {
            addEvent("login", account);
        } else {
            //同一账号又开了一个标签页，人数没变，但把最新快照推一次，保证页面数据不落后
            broadcast();
        }
    }

    /**
     * 聊天连接关闭：把这条连接从登记表摘掉；该账号一条连接都不剩了才算"下线"
     *
     * @param account 账号
     * @param session 关闭的那条连接
     */
    public static void chatClosed(Integer account, Session session) {
        if (account == null) {
            return;
        }
        Set<Session> connections = chatConnections.get(account);
        if (connections != null) {
            if (session != null) {
                connections.remove(session);
            } else {
                connections.clear();
            }
            if (connections.isEmpty()) {
                chatConnections.remove(account, connections);
                addEvent("logout", account);
                return;
            }
        }
        //还有别的连接开着（多标签页），只同步一次状态，不记下线事件
        broadcast();
    }

    /**
     * 用户注销：注销等同于下线
     * 这里直接把该账号的聊天连接从登记表摘掉并主动关闭，
     * 这样浏览器还没跳走的那一小段时间里，监控页也已经是"离线"了。
     *
     * @param account 账号
     */
    public static void markOffline(Integer account) {
        if (account == null) {
            return;
        }
        Set<Session> connections = chatConnections.remove(account);
        boolean wasOnline = connections != null && !connections.isEmpty();
        if (connections != null) {
            for (Session session : connections) {
                try {
                    if (session.isOpen()) {
                        session.close(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "用户已注销"));
                    }
                } catch (IOException e) {
                    //连接本来就断了，忽略即可
                }
            }
        }
        if (wasOnline) {
            addEvent("logout", account);
        } else {
            broadcast();
        }
    }

    /**
     * 给某个账号的所有聊天窗口推一条消息（系统通知用）
     * 复用聊天连接表里已经存着的 Session，所以不用动 ChatWebSocket 的推送代码。
     *
     * @param account 目标账号
     * @param json    已经序列化好的消息 JSON（格式与聊天页认识的 private_msg 一致）
     * @return 实际推送成功的窗口数，0 表示这个人当前不在线
     */
    public static int sendToAccount(Integer account, String json) {
        if (account == null) {
            return 0;
        }
        Set<Session> connections = chatConnections.get(account);
        if (connections == null || connections.isEmpty()) {
            return 0;
        }
        int sent = 0;
        for (Session session : connections) {
            if (session.isOpen()) {
                try {
                    session.getAsyncRemote().sendText(json);
                    sent++;
                } catch (RuntimeException e) {
                    //某条连接坏了，跳过它，不影响其他连接
                }
            }
        }
        return sent;
    }

    // ==================== 监控页连接上报 ====================

    /**
     * 监控页连接建立：登记之后立刻推一份完整快照，页面打开就有数据，不用等别人上下线
     */
    public static void monitorOpened(Session session) {
        if (session == null) {
            return;
        }
        monitorConnections.add(session);
        sendSnapshot(session);
    }

    /**
     * 监控页连接关闭：从推送列表里摘掉，免得往死连接里写数据
     */
    public static void monitorClosed(Session session) {
        if (session != null) {
            monitorConnections.remove(session);
        }
    }

    /**
     * 手动刷新：监控页点刷新时，只给这一个连接重推一份快照
     */
    public static void refresh(Session session) {
        sendSnapshot(session);
    }

    /** 当前有多少个监控页连接（打日志用） */
    public static int monitorCount() {
        return monitorConnections.size();
    }

    // ==================== 内部实现 ====================

    /**
     * 判断账号是否在线：有任意一条还开着的聊天连接就算在线
     * 顺手把已经断掉但没来得及上报的连接清理掉
     */
    private static boolean isOnline(Integer account) {
        Set<Session> connections = chatConnections.get(account);
        if (connections == null || connections.isEmpty()) {
            return false;
        }
        for (Session session : connections) {
            if (!session.isOpen()) {
                connections.remove(session);
            }
        }
        return !connections.isEmpty();
    }

    /**
     * 记一条登录/下线事件，然后广播快照
     *
     * @param action "login" 上线 / "logout" 下线
     */
    private static void addEvent(String action, Integer account) {
        Map<String, Object> event = new HashMap<>();
        event.put("time", new SimpleDateFormat(TIME_PATTERN).format(new Date()));
        event.put("action", action);
        event.put("account", account);
        event.put("name", resolveName(account));
        event.put("onlineCount", onlineCount());

        synchronized (EVENT_LOCK) {
            events.addFirst(event);
            while (events.size() > EVENT_LIMIT) {
                events.removeLast();
            }
        }
        broadcast();
    }

    /**
     * 取昵称：先查缓存，没有再查数据库，数据库也查不到就退回"用户+账号"
     * 查库失败不能影响上下线事件本身，所以整段包在 try-catch 里
     */
    private static String resolveName(Integer account) {
        String cached = nameCache.get(account);
        if (cached != null) {
            return cached;
        }
        String name = "用户" + account;
        try {
            User user = new UserDao().getByAccount(account);
            if (user != null && user.getName() != null && !user.getName().isEmpty()) {
                name = user.getName();
            }
        } catch (RuntimeException e) {
            //查不到就当没昵称，用"用户+账号"顶上
        }
        nameCache.put(account, name);
        return name;
    }

    /** 当前在线账号数 */
    private static int onlineCount() {
        int count = 0;
        for (Integer account : chatConnections.keySet()) {
            if (isOnline(account)) {
                count++;
            }
        }
        return count;
    }

    /** 复制一份事件列表（拷贝时也要拿锁，避免边读边被改） */
    private static List<Map<String, Object>> eventList() {
        synchronized (EVENT_LOCK) {
            return new ArrayList<>(events);
        }
    }

    /**
     * 拼一份完整快照：在线名单、离线名单、最近事件、统计数字
     * 名单以数据库 user 表为准逐个判断，保证"离线"里能列出所有注册用户，
     * 而不是只列出登录过的人。
     */
    private static String buildSnapshot() {
        List<Map<String, Object>> online = new ArrayList<>();
        List<Map<String, Object>> offline = new ArrayList<>();
        Set<Integer> handled = new TreeSet<>();

        List<User> allUsers;
        try {
            allUsers = new UserDao().list();
        } catch (RuntimeException e) {
            //数据库暂时查不了，至少还能把内存里在线的那些人显示出来
            allUsers = new ArrayList<>();
        }

        for (User user : allUsers) {
            boolean isOnlineNow = isOnline(user.getAccount());
            Map<String, Object> item = new HashMap<>();
            item.put("account", user.getAccount());
            item.put("name", user.getName());
            item.put("status", isOnlineNow ? 1 : 0);
            nameCache.putIfAbsent(user.getAccount(), user.getName());
            if (isOnlineNow) {
                online.add(item);
            } else {
                offline.add(item);
            }
            handled.add(user.getAccount());
        }

        //在线但数据库里查不到（极端情况），也补进在线名单，避免漏人
        for (Integer account : chatConnections.keySet()) {
            if (!handled.contains(account) && isOnline(account)) {
                Map<String, Object> item = new HashMap<>();
                item.put("account", account);
                item.put("name", resolveName(account));
                item.put("status", 1);
                online.add(item);
            }
        }

        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("type", "snapshot");
        snapshot.put("serverTime", new SimpleDateFormat(TIME_PATTERN).format(new Date()));
        snapshot.put("online", online);
        snapshot.put("offline", offline);
        snapshot.put("onlineCount", online.size());
        snapshot.put("offlineCount", offline.size());
        snapshot.put("events", eventList());
        return JSON.toJSONString(snapshot);
    }

    /**
     * 把最新快照推给所有监控页
     * 加 synchronized：同一时刻只让一个线程推，避免两份快照交错写进同一条连接
     */
    public static synchronized void broadcast() {
        if (monitorConnections.isEmpty()) {
            return;
        }
        String json = buildSnapshot();
        for (Session session : monitorConnections) {
            sendText(session, json);
        }
    }

    /** 只推给某一个监控页连接 */
    private static void sendSnapshot(Session session) {
        sendText(session, buildSnapshot());
    }

    /**
     * 真正写数据的地方
     * 用 getAsyncRemote（异步发送）而不是 getBasicRemote：
     * 异步发送允许不同线程同时往同一条连接写，不会抛"正在写入"的异常；
     * 发送失败就把这条连接摘掉，下次不再白费力气。
     */
    private static void sendText(Session session, String json) {
        if (session == null || !session.isOpen()) {
            monitorConnections.remove(session);
            return;
        }
        try {
            session.getAsyncRemote().sendText(json);
        } catch (RuntimeException e) {
            monitorConnections.remove(session);
        }
    }
}
