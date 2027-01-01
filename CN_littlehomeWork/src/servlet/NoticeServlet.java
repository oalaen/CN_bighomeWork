package servlet;

import auth.JsonResponse;
import auth.SessionAuth;
import service.noticeService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统通知接口：POST /notice，参数 content
 * 只有管理员能调用，防止普通用户拿这个接口群发骚扰别人。
 */
@WebServlet("/notice")
public class NoticeServlet extends HttpServlet {

    /** 允许发系统通知的账号（admin）。想换人或放开限制，改这一行即可 */
    private static final int ADMIN_ACCOUNT = 1;

    private final noticeService noticeService = new noticeService();

    /**
     * GET /notice：查询"我现在这个会话是谁、能不能发系统通知"
     * 监控页打开时先问一次，页面上直接显示当前身份，省得点了发送才发现身份不对。
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Integer account = SessionAuth.account(request);
        if (account == null) {
            JsonResponse.send(response, 401, 0, "请先登录", null);
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("account", account);
        data.put("name", currentName(request, account));
        data.put("canSend", account == ADMIN_ACCOUNT);
        JsonResponse.send(response, 200, 1, "查询成功", data);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");

        Integer account = SessionAuth.account(request);
        if (account == null) {
            JsonResponse.send(response, 401, 0, "请先登录", null);
            return;
        }
        if (account != ADMIN_ACCOUNT) {
            //把"当前真实登录身份"一并返回：
            //最常见的原因是同一个浏览器里后登录的账号把这个会话顶掉了（浏览器只有一个 JSESSIONID）
            Map<String, Object> current = new LinkedHashMap<>();
            current.put("account", account);
            current.put("name", currentName(request, account));
            JsonResponse.send(response, 403, 0, "只有管理员（admin）可以发送系统通知", current);
            return;
        }

        try {
            Map<String, Object> data = noticeService.sendNotice(account, request.getParameter("content"));
            JsonResponse.send(response, 200, 1, "系统通知已发送", data);
        } catch (IllegalArgumentException e) {
            //内容为空、超长这类用户输入问题，返回 400 让前端直接把话说清楚
            JsonResponse.send(response, 400, 0, e.getMessage(), null);
        } catch (RuntimeException e) {
            log("发送系统通知失败", e);
            JsonResponse.send(response, 500, 0, "系统通知发送失败，请稍后重试", null);
        }
    }

    /**
     * 取当前会话里的昵称，取不到就退回"用户+账号"
     */
    private String currentName(HttpServletRequest request, Integer account) {
        HttpSession session = request.getSession(false);
        Object name = session == null ? null : session.getAttribute(SessionAuth.NAME);
        return name == null ? ("用户" + account) : String.valueOf(name);
    }
}
